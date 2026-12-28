package za.co.neroland.neroships.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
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
import za.co.neroland.neroships.progression.ShipMilestones;
import za.co.neroland.neroships.server.SeaMonsters;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.combat.GrasperRules;
import za.co.neroland.neroships.ship.pose.Point3;

/**
 * The head and body of the many-armed thing that takes hold of ships. It lies under its ship and raises its arms, each a
 * {@link GrasperArm}, round the hull; two that hold on stop her. Once half of them are cut away it comes up beside her
 * and bites. It saves which arms it has lost; the arms themselves are never saved, so it raises the others again.
 */
public class Grasper extends SeaMonster {

    private static final EntityDataAccessor<Boolean> DATA_ANGRY =
            SynchedEntityData.defineId(Grasper.class, EntityDataSerializers.BOOLEAN);

    /** Ticks between two bites, and between two arms coming up. */
    private static final int BITE_TICKS = 50;
    private static final int RAISE_TICKS = 6;

    private GrasperArm[] arms = new GrasperArm[0];
    /** A bit for each arm that was cut away. */
    private int cut;
    private int side;
    private int biteIn = BITE_TICKS;
    private boolean told;

    public Grasper(EntityType<? extends Grasper> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.xpReward = 40;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 180.0).add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ANGRY, false);
    }

    /** Whether it has lost enough arms to fight in the open: eyes wide, skin red. */
    public boolean angry() {
        return this.entityData.get(DATA_ANGRY);
    }

    @Override
    public Identifier milestone() {
        return ShipMilestones.GRASPER_SLAIN;
    }

    /** Arms that have hold of the ship now. */
    public int holding() {
        int n = 0;
        for (GrasperArm arm : arms) {
            if (arm != null && !arm.isRemoved() && arm.holding()) {
                n++;
            }
        }
        return n;
    }

    /** Arms not cut away yet, whether up or not. */
    public int armsLeft() {
        return arms.length - Integer.bitCount(cut);
    }

    /** The arms standing now. */
    public List<GrasperArm> arms() {
        List<GrasperArm> up = new ArrayList<>();
        for (GrasperArm arm : arms) {
            if (arm != null && arm.isAlive()) {
                up.add(arm);
            }
        }
        return up;
    }

    /** One of its arms was killed. */
    void armCut(int n) {
        cut |= 1 << n;
        this.entityData.set(DATA_ANGRY, GrasperRules.angry(arms.length, armsLeft()));
        playSound(SoundEvents.ELDER_GUARDIAN_HURT, 2.5F, 0.6F);
    }

    @Override
    protected void act(ServerLevel level) {
        ShipRecord ship = SeaMonsters.prey(level, ship());
        ShipBodies.Body body = SeaMonsters.body(level, ship());
        patience(ship != null && body != null);
        if (ship == null || body == null) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        int of = GrasperRules.arms(body.size().x(), body.size().z());
        if (arms.length != of) {
            arms = new GrasperArm[of];
            this.entityData.set(DATA_ANGRY, GrasperRules.angry(of, armsLeft()));
        }
        if (this.tickCount % RAISE_TICKS == 0) {
            raise(level, body, ship);
        }
        boolean held = GrasperRules.held(holding());
        if (held) {
            SeaMonsters.hold(level, ship.id());
            if (!told) {
                SeaMonsters.tell(level, ship.id(), "neroships.notice.held");
            }
        }
        told = held;
        lie(level, body, ship);
        bite(level, body, ship);
    }

    /** Brings up the first arm that is neither up nor cut away. */
    private void raise(ServerLevel level, ShipBodies.Body body, ShipRecord ship) {
        for (int n = 0; n < arms.length; n++) {
            if ((cut & 1 << n) == 0 && (arms[n] == null || arms[n].isRemoved())) {
                arms[n] = GrasperArm.raise(level, this, n, body, ship);
                if (arms[n] != null) {
                    return;
                }
            }
        }
    }

    /** Under the hull, or beside it with its eyes out of the water once it is angry. */
    private void lie(ServerLevel level, ShipBodies.Body body, ShipRecord ship) {
        double x = body.size().x() / 2.0;
        double z = body.size().z() / 2.0;
        double y;
        if (angry()) {
            if (body.size().x() >= body.size().z()) {
                z = side == 0 ? -4 : body.size().z() + 4;
            } else {
                x = side == 0 ? -4 : body.size().x() + 4;
            }
            y = ship.waterline() - 1.9;
        } else {
            y = SeaMonsters.keel(level, ship) - getBbHeight() - 0.3;
        }
        Vec3 to = SeaMonsters.world(body, new Point3(x, 0, z));
        // Under the ship the water is looked at from her keel down: where she was launched there may be none above it.
        double floor = SeaMonsters.floor(level, to.x, angry() ? ship.waterline() : SeaMonsters.keel(level, ship), to.z);
        if (Double.isNaN(floor) && angry()) {
            // No water on this side: try the other.
            side = 1 - side;
        }
        y = Double.isNaN(floor) ? y : Math.max(y, floor + 0.1);
        Vec3 way = new Vec3(to.x - getX(), y - getY(), to.z - getZ());
        double far = way.length();
        setDeltaMovement(far > 0.5 ? way.scale(0.5 / far) : way);
        Vec3 middle = body.bounds().getCenter();
        faceToward(6, middle.x - getX(), middle.z - getZ());
    }

    /** Everybody in the water beside it, and the hull itself once it has come up. */
    private void bite(ServerLevel level, ShipBodies.Body body, ShipRecord ship) {
        if (--biteIn > 0) {
            return;
        }
        biteIn = BITE_TICKS;
        boolean bit = SeaMonsters.hurtNear(level, this, getBoundingBox().inflate(angry() ? 2 : 0.6),
                (float) getAttributeValue(Attributes.ATTACK_DAMAGE)) > 0;
        if (angry() && Math.abs(getY() - ship.waterline()) < 3) {
            Vec3 from = position().add(0, getBbHeight() / 2, 0);
            BlockPos hull = SeaMonsters.toward(level, this, body, from, 7);
            if (hull != null) {
                SeaMonsters.batter(level, ship, hull, 1, 0.5F);
                bit = true;
            }
        }
        if (bit) {
            playSound(SoundEvents.HOGLIN_ATTACK, 2.0F, 0.5F);
        }
    }

    @Override
    protected void leave(ServerLevel level, int ticks) {
        setDeltaMovement(0, -0.12, 0);
        if (ticks > GrasperRules.SINK_TICKS * 2) {
            discard();
        }
    }

    @Override
    protected int savedState() {
        return cut;
    }

    @Override
    protected void loadState(int state) {
        cut = state;
    }

    @Override
    protected void tickDeath() {
        setDeltaMovement(0, -0.1, 0);
        this.deathTime++;
        if (this.deathTime >= 40 && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ELDER_GUARDIAN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ELDER_GUARDIAN_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 2.5F;
    }
}
