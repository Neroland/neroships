package za.co.neroland.neroships.entity;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.progression.ShipMilestones;
import za.co.neroland.neroships.registry.ModItems;
import za.co.neroland.neroships.server.SeaMonsters;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.combat.Swim;
import za.co.neroland.neroships.ship.combat.WyrmRules;
import za.co.neroland.neroships.ship.pose.Point3;

/**
 * The great sea serpent: a head and a long body that follows the way the head went. It circles a ship, then spits brine,
 * rams, or dives under her and leaps out beyond. Cannon shots hit its body too ({@code server.ShotHits}).
 */
public class Tidewyrm extends SeaMonster {

    private static final EntityDataAccessor<Integer> DATA_ACT =
            SynchedEntityData.defineId(Tidewyrm.class, EntityDataSerializers.INT);
    /** Where the head was, at most one entry a tick, newest at {@link #trailAt}. */
    private final Vec3[] trail = new Vec3[128];
    private int trailAt;
    private Act shown = Act.CIRCLE;
    private int shownTicks;

    /** Scales it leaves behind, and up to three more. */
    public static final int SCALES = 4;
    /** How long it sinks once it is dead, and how long it takes to dive away. */
    private static final int SLAIN_TICKS = 70;
    private static final int LEAVE_TICKS = 80;
    private static final double CIRCLE_SPEED = 0.42;
    private static final double RAM_SPEED = 0.8;
    /** Ticks it lies still, aiming, before a ram. */
    private static final int RAM_AIM = 22;
    /** How far its feet lie under the surface with its head out of the water, and when it dives. */
    private static final double AWASH = 1.8;
    private static final double UNDER = 6.2;

    /** A ball of brine in the air; only the server knows it, and shows it as spray. */
    private static final class Brine {
        private Point3 at;
        private Point3 speed;
        private int age;
    }

    private final ServerBossEvent bar = bar();
    private final List<Brine> brine = new ArrayList<>();
    private WyrmRules.Move last;
    /** Server side: ticks since the act began. */
    private int clock;
    private int circleFor = 100;
    private int way = 1;
    private double rise;
    private int brush;

