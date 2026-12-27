package za.co.neroland.neroships.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.server.SeaMonsters;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.combat.Swim;
import za.co.neroland.neroships.ship.pose.Point3;

/**
 * A hunting fish that comes in packs. It keeps by the ship it followed until somebody is in the water, goes round them,
 * and charges; a hull it leaves alone. It never leaves the water by itself.
 */
public class Razorfin extends SeaMonster {

    private static final EntityDataAccessor<Boolean> DATA_CHARGING =
            SynchedEntityData.defineId(Razorfin.class, EntityDataSerializers.BOOLEAN);

    /** How far it notices a swimmer, how wide it goes round them, and how long it charges at most. */
    private static final double SIGHT = 28;
    private static final double ROUND = 7;
    private static final int CHARGE_TICKS = 30;
    /** Ticks without anybody in the water before it loses interest. */
    private static final int BORED = 2400;

    private int clock;
    private int idle;
    private int way = 1;

    public Razorfin(EntityType<? extends Razorfin> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 18.0).add(Attributes.ATTACK_DAMAGE, 5.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CHARGING, false);
    }

    /** Whether it is on its run in, faster and with its fin flat. */
    public boolean charging() {
        return this.entityData.get(DATA_CHARGING);
    }

    private void charge(boolean on) {
        this.entityData.set(DATA_CHARGING, on);
        clock = on ? CHARGE_TICKS : 40 + this.random.nextInt(50);
    }

    @Override
    protected void act(ServerLevel level) {
        if (!SeaMonsters.allowed(level)) {
            goAway();
            return;
        }
        ShipBodies.Body body = null;
        if (ship() != 0) {
            body = SeaMonsters.prey(level, ship()) == null ? null : SeaMonsters.body(level, ship());
            patience(body != null);
        }
        if (!Swim.covered(SeaMonsters.water(level), at(), getBbHeight()) && !isInWater()) {
            flop();
            return;
        }
        ServerPlayer swimmer = swimmer(level);
        if (swimmer == null) {
            charge(false);
            if (++idle > BORED) {
                goAway();
            }
            roam(level, body);
            return;
        }
        idle = 0;
        Point3 to = new Point3(swimmer.getX() - getX(), swimmer.getY(0.3) - getY(), swimmer.getZ() - getZ());
        double far = Math.sqrt(to.x() * to.x() + to.y() * to.y() + to.z() * to.z());
        clock--;
        if (charging()) {
            swim(level, scale(to, 0.62 / Math.max(far, 0.62)), 25);
            if (getBoundingBox().inflate(0.35).intersects(swimmer.getBoundingBox())) {
                //? if >=1.21.2 {
                doHurtTarget(level, swimmer);
                //?} else {
                /*doHurtTarget(swimmer);
                *///?}
                playSound(SoundEvents.DOLPHIN_ATTACK, 1.0F, 0.7F);
                charge(false);
            } else if (clock <= 0) {
                charge(false);
            }
            return;
        }
        Point3 round = Swim.round(at(), new Point3(swimmer.getX(), 0, swimmer.getZ()), ROUND, way);
        swim(level, new Point3(round.x() * 0.32, clamp(to.y(), 0.12), round.z() * 0.32), 15);
        if (clock <= 0 && far < ROUND * 2) {
            charge(true);
            playSound(SoundEvents.GUARDIAN_FLOP, 1.0F, 1.3F);
        }
    }

    /** Somebody in the water it may bite: the one it is nearest to. */
    private ServerPlayer swimmer(ServerLevel level) {
        ServerPlayer best = null;
        double closest = SIGHT * SIGHT;
        for (ServerPlayer p : level.players()) {
            double d = p.distanceToSqr(this);
            if (d < closest && p.isAlive() && p.isInWater() && !p.isCreative() && !p.isSpectator() && canAttack(p)) {
                closest = d;
                best = p;
            }
        }
        return best;
    }

    /** Round its ship, a little under the surface, or about where it is. */
    private void roam(ServerLevel level, ShipBodies.Body body) {
        if (body == null) {
            if (this.random.nextInt(60) == 0) {
                way = -way;
            }
            Point3 ahead = Swim.ahead(getYRot() + way * 4);
            swim(level, scale(ahead, 0.16), 8);
            return;
        }
        Vec3 middle = body.bounds().getCenter();
        double radius = Math.hypot(body.size().x(), body.size().z()) / 2 + 4;
        Point3 round = Swim.round(at(), new Point3(middle.x, 0, middle.z), radius, way);
        ShipRecord ship = SeaMonsters.prey(level, ship());
        double rise = ship == null ? 0 : ship.waterline() - 1.6 - getY();
        swim(level, new Point3(round.x() * 0.34, clamp(rise, 0.1), round.z() * 0.34), 12);
    }

    /** One tick of swimming as near to {@code want} as the water allows. */
    private void swim(ServerLevel level, Point3 want, double turn) {
        Point3 step = Swim.step(SeaMonsters.water(level), at(), want, getBbHeight());
        if (step.x() == 0 && step.z() == 0) {
            way = -way;
        }
        setDeltaMovement(step.x(), step.y(), step.z());
        faceToward(turn, step.x(), step.z());
    }

    /** Out of the water: it falls and hops about. */
    private void flop() {
        Vec3 move = getDeltaMovement();
        if (onGround()) {
            setDeltaMovement((this.random.nextDouble() - 0.5) * 0.3, 0.32, (this.random.nextDouble() - 0.5) * 0.3);
            playSound(SoundEvents.SALMON_FLOP, 0.8F, 0.7F);
        } else {
            setDeltaMovement(move.x * 0.95, move.y - 0.06, move.z * 0.95);
        }
    }

    @Override
    protected void leave(ServerLevel level, int ticks) {
        this.entityData.set(DATA_CHARGING, false);
        swim(level, new Point3(0, -0.15, 0), 5);
        if (ticks > 60) {
            discard();
        }
    }

    private static Point3 scale(Point3 p, double by) {
        return new Point3(p.x() * by, p.y() * by, p.z() * by);
    }

    private static double clamp(double v, double most) {
        return Math.max(-most, Math.min(most, v));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.DOLPHIN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SALMON_DEATH;
    }
}
