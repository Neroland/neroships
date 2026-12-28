package za.co.neroland.neroships.entity;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.registry.ModEntities;
import za.co.neroland.neroships.server.SeaMonsters;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.combat.GrasperRules;
import za.co.neroland.neroships.ship.pose.Point3;

/**
 * One arm of a {@link Grasper}, standing out of the water, with a life of its own. It keeps its place beside the hull,
 * sways, and then takes hold or slams down. It is never saved: the Grasper raises it again.
 */
public class GrasperArm extends SeaMonster {

    private static final EntityDataAccessor<Integer> DATA_ACT =
            SynchedEntityData.defineId(GrasperArm.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_REACH_X =
            SynchedEntityData.defineId(GrasperArm.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_REACH_Y =
            SynchedEntityData.defineId(GrasperArm.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_REACH_Z =
            SynchedEntityData.defineId(GrasperArm.class, EntityDataSerializers.FLOAT);
    /** The client's clock of the act it is in. */
    private Act shown = Act.RISE;
    private int shownTicks;

    private Grasper owner;
    private int number;
    private GrasperRules.Foot foot;
    /** Server side: ticks since the act began, and when a sway is over. */
    private int clock;
    private int swayFor = 60;
    /** Where the tip goes, in the ship's stored blocks. */
    private BlockPos tip;

    public GrasperArm(EntityType<? extends GrasperArm> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACT, 0);
        builder.define(DATA_REACH_X, 0.0F);
        builder.define(DATA_REACH_Y, LENGTH);
        builder.define(DATA_REACH_Z, 0.0F);
    }

    /** What the arm is doing; the renderer bends it to suit. */
    public enum Act {
        /** Coming out of the water. */
        RISE,
        SWAY,
        /** Wrapped over a ship at {@link #reach()}. */
        HOLD,
        /** Raised, then brought down at {@link #reach()} {@value GrasperArm#SLAM_TICKS} ticks after it began. */
        SLAM,
        /** Going back under. */
        SINK
    }

    public static final int SLAM_TICKS = 24;
    /** Blocks from the water to the tip of an arm standing straight. */
    public static final float LENGTH = 11;

    public Act act() {
        return Act.values()[Math.floorMod(this.entityData.get(DATA_ACT), Act.values().length)];
    }

    /** From the arm's foot to where its tip goes, in the world's axes. */
    public Vec3 reach() {
        return new Vec3(this.entityData.get(DATA_REACH_X), this.entityData.get(DATA_REACH_Y),
                this.entityData.get(DATA_REACH_Z));
    }

    /** Ticks since the act began, as the client has seen it. */
    public float actTicks(float partial) {
        return shownTicks + partial;
    }

    @Override
    public void tick() {
        super.tick();
        if (shown != act()) {
            shown = act();
            shownTicks = 0;
        } else {
            shownTicks++;
        }
    }

    /** Raises arm {@code n} of {@code owner} beside the hull; null where there is no water, or nothing is loaded. */
    static GrasperArm raise(ServerLevel level, Grasper owner, int n, ShipBodies.Body body, ShipRecord ship) {
        GrasperRules.Foot foot = GrasperRules.foot(n, GrasperRules.arms(body.size().x(), body.size().z()),
                body.size().x(), body.size().z());
        Vec3 at = SeaMonsters.world(body, new Point3(foot.x(), 0, foot.z()));
        if (Double.isNaN(SeaMonsters.floor(level, at.x, ship.waterline(), at.z))) {
            return null;
        }
        GrasperArm arm = ModEntities.GRASPER_ARM.get().create(level, EntitySpawnReason.EVENT);
        if (arm == null) {
            return null;
        }
        arm.owner = owner;
        arm.number = n;
        arm.foot = foot;
        arm.setShip(ship.id());
        arm.setPos(at.x, ship.waterline(), at.z);
        level.addFreshEntity(arm);
        level.sendParticles(ParticleTypes.SPLASH, at.x, ship.waterline() + 0.2, at.z, 60, 0.7, 0.3, 0.7, 0.3);
        arm.playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.2F, 0.6F);
        return arm;
    }

    /** Whether it is wrapped over the hull and pulls. */
    public boolean holding() {
        return isAlive() && act() == Act.HOLD && clock >= GrasperRules.GRIP_TICKS;
    }

    @Override
    public UUID fight() {
        return owner == null || !owner.isAlive() ? getUUID() : owner.getUUID();
    }

    private void begin(Act act) {
        this.entityData.set(DATA_ACT, act.ordinal());
        clock = 0;
    }

    private void reach(Vec3 to) {
        if (reach().distanceToSqr(to) > 0.0025) {
            this.entityData.set(DATA_REACH_X, (float) to.x);
            this.entityData.set(DATA_REACH_Y, (float) to.y);
            this.entityData.set(DATA_REACH_Z, (float) to.z);
        }
    }

    private void sway() {
        begin(Act.SWAY);
        swayFor = GrasperRules.swayTicks(this.random.nextDouble());
        tip = null;
        reach(new Vec3(0, LENGTH, 0));
    }

    @Override
    protected void act(ServerLevel level) {
        setDeltaMovement(Vec3.ZERO);
        clock++;
        if (owner == null) {
            // Put here by hand: it only shows itself.
            if (act() == Act.RISE && clock > GrasperRules.RISE_TICKS) {
                sway();
            }
            return;
        }
        if (owner.isRemoved() || !owner.isAlive() || owner.leaving()) {
            goAway();
            return;
        }
        ShipRecord ship = SeaMonsters.prey(level, ship());
        ShipBodies.Body body = SeaMonsters.body(level, ship());
        if (ship == null || body == null) {
            // The Grasper decides when it has waited long enough.
            sway();
            return;
        }
        Vec3 at = SeaMonsters.world(body, new Point3(foot.x(), 0, foot.z()));
        setPos(at.x, ship.waterline(), at.z);
        Vec3 middle = body.bounds().getCenter();
        faceToward(360, middle.x - getX(), middle.z - getZ());
        if (tip != null) {
            reach(SeaMonsters.seen(body, tip).subtract(position()));
        }
        switch (act()) {
            case RISE -> {
                if (clock > GrasperRules.RISE_TICKS) {
                    sway();
                }
            }
            case SWAY -> {
                if (clock > swayFor) {
                    choose(level, body);
                }
            }
            case HOLD -> {
                if (clock % GrasperRules.SQUEEZE_TICKS == 0) {
                    squeeze(level, body, ship);
                }
                if (clock > GrasperRules.HOLD_TICKS) {
                    sway();
                }
            }
            case SLAM -> {
                if (clock == SLAM_TICKS) {
                    slam(level, ship);
                }
                if (clock > SLAM_TICKS + 14) {
                    sway();
                }
            }
            default -> { }
        }
    }

    private void choose(ServerLevel level, ShipBodies.Body body) {
        GrasperRules.Next next = GrasperRules.next(owner.holding(), owner.armsLeft(), this.random.nextDouble());
        tip = next == GrasperRules.Next.SLAM ? SeaMonsters.underfoot(level, body, position(), 8) : null;
        if (tip == null) {
            tip = SeaMonsters.deck(level, body, foot);
        }
        if (tip == null) {
            sway();
            return;
        }
        begin(next == GrasperRules.Next.SLAM ? Act.SLAM : Act.HOLD);
        reach(SeaMonsters.seen(body, tip).subtract(position()));
        playSound(next == GrasperRules.Next.SLAM ? SoundEvents.RAVAGER_ROAR : SoundEvents.SQUID_SQUIRT, 1.6F, 0.5F);
    }

    private void slam(ServerLevel level, ShipRecord ship) {
        SeaMonsters.batter(level, ship, tip, 1, 0.3F);
        Vec3 at = position().add(reach());
        SeaMonsters.hurtNear(level, this, new AABB(at.x - 1.7, at.y - 1, at.z - 1.7, at.x + 1.7, at.y + 2.5,
                at.z + 1.7), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
    }

    /** Presses in the side it lies against, a little under the waterline. */
    private void squeeze(ServerLevel level, ShipBodies.Body body, ShipRecord ship) {
        BlockPos hull = SeaMonsters.side(level, body, foot, ship.waterline() - 0.6 - this.random.nextInt(2));
        if (hull != null) {
            SeaMonsters.batter(level, ship, hull, 1, 0);
        }
    }

    @Override
    protected void leave(ServerLevel level, int ticks) {
        setDeltaMovement(Vec3.ZERO);
        if (act() != Act.SINK) {
            begin(Act.SINK);
        }
        if (ticks > GrasperRules.SINK_TICKS) {
            discard();
        }
    }

    @Override
    protected void slain(ServerLevel level) {
        begin(Act.SINK);
        if (owner != null) {
            owner.armCut(number);
        }
    }

    /** It sinks away instead of toppling over. */
    @Override
    protected void tickDeath() {
        setDeltaMovement(Vec3.ZERO);
        this.deathTime++;
        if (this.deathTime >= GrasperRules.SINK_TICKS && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SQUID_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SQUID_DEATH;
    }
}
