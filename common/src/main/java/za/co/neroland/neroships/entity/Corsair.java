package za.co.neroland.neroships.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?}
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.registry.ModItems;
import za.co.neroland.neroships.server.Boarders;
import za.co.neroland.neroships.server.Pirates;
import za.co.neroland.neroships.ship.combat.Leap;
import za.co.neroland.neroships.ship.pose.Point3;

/**
 * One of a pirate ship's crew. A corsair keeps to the deck, goes for whoever is on it, and leaps across to a ship that
 * lies close or is grappled. Moving decks are no ground for vanilla's path finder, so it walks straight at what it wants
 * and looks one step ahead for the edge. It saves the number of its ship and its role, nothing else.
 */
public class Corsair extends Monster {

    private static final EntityDataAccessor<Integer> DATA_ROLE =
            SynchedEntityData.defineId(Corsair.class, EntityDataSerializers.INT);
    private static final String SHIP = "neroships_ship";
    private static final String ROLE = "neroships_role";
    private static final double SIGHT = 26;
    private static final double REACH = 1.9;
    private static final int BLOW_REST = 24;
    private static final int LEAP_REST = 90;
    /** Ticks in the water, or without a ship, before one is lost. */
    private static final int LOST = 240;
    /** Ticks in the water before one has climbed back up the side of their ship. */
    private static final int SWIM = 100;

    private int ship;
    private Player foe;
    private int nextBlow;
    private int nextLeap = 60;
    private int lost;
    private Vec3 stroll;

