package za.co.neroland.neroships.entity;

import java.util.UUID;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?}
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.server.SeaMonsters;
import za.co.neroland.neroships.ship.combat.Swim;
import za.co.neroland.neroships.ship.pose.Point3;

/**
 * What the creatures of dangerous seas share. The server moves them itself, a step a tick, only through loaded chunks;
 * water, air, falling and other creatures don't push or harm them. Each may belong to a ship, whose number is all it
 * saves: who fought it is session memory, in {@link SeaMonsters}.
 */
public abstract class SeaMonster extends Monster {

    private static final String SHIP = "neroships_ship";
    /** Ticks without a ship it may act against before it goes. */
    private static final int PATIENCE = 40;

    private int ship;
    private int lost;
    private int leaving;

    protected SeaMonster(EntityType<? extends SeaMonster> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    /** One tick of what it does; not called while its AI is switched off. */
    protected abstract void act(ServerLevel level);

    /** One tick of going away, {@code ticks} after it began. */
    protected abstract void leave(ServerLevel level, int ticks);

    /** The ship it came for, or 0. */
    public int ship() {
        return ship;
    }

    public void setShip(int ship) {
        this.ship = ship;
    }

    /** Whether it has given up and is on its way out. */
    public boolean leaving() {
        return leaving > 0;
    }

    /** Sends it away for good. */
    public void goAway() {
        if (leaving == 0) {
            leaving = 1;
        }
    }

    /** Asked each tick: with {@code prey} false for {@value #PATIENCE} ticks on end it goes away. */
    protected void patience(boolean prey) {
        lost = prey ? 0 : lost + 1;
        if (lost > PATIENCE) {
            goAway();
        }
    }

    /** The creature those who fight this one are fighting: itself, or what it is a part of. */
    public UUID fight() {
        return getUUID();
    }

    /** The milestone for having fought it when it dies, or null. */
    public Identifier milestone() {
        return null;
    }

    //? if >=1.21.2 {
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        think(level);
    }
    //?} else {
    /*@Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (level() instanceof ServerLevel server) {
            think(server);
        }
    }
    *///?}

    private void think(ServerLevel level) {
        if (leaving > 0) {
            leave(level, leaving++);
        } else {
            act(level);
        }
    }

    /** Its AI is above; vanilla's goals would walk it about. */
    @Override
    protected void registerGoals() {
    }

    @Override
    public void tick() {
        // It breathes water; the vanilla ways to say so differ between Minecraft versions.
        setAirSupply(getMaxAirSupply());
        super.tick();
    }

    @Override
    public void travel(Vec3 input) {
        if (!level().isClientSide()) {
            move(MoverType.SELF, getDeltaMovement());
        }
    }

    /** Faces {@code yaw}, head and body. */
    protected void face(double yaw) {
        setYRot((float) yaw);
        setYBodyRot((float) yaw);
        setYHeadRot((float) yaw);
    }

    protected void faceToward(double turn, double x, double z) {
        if (x * x + z * z > 1.0e-6) {
            face(Swim.turn(getYRot(), Swim.yaw(x, z), turn));
        }
    }

    protected Point3 at() {
        return new Point3(getX(), getY(), getZ());
    }

    /** Hurts {@code target} for {@code damage}, as this creature's doing. */
    public boolean harm(ServerLevel level, Entity target, float damage) {
        return target.hurtServer(level, damageSources().mobAttack(this), damage);
    }

    //? if >=1.21.2 {
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        broadside(source);
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt) {
            SeaMonsters.fought(this, source);
        }
        return hurt;
    }
    //?} else {
    /*@Override
    public boolean hurt(DamageSource source, float amount) {
        broadside(source);
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            SeaMonsters.fought(this, source);
        }
        return hurt;
    }
    *///?}

    /** Every shot of a broadside counts, also those that land in the same moment. */
    private void broadside(DamageSource source) {
        if (source.getDirectEntity() instanceof CannonShotEntity) {
            this.lastHurt = 0;
        }
    }

    @Override
    public void die(DamageSource source) {
        boolean before = this.dead;
        // The blow that kills counts too, and this runs before hurt() has returned.
        if (!level().isClientSide()) {
            SeaMonsters.fought(this, source);
        }
        super.die(source);
        if (!before && this.dead && level() instanceof ServerLevel server) {
            slain(server);
        }
    }

    /** It has just died. */
    protected void slain(ServerLevel level) {
        SeaMonsters.slain(level, this);
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (reason.shouldDestroy() && !level().isClientSide()) {
            SeaMonsters.gone(this);
        }
    }

    /** Its ship decides when it goes, not how long nobody came near; far out of sight it goes at once. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return distance > 128 * 128;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128 * 128;
    }

    //? if >=1.21 {
    @Override
    public boolean canUsePortal(boolean ignorePassengers) {
        return false;
    }
    //?} else {
    /*@Override
    public boolean canChangeDimensions() {
        return false;
    }
    *///?}

    //? if >=1.21.6 {
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt(SHIP, ship);
        output.putInt("neroships_state", savedState());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        ship = input.getIntOr(SHIP, 0);
        loadState(input.getIntOr("neroships_state", 0));
    }
    //?} else if >=1.21.5 {
    /*@Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(SHIP, ship);
        tag.putInt("neroships_state", savedState());
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ship = tag.getIntOr(SHIP, 0);
        loadState(tag.getIntOr("neroships_state", 0));
    }
    *///?} else {
    /*@Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(SHIP, ship);
        tag.putInt("neroships_state", savedState());
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ship = tag.getInt(SHIP);
        loadState(tag.getInt("neroships_state"));
    }
    *///?}

    /** One number of its own that is saved with it. */
    protected int savedState() {
        return 0;
    }

    protected void loadState(int state) {
    }
}