    public Tidewyrm(EntityType<? extends Tidewyrm> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.xpReward = 200;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 400.0).add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACT, 0);
    }

    /** What it is doing; the renderer sets jaws and crest by it. */
    public enum Act {
        CIRCLE,
        /** Head high, jaws open: a ball of brine leaves them {@value Tidewyrm#SPIT_TICKS} ticks after it began. */
        SPIT,
        RAM,
        DIVE,
        BREACH,
        /** Sinking, dead. */
        SLAIN
    }

    public static final int SPIT_TICKS = 20;
    /** Body segments behind the head, the last ones the tail. */
    public static final int SEGMENTS = 16;
    /** Blocks between the middles of two segments. */
    public static final double SPACING = 2.2;

    public Act act() {
        return Act.values()[Math.floorMod(this.entityData.get(DATA_ACT), Act.values().length)];
    }

    public float actTicks(float partial) {
        return shownTicks + partial;
    }

    /** The middle of the head ({@code n} 0) or of segment {@code n}, {@code n} times {@link #SPACING} back along the way. */
    public Vec3 part(int n, float partial) {
        double left = n * SPACING;
        Vec3 last = getPosition(partial).add(0, getBbHeight() / 2, 0);
        // Between two ticks the head is not yet where the newest entry says: that one lies ahead of it.
        Vec3 newest = trail[trailAt];
        boolean ahead = partial < 1 && newest != null
                && newest.distanceToSqr(position().add(0, getBbHeight() / 2, 0)) < 1.0e-6;
        for (int i = ahead ? 1 : 0; i < trail.length; i++) {
            Vec3 p = trail[Math.floorMod(trailAt - i, trail.length)];
            if (p == null) {
                break;
            }
            double step = p.distanceTo(last);
            if (step >= left && step > 1.0e-6) {
                return last.lerp(p, left / step);
            }
            left -= step;
            last = p;
        }
        return last.subtract(getViewVector(partial).multiply(1, 0, 1).scale(left));
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 head = position().add(0, getBbHeight() / 2, 0);
        // Not while it lies nearly still, or the way its tail lies on would be forgotten.
        if (trail[trailAt] == null || trail[trailAt].distanceToSqr(head) > 0.02) {
            trailAt = (trailAt + 1) % trail.length;
            trail[trailAt] = head;
        }
        if (shown != act()) {
            shown = act();
            shownTicks = 0;
        } else {
            shownTicks++;
        }
    }

    private ServerBossEvent bar() {
        //? if >=26.1 {
        return new ServerBossEvent(java.util.UUID.randomUUID(), getDisplayName(), BossEvent.BossBarColor.BLUE,
                BossEvent.BossBarOverlay.NOTCHED_10);
        //?} else {
        /*return new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.BLUE,
                BossEvent.BossBarOverlay.NOTCHED_10);
        *///?}
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        bar.removeAllPlayers();
    }

    @Override
    public Identifier milestone() {
        return ShipMilestones.TIDEWYRM_SLAIN;
    }

    private void begin(Act act) {
        this.entityData.set(DATA_ACT, act.ordinal());
        clock = 0;
        if (act == Act.CIRCLE) {
            circleFor = WyrmRules.circleTicks(health(), this.random.nextDouble());
        }
    }

    private double health() {
        return getHealth() / getMaxHealth();
    }

    @Override
    protected void act(ServerLevel level) {
        bar.setProgress((float) Math.max(0, Math.min(1, health())));
        fly(level);
        if (ship() == 0) {
            setShip(SeaMonsters.nearestPrey(level, position(), 64));
        }
        ShipRecord ship = SeaMonsters.prey(level, ship());
        ShipBodies.Body body = SeaMonsters.body(level, ship());
        boolean prey = ship != null && body != null && body.bounds().getCenter().distanceToSqr(position()) < 96 * 96;
        patience(prey);
        clock++;
        if (!prey) {
            if (act() == Act.BREACH) {
                leap(level, null, null, getY() + AWASH);
            } else {
                setDeltaMovement(Vec3.ZERO);
            }
            return;
        }
        double surface = ship.waterline();
        Vec3 middle = body.bounds().getCenter();
        Point3 centre = new Point3(middle.x, 0, middle.z);
        double dx = middle.x - getX();
        double dz = middle.z - getZ();
        double far = Math.hypot(dx, dz);
        double radius = WyrmRules.radius(body.size().x(), body.size().z());
        switch (act()) {
            case CIRCLE -> {
                go(level, Swim.round(at(), centre, radius, way), CIRCLE_SPEED, 6, surface,
                        surface - AWASH + 0.45 * Math.sin(this.tickCount * 0.11));
                if (clock > circleFor && far < radius + 8) {
                    WyrmRules.Move next = WyrmRules.next(last, this.random.nextDouble());
                    last = next;
                    begin(next == WyrmRules.Move.SPIT ? Act.SPIT : next == WyrmRules.Move.RAM ? Act.RAM : Act.DIVE);
                    playSound(next == WyrmRules.Move.SPIT ? SoundEvents.ENDER_DRAGON_AMBIENT
                            : SoundEvents.ENDER_DRAGON_GROWL, 3.0F, 1.2F);
                }
            }
            case SPIT -> {
                go(level, new Point3(dx / far, 0, dz / far), 0.06, 8, surface, surface + 0.6);
                int balls = WyrmRules.brine(health());
                if (clock >= SPIT_TICKS && (clock - SPIT_TICKS) % 6 == 0 && (clock - SPIT_TICKS) / 6 < balls) {
                    spit(level, body, middle);
                }
                if (clock > SPIT_TICKS + 6 * balls + 10) {
                    begin(Act.CIRCLE);
                }
            }
            case RAM -> {
                boolean aiming = clock <= RAM_AIM;
                go(level, new Point3(dx / far, 0, dz / far), aiming ? 0.05 : RAM_SPEED, aiming ? 9 : 2, surface,
                        surface - AWASH);
                if (!aiming && ram(level, ship, body)) {
                    begin(Act.DIVE);
                } else if (clock > RAM_AIM + 70 || !aiming && far < 1.5) {
                    begin(Act.DIVE);
                }
            }
            case DIVE -> {
                // Under the ship and out on the other side; from close by, straight on along the way it faces.
                Point3 ahead = Swim.ahead(getYRot());
                boolean toward = ahead.x() * dx + ahead.z() * dz > 0;
                go(level, toward && clock < 40 ? new Point3(dx / far, 0, dz / far) : ahead, 0.6, 5, surface,
                        surface - UNDER);
                if (clock > 30 && !toward && far > radius - 3 || clock > 90) {
                    begin(Act.BREACH);
                    way = this.random.nextBoolean() ? 1 : -1;
                    rise = WyrmRules.LEAP;
                    splash(level, surface);
                }
            }
            case BREACH -> leap(level, ship, body, surface);
            default -> begin(Act.CIRCLE);
        }
        brush(level);
    }

    /**
     * One tick along {@code want}, turning by at most {@code turn} degrees. It bends away from water that is shallow or
     * not loaded, and stops where there is no way on.
     */
    private void go(ServerLevel level, Point3 want, double speed, double turn, double surface, double y) {
        double yaw = Swim.yaw(want.x(), want.z());
        double clear = Double.NaN;
        for (int off = 0; off <= 180 && Double.isNaN(clear); off += 20) {
            for (int s : off == 0 || off == 180 ? new int[] {1} : new int[] {way, -way}) {
                if (Double.isNaN(clear) && deep(level, yaw + off * s, 5, surface) && deep(level, yaw + off * s, 2,
                        surface)) {
                    clear = yaw + off * s;
                    turn = off == 0 ? turn : Math.max(turn, 10);
                }
            }
        }
        if (Double.isNaN(clear)) {
            clear = yaw;
        }
        double now = Swim.turn(getYRot(), clear, turn);
        face(now);
        Point3 ahead = Swim.ahead(now);
        double floor = SeaMonsters.floor(level, getX(), surface, getZ());
        double aim = Double.isNaN(floor) ? y : Math.max(y, floor + 0.2);
        double fast = deep(level, now, Math.max(speed, 1), surface) ? speed : 0;
        setDeltaMovement(ahead.x() * fast, Math.max(-0.3, Math.min(0.3, aim - getY())), ahead.z() * fast);
    }

    /** Whether there is water to swim in {@code far} blocks on along {@code yaw}. */
    private boolean deep(ServerLevel level, double yaw, double far, double surface) {
        Point3 d = Swim.ahead(yaw);
        double x = getX() + d.x() * far;
        double z = getZ() + d.z() * far;
        Swim.Water water = SeaMonsters.water(level);
        return water.at(x, surface - 0.5, z) && water.at(x, surface - 3.5, z);
    }

    /** The head against the hull: the block it meets is stove in and those beside it cracked. */
    private boolean ram(ServerLevel level, ShipRecord ship, ShipBodies.Body body) {
        Vec3 from = position().add(0, getBbHeight() / 2, 0);
        BlockPos hull = SeaMonsters.toward(level, this, body, from, 3.2);
        if (hull == null) {
            return false;
        }
        SeaMonsters.batter(level, ship, hull, 2, 1);
        Vec3 at = SeaMonsters.seen(body, hull);
        SeaMonsters.hurtNear(level, this, new AABB(at.x - 3, at.y - 1, at.z - 3, at.x + 3, at.y + 6, at.z + 3),
                (float) getAttributeValue(Attributes.ATTACK_DAMAGE) / 2);
        playSound(SoundEvents.HOGLIN_ATTACK, 3.0F, 0.4F);
        return true;
    }

    /** One tick of its leap; with a ship close by where it comes down, the wave hits those aboard her. */
    private void leap(ServerLevel level, ShipRecord ship, ShipBodies.Body body, double surface) {
        Point3 ahead = Swim.ahead(getYRot());
        double flat = deep(level, getYRot(), 6, surface) ? 0.45 : 0;
        setDeltaMovement(ahead.x() * flat, rise, ahead.z() * flat);
        rise -= WyrmRules.LEAP_GRAVITY;
        if (rise < 0 && getY() + rise <= surface - AWASH || clock > 100) {
            splash(level, surface);
            if (ship != null) {
                SeaMonsters.hurtNear(level, this, getBoundingBox().inflate(5, 4, 5),
                        (float) getAttributeValue(Attributes.ATTACK_DAMAGE) / 2);
                BlockPos hull = SeaMonsters.toward(level, this, body, position().add(0, getBbHeight() / 2, 0), 8);
                if (hull != null) {
                    SeaMonsters.batter(level, ship, hull, 1, 0.5F);
                }
            }
            begin(Act.CIRCLE);
        }
    }

    private void splash(ServerLevel level, double surface) {
        level.sendParticles(ParticleTypes.SPLASH, getX(), surface + 0.3, getZ(), 200, 2.5, 0.6, 2.5, 0.4);
        level.sendParticles(ParticleTypes.CLOUD, getX(), surface + 0.3, getZ(), 40, 2, 0.4, 2, 0.05);
        playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 3.0F, 0.5F);
    }

    /** Whoever its head touches in the water or on the way through the air, at most once a second. */
    private void brush(ServerLevel level) {
        if (--brush <= 0 && SeaMonsters.hurtNear(level, this, getBoundingBox().inflate(0.4),
                (float) getAttributeValue(Attributes.ATTACK_DAMAGE)) > 0) {
            brush = 20;
        }
    }

    private void spit(ServerLevel level, ShipBodies.Body body, Vec3 middle) {
        List<ServerPlayer> crew = SeaMonsters.aboard(level, ship());
        Vec3 to = crew.isEmpty() || this.random.nextInt(3) == 0
                ? new Vec3(middle.x, body.transform().pose().y(), middle.z)
                : crew.get(this.random.nextInt(crew.size())).position();
        to = to.add(this.random.nextDouble() * 3 - 1.5, 0, this.random.nextDouble() * 3 - 1.5);
        Point3 ahead = Swim.ahead(getYRot());
        Brine b = new Brine();
        b.at = new Point3(getX() + ahead.x() * 2.6, getY() + getBbHeight() * 0.7, getZ() + ahead.z() * 2.6);
        b.speed = WyrmRules.lob(b.at, new Point3(to.x, to.y, to.z));
        brine.add(b);
        playSound(SoundEvents.LLAMA_SPIT, 3.0F, 0.4F);
    }

    /** One tick of every ball of brine. */
    private void fly(ServerLevel level) {
        for (Iterator<Brine> it = brine.iterator(); it.hasNext();) {
            Brine b = it.next();
            Vec3 from = new Vec3(b.at.x(), b.at.y(), b.at.z());
            b.at = b.at.plus(b.speed);
            b.speed = new Point3(b.speed.x(), b.speed.y() - WyrmRules.BRINE_GRAVITY, b.speed.z());
            Vec3 to = new Vec3(b.at.x(), b.at.y(), b.at.z());
            level.sendParticles(ParticleTypes.SPLASH, to.x, to.y, to.z, 30, 0.35, 0.35, 0.35, 0.05);
            level.sendParticles(ParticleTypes.CLOUD, to.x, to.y, to.z, 6, 0.25, 0.25, 0.25, 0.01);
            if (SeaMonsters.brineLands(level, this, from, to) || ++b.age > 120) {
                it.remove();
            }
        }
    }

    @Override
    protected void leave(ServerLevel level, int ticks) {
        fly(level);
        if (act() != Act.DIVE) {
            begin(Act.DIVE);
        }
        setDeltaMovement(0, -0.2, 0);
        if (ticks > LEAVE_TICKS) {
            discard();
        }
    }

    @Override
    protected void slain(ServerLevel level) {
        begin(Act.SLAIN);
        brine.clear();
        bar.setProgress(0);
        super.slain(level);
    }

    @Override
    protected void tickDeath() {
        setDeltaMovement(0, -0.07, 0);
        this.deathTime++;
        if (this.deathTime >= SLAIN_TICKS && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    //? if >=1.21 {
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean byPlayer) {
        super.dropCustomDeathLoot(level, source, byPlayer);
    //?} else {
    /*@Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean byPlayer) {
        super.dropCustomDeathLoot(source, looting, byPlayer);
    *///?}
        ItemStack scales = new ItemStack(ModItems.item("wyrmscale"), SCALES + this.random.nextInt(4));
        //? if >=1.21.2 {
        spawnAtLocation(level, scales);
        //?} else {
        /*spawnAtLocation(scales);
        *///?}
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENDER_DRAGON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENDER_DRAGON_GROWL;
    }

    @Override
    protected float getSoundVolume() {
        return 3.0F;
    }
}
