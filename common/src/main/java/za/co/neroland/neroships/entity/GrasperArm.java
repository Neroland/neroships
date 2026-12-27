package za.co.neroland.neroships.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** One arm of a {@link Grasper}, standing out of the water, with a life of its own. */
public class GrasperArm extends Monster {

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

    public GrasperArm(EntityType<? extends GrasperArm> type, Level level) {
        super(type, level);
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
}
