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

/** The great sea serpent: a head and a long body that follows the way the head went. */
public class Tidewyrm extends Monster {

    private static final EntityDataAccessor<Integer> DATA_ACT =
            SynchedEntityData.defineId(Tidewyrm.class, EntityDataSerializers.INT);
    /** Where the head was, one entry a tick, newest at {@link #trailAt}. */
    private final Vec3[] trail = new Vec3[128];
    private int trailAt;
    private Act shown = Act.CIRCLE;
    private int shownTicks;

    public Tidewyrm(EntityType<? extends Tidewyrm> type, Level level) {
        super(type, level);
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
        for (int i = 0; i < trail.length; i++) {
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
        trailAt = (trailAt + 1) % trail.length;
        trail[trailAt] = position().add(0, getBbHeight() / 2, 0);
        if (shown != act()) {
            shown = act();
            shownTicks = 0;
        } else {
            shownTicks++;
        }
    }
}
