package za.co.neroland.neroships.entity;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.block.CannonLoad;
import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.registry.ModEntities;
import za.co.neroland.neroships.server.Pirates;
import za.co.neroland.neroships.server.ShipCombat;
import za.co.neroland.neroships.server.ShotHits;
import za.co.neroland.neroships.ship.combat.Aim;
import za.co.neroland.neroships.ship.combat.CombatRules.Attacker;

/**
 * A cannon shot in the air. The server works out what it hits: ships through their stored blocks, creatures, or the
 * world, which it never breaks. The client flies the same curve in between. It is never saved, and it knows who fired
 * it only as long as it flies.
 */
public class CannonShotEntity extends Entity implements ItemSupplier {

    private static final EntityDataAccessor<Integer> LOAD =
            SynchedEntityData.defineId(CannonShotEntity.class, EntityDataSerializers.INT);
    private static final int LIFE = 160;
    /** Ticks a shot goes on under water. */
    private static final int WATER_TICKS = 4;

    private Entity shooter;
    private int fromShip;
    private Attacker attacker = Attacker.PLAYER;
    private int wet;

    public CannonShotEntity(EntityType<? extends CannonShotEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Fires a shot from {@code from} along {@code aim}; {@code fromShip} is the ship the gun stands on, or 0. */
    public static CannonShotEntity fire(ServerLevel level, Vec3 from, Vec3 aim, CannonLoad load, Entity shooter,
            int fromShip) {
        CannonShotEntity shot = new CannonShotEntity(ModEntities.CANNON_SHOT.get(), level);
        shot.entityData.set(LOAD, load.ordinal());
        shot.shooter = shooter;
        shot.fromShip = fromShip;
        if (fromShip != 0 && ShipCombat.sea(level, fromShip).hostile() && !(shooter instanceof Player)) {
            shot.attacker = Attacker.PIRATE;
        }
        shot.setPos(from.x, from.y - shot.getBbHeight() / 2, from.z);
        shot.setDeltaMovement(aim.normalize().scale(Aim.SPEED));
        level.addFreshEntity(shot);
        return shot;
    }

    @Override
    //? if >=1.20.5 {
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LOAD, CannonLoad.ROUND.ordinal());
    }
    //?} else {
    /*protected void defineSynchedData() {
        this.entityData.define(LOAD, CannonLoad.ROUND.ordinal());
    }
    *///?}

    public CannonLoad load() {
        int n = this.entityData.get(LOAD);
        return n > 0 && n < CannonLoad.values().length ? CannonLoad.values()[n] : CannonLoad.ROUND;
    }

    @Override
    public ItemStack getItem() {
        return load().stack();
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 move = getDeltaMovement();
        Vec3 from = position().add(0, getBbHeight() / 2, 0);
        Vec3 to = from.add(move);
        if (level() instanceof ServerLevel server) {
            if (tickCount > LIFE || !server.hasChunk((int) Math.floor(to.x) >> 4, (int) Math.floor(to.z) >> 4)) {
                discard();
                return;
            }
            if (hit(server, from, to)) {
                discard();
                return;
            }
            if (server.getFluidState(BlockPos.containing(to)).is(FluidTags.WATER)) {
                if (wet++ == 0) {
                    server.sendParticles(ParticleTypes.SPLASH, to.x, Math.ceil(to.y), to.z, 60, 0.4, 0.3, 0.4, 0.2);
                    server.playSound(null, to.x, to.y, to.z, SoundEvents.GENERIC_SPLASH, SoundSource.NEUTRAL, 1.4F, 0.8F);
                }
                if (wet > WATER_TICKS) {
                    discard();
                    return;
                }
                move = move.scale(0.6);
            }
        }
        setPos(getX() + move.x, getY() + move.y, getZ() + move.z);
        setDeltaMovement(move.x * Aim.DRAG, move.y * Aim.DRAG - Aim.GRAVITY, move.z * Aim.DRAG);
    }

    private boolean hit(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 end = to;
        BlockHitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                this));
        if (wall.getType() != HitResult.Type.MISS) {
            end = wall.getLocation();
        }
        ShotHits.ShipHit ship = ShotHits.nearest(level, this, from, end, fromShip);
        if (ship != null) {
            end = ship.at();
        }
        LivingEntity target = null;
        double best = from.distanceToSqr(end);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(1.0),
                this::mayHit)) {
            AABB box = e.getBoundingBox().inflate(0.3);
            Optional<Vec3> at = box.contains(from) ? Optional.of(from) : box.clip(from, end);
            if (at.isPresent() && at.get().distanceToSqr(from) <= best) {
                best = at.get().distanceToSqr(from);
                target = e;
            }
        }
        // The serpent's body and a bent arm reach far outside their boxes.
        ShotHits.CreatureHit part = ShotHits.creature(level, from, end);
        if (part != null && part.at().distanceToSqr(from) <= best && mayHit(part.creature())) {
            target = part.creature();
        }
        if (target != null) {
            float damage = load() == CannonLoad.ROUND ? 16 : load() == CannonLoad.CHAIN ? 7 : 4;
            // A player on deck should live through one.
            damage *= attacker == Attacker.PIRATE ? 0.5F : 1;
            //? if >=1.21.2 {
            target.hurtServer(level, damageSources().thrown(this, shooter), damage);
            //?} else {
            /*target.hurt(damageSources().thrown(this, shooter), damage);
            *///?}
            return true;
        }
        if (ship != null) {
            ShotHits.land(level, ship, load(), attacker, fromShip);
            if (shooter instanceof ServerPlayer by) {
                Pirates.fought(level, ship.body().shipId(), by);
            }
            return true;
        }
        if (wall.getType() != HitResult.Type.MISS) {
            BlockState state = level.getBlockState(wall.getBlockPos());
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), end.x, end.y, end.z, 20, 0.3, 0.3,
                    0.3, 0.1);
            level.playSound(null, end.x, end.y, end.z, SoundEvents.STONE_BUTTON_CLICK_OFF, SoundSource.NEUTRAL, 1.2F,
                    0.7F);
            return true;
        }
        return false;
    }

    /** Players only where the server lets ships fight and players hurt each other, or when no player fired. */
    private boolean mayHit(LivingEntity e) {
        if (!e.isAlive() || e == shooter || e.isSpectator() || e instanceof ArmorStand || !e.isPickable()) {
            return false;
        }
        if (shooter != null && e.getVehicle() == shooter) {
            return false;
        }
        if (e instanceof ServerPlayer player && attacker == Attacker.PLAYER) {
            return NeroShipsConfig.shipCombat() && shooter instanceof ServerPlayer by && by.canHarmPlayer(player);
        }
        return attacker == Attacker.PLAYER || !(e instanceof Corsair);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128 * 128;
    }

    //? if >=1.21.2 {
    @Override
    public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
    //?} else {
    /*@Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
    *///?}
        return false;
    }

    //? if >=1.21.6 {
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
    //?} else {
    /*@Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
    }
    *///?}
}