    public Corsair(EntityType<? extends Corsair> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 24.0).add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ROLE, 0);
    }

    /** What a corsair is aboard: it sets their look and strength. */
    public enum Role {
        DECKHAND(24, 4),
        BOSUN(34, 5),
        CAPTAIN(56, 7);

        private final double health;
        private final double damage;

        Role(double health, double damage) {
            this.health = health;
            this.damage = damage;
        }
    }

    public Role role() {
        return Role.values()[Math.floorMod(this.entityData.get(DATA_ROLE), Role.values().length)];
    }

    /** Signs on to ship {@code ship} as {@code role}. */
    public void enlist(int ship, Role role) {
        this.ship = ship;
        this.entityData.set(DATA_ROLE, role.ordinal());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(role.health);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(role.damage);
        setHealth(getMaxHealth());
        this.xpReward = role == Role.CAPTAIN ? 30 : role == Role.BOSUN ? 14 : 8;
    }

    /** The ship they belong to, or 0. */
    public int ship() {
        return ship;
    }

    // ---- what they do --------------------------------------------------------------------------------------------

    @Override
    protected void registerGoals() {
    }

    //? if >=1.21.2 {
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        act(level);
    }
    //?} else {
    /*@Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (level() instanceof ServerLevel server) {
            act(server);
        }
    }
    *///?}

    private void act(ServerLevel level) {
        resetFallDistance();
        nextBlow--;
        nextLeap--;
        boolean gone = isInWater() || ship != 0 && !Boarders.sails(level, ship);
        lost = gone ? lost + 1 : 0;
        if (isInWater() && lost == SWIM) {
            Vec3 aboard = Boarders.backAboard(level, ship);
            if (aboard != null) {
                this.snapTo(aboard.x, aboard.y, aboard.z, getYRot(), 0);
                setDeltaMovement(Vec3.ZERO);
                return;
            }
        }
        if (lost > LOST) {
            discard();
            return;
        }
        if (tickCount % 10 == 0 || foe != null && !fair(foe)) {
            foe = find(level);
            setAggressive(foe != null);
        }
        setTarget(foe);
        if (foe != null) {
            fight(level, foe);
        } else {
            idle();
        }
    }

    private boolean fair(Player player) {
        return player.isAlive() && !player.isSpectator() && !player.getAbilities().instabuild
                && player.level() == level() && distanceToSqr(player) < SIGHT * SIGHT * 1.5;
    }

    /** Whoever struck last, or the closest in sight. */
    private Player find(ServerLevel level) {
        if (getLastHurtByMob() instanceof Player by && fair(by)) {
            return by;
        }
        Player best = null;
        double closest = SIGHT * SIGHT;
        for (ServerPlayer p : level.players()) {
            double d = distanceToSqr(p);
            if (d < closest && fair(p)) {
                closest = d;
                best = p;
            }
        }
        return best;
    }

    private void fight(ServerLevel level, Player target) {
        getLookControl().setLookAt(target, 30, 30);
        double flat = Math.hypot(target.getX() - getX(), target.getZ() - getZ());
        double rise = target.getY() - getY();
        if (flat < REACH && Math.abs(rise) < 2) {
            setZza(0);
            if (nextBlow <= 0) {
                nextBlow = BLOW_REST;
                //? if >=26.3 {
                swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT);
                //?} else {
                /*swing(InteractionHand.MAIN_HAND);
                *///?}
                this.doHurtTarget(level, target);
            }
            return;
        }
        if (nextLeap <= 0 && onGround() && flat > 3 && flat < Leap.REACH && Math.abs(rise) < 9
                && Boarders.mayLeap(level, this, target)) {
            nextLeap = LEAP_REST + random.nextInt(40);
            Point3 v = Leap.speed(new Point3(getX(), getY(), getZ()),
                    new Point3(target.getX(), target.getY(), target.getZ()));
            setDeltaMovement(v.x(), v.y(), v.z());
            setOnGround(false);
            return;
        }
        walk(target.position(), 1.0);
    }

    private void idle() {
        if (stroll != null && (position().distanceToSqr(stroll) < 1 || random.nextInt(60) == 0)) {
            stroll = null;
        } else if (stroll != null) {
            walk(stroll, 0.55);
        } else if (random.nextInt(120) == 0) {
            stroll = position().add(random.nextGaussian() * 3, 0, random.nextGaussian() * 3);
        }
    }

    /** One step toward {@code to}, unless it leads over the edge; a step up is jumped. */
    private void walk(Vec3 to, double pace) {
        Vec3 way = new Vec3(to.x - getX(), 0, to.z - getZ());
        if (way.lengthSqr() < 0.04 || !onGround() && !isInWater()) {
            return;
        }
        Vec3 step = way.normalize();
        for (double turn : new double[] {0, 45, -45, 80, -80}) {
            Vec3 dir = step.yRot((float) Math.toRadians(turn));
            if (footing(dir)) {
                getMoveControl().setWantedPosition(getX() + dir.x * 2, getY(), getZ() + dir.z * 2, pace);
                if (horizontalCollision && clear(getBoundingBox().move(dir.x * 0.6, 1.05, dir.z * 0.6))) {
                    getJumpControl().jump();
                }
                return;
            }
        }
    }

    private boolean clear(AABB box) {
        return !ShipBodies.anyShipBlock(this, level(), box) && level().noCollision(this, box);
    }

    /** Whether there is a deck or ground a step ahead, no more than a short drop down. */
    private boolean footing(Vec3 dir) {
        if (isInWater()) {
            return true;
        }
        AABB ahead = getBoundingBox().move(dir.x * 0.7, 0, dir.z * 0.7);
        AABB below = new AABB(ahead.minX, ahead.minY - 1.3, ahead.minZ, ahead.maxX, ahead.minY + 0.1, ahead.maxZ);
        return !clear(below);
    }

    // ---- hurt and lost -------------------------------------------------------------------------------------------

    //? if >=1.21.2 {
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        struck(level, source);
        return hurt;
    }
    //?} else {
    /*@Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (level() instanceof ServerLevel server) {
            struck(server, source);
        }
        return hurt;
    }
    *///?}

    private void struck(ServerLevel level, DamageSource source) {
        if (source.getEntity() instanceof ServerPlayer player) {
            Pirates.fought(level, ship, player);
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
        if (!byPlayer) {
            return;
        }
        switch (role()) {
            case DECKHAND -> drop(random.nextInt(3) == 0 ? ModItems.item("round_shot") : Items.GOLD_NUGGET,
                    1 + random.nextInt(3));
            case BOSUN -> {
                drop(ModItems.item("round_shot"), 1 + random.nextInt(4));
                drop(Items.GOLD_NUGGET, 3 + random.nextInt(5));
            }
            case CAPTAIN -> {
                drop(Items.EMERALD, 2 + random.nextInt(4));
                drop(Items.GOLD_INGOT, 2 + random.nextInt(3));
            }
        }
    }

    private void drop(Item item, int count) {
        ItemStack stack = new ItemStack(item, count);
        //? if >=1.21.2 {
        spawnAtLocation((ServerLevel) level(), stack);
        //?} else {
        /*spawnAtLocation(stack);
        *///?}
    }

    /** Their ship decides how long they stay. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return ship == 0;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return foe == null ? SoundEvents.PILLAGER_AMBIENT : SoundEvents.VINDICATOR_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VINDICATOR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VINDICATOR_DEATH;
    }

    private void restore(int savedShip, int savedRole) {
        this.ship = savedShip;
        this.entityData.set(DATA_ROLE, savedRole);
    }

    //? if >=1.21.6 {
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt(SHIP, ship);
        output.putInt(ROLE, role().ordinal());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        restore(input.getIntOr(SHIP, 0), input.getIntOr(ROLE, 0));
    }
    //?} else {
    /*@Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(SHIP, ship);
        tag.putInt(ROLE, role().ordinal());
    }
    *///?}

    //? if >=1.21.5 <1.21.6 {
    /*@Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        restore(tag.getIntOr(SHIP, 0), tag.getIntOr(ROLE, 0));
    }
    *///?}

    //? if <1.21.5 {
    /*@Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        restore(tag.getInt(SHIP), tag.getInt(ROLE));
    }
    *///?}
}
