package za.co.neroland.neroships.server;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.repair.FieldRepairKitItem;
import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.block.ShipBlockPlaces;
import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.deck.HullWater;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.registry.ModItems;
import za.co.neroland.neroships.registry.ModTags;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.buoyancy.Flooding;
import za.co.neroland.neroships.ship.combat.CombatRules;
import za.co.neroland.neroships.ship.combat.CombatRules.Attacker;
import za.co.neroland.neroships.ship.combat.SeaLife;
import za.co.neroland.neroships.ship.damage.HullDamage;
import za.co.neroland.neroships.ship.damage.LivingHull;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * The world side of a fight at sea: hits on hulls, what they do to the ship's flooding grid, mending, and who is in a
 * fight or slowed. Only the ship's damage is saved (with the ship); everything else is session memory, and nobody's
 * name or id is in it.
 */
public final class ShipCombat {

    /** Blocks that take three round shots. */
    public static final TagKey<Block> HULL_PLATING = TagKey.create(Registries.BLOCK,
            Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, "hull_plating"));

    /** How long a chain shot slows a ship, in ticks, and to what share of her speed. */
    private static final int SLOW_TICKS = 300;
    private static final double SLOW_FACTOR = 0.45;
    /** How long one tick of being held counts. */
    private static final int HOLD_TICKS = 5;

    private static final Map<Integer, Long> LAST_HIT = new HashMap<>();
    private static final Map<Integer, Long> SLOW_UNTIL = new HashMap<>();
    private static final Map<Integer, Long> HELD_UNTIL = new HashMap<>();

    private ShipCombat() {
    }

    static void clear() {
        LAST_HIT.clear();
        SLOW_UNTIL.clear();
        HELD_UNTIL.clear();
    }

    /** Whether the sea is dangerous here: the server's switch, and not on Peaceful. */
    public static boolean dangerous(ServerLevel level) {
        return NeroShipsConfig.dangerousSeas() && level.getDifficulty() != Difficulty.PEACEFUL;
    }

    public static SeaLife sea(ServerLevel level, int shipId) {
        return ShipStore.get(level.getServer()).sea(shipId);
    }

    /** Whether {@code attacker} may harm {@code ship}; {@code fromShip} is the ship the attack comes from, or 0. */
    public static boolean mayDamage(ServerLevel level, ShipRecord ship, Attacker attacker, int fromShip) {
        SeaLife life = sea(level, ship.id());
        return CombatRules.mayDamage(attacker, life.hostile(), ship.crew().owned(), life.peaceful(),
                fromShip == ship.id(), fromShip != 0 && sea(level, fromShip).peaceful(), dangerous(level),
                NeroShipsConfig.shipCombat());
    }

    /**
     * A hit of {@code power} on the block at plot position {@code pos} of {@code ship}. The caller has asked
     * {@link #mayDamage}. Marks a block that keeps water out; anything else only shows the blow.
     */
    public static HullDamage.Outcome strike(ServerLevel level, ShipRecord ship, BlockPos pos, int power) {
        LAST_HIT.put(ship.id(), (long) level.getServer().getTickCount());
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return HullDamage.Outcome.NONE;
        }
        show(level, pos, state);
        if (HullWater.code(state, level, pos) != Flooding.TIGHT) {
            return HullDamage.Outcome.NONE;
        }
        ShipStore store = ShipStore.get(level.getServer());
        SeaLife life = store.sea(ship.id());
        HullDamage.Hit hit = life.damage().hit(cell(ship.plotOrigin(), pos), power, toughness(state));
        if (hit.outcome() == HullDamage.Outcome.NONE) {
            return hit.outcome();
        }
        store.setSea(ship.id(), life.withDamage(hit.damage()));
        if (hit.outcome() == HullDamage.Outcome.HOLED) {
            ShipBuoyancy.recount(ship.id());
        }
        return hit.outcome();
    }

    private static Cell cell(Cell origin, BlockPos pos) {
        return new Cell(pos.getX() - origin.x(), pos.getY() - origin.y(), pos.getZ() - origin.z());
    }

    /** How many round shots a block takes: wood one, stone and metal two, hull plating three. */
    static int toughness(BlockState state) {
        return state.is(HULL_PLATING) ? 3 : state.is(BlockTags.MINEABLE_WITH_PICKAXE) ? 2 : 1;
    }

    /** Living wood in the hulls of ships that are afloat and not in a fight closes its marks, a step at a time. */
    static void tick(MinecraftServer server) {
        if (server.getTickCount() % LivingHull.HEAL_TICKS != 0) {
            return;
        }
        ShipStore store = ShipStore.get(server);
        for (ShipRecord ship : store.snapshot()) {
            if (ship.state() == ShipLifecycle.AFLOAT && store.sea(ship.id()).damage().any()
                    && !fighting(server, ship.id())) {
                heal(ShipTransfer.levelOf(server, ship.dimension()), store, ship);
            }
        }
    }

    private static void heal(ServerLevel level, ShipStore store, ShipRecord ship) {
        if (level == null) {
            return;
        }
        SeaLife life = store.sea(ship.id());
        Cell origin = ship.plotOrigin();
        HullDamage next = LivingHull.heal(life.damage(), c -> {
            BlockPos pos = new BlockPos(origin.x() + c.x(), origin.y() + c.y(), origin.z() + c.z());
            return level.isLoaded(pos) && level.getBlockState(pos).is(ModTags.LIVING_WOOD);
        });
        if (next != life.damage()) {
            store.setSea(ship.id(), life.withDamage(next));
            if (next.holes() != life.damage().holes()) {
                ShipBuoyancy.recount(ship.id());
            }
        }
    }

    private static void show(ServerLevel level, BlockPos pos, BlockState state) {
        Vec3 at = ShipBlockPlaces.seen(level, pos, 0.5);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, 24, 0.5, 0.5, 0.5,
                0.15);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.BLOCKS, 1.4F,
                0.7F + level.getRandom().nextFloat() * 0.2F);
    }

    /** Chains in the rigging: the ship makes less speed for a while. */
    static void slow(ServerLevel level, int shipId) {
        long now = level.getServer().getTickCount();
        LAST_HIT.put(shipId, now);
        SLOW_UNTIL.put(shipId, now + SLOW_TICKS);
    }

    /** Something has hold of the ship. Asked each tick; she makes no way at all until it stops. */
    static void hold(ServerLevel level, int shipId) {
        long now = level.getServer().getTickCount();
        LAST_HIT.put(shipId, now);
        HELD_UNTIL.put(shipId, now + HOLD_TICKS);
    }

    /** Whether something has hold of ship {@code shipId}. */
    public static boolean held(net.minecraft.server.MinecraftServer server, int shipId) {
        return isHeld(shipId, server.getTickCount());
    }

    private static boolean isHeld(int shipId, long now) {
        Long until = HELD_UNTIL.get(shipId);
        return until != null && now < until;
    }

    static double speedFactor(int shipId, long now) {
        if (isHeld(shipId, now)) {
            return 0;
        }
        Long until = SLOW_UNTIL.get(shipId);
        return until != null && now < until ? SLOW_FACTOR : 1.0;
    }

    /** Whether ship {@code shipId} was hit in the last half minute. */
    public static boolean fighting(net.minecraft.server.MinecraftServer server, int shipId) {
        return CombatRules.fighting(LAST_HIT.get(shipId), server.getTickCount());
    }

    /** A block aboard changed: a mark on a block that is gone goes with it. */
    static void blockChanged(Level level, ShipBodies.Body body, BlockPos pos) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        ShipStore store = ShipStore.get(server.getServer());
        SeaLife life = store.sea(body.shipId());
        if (life.damage().any() && level.getBlockState(pos).isAir()) {
            store.setSea(body.shipId(), life.withDamage(life.damage().without(cell(body.plotOrigin(), pos))));
        }
    }

    /**
     * Mends the hull round the ship block at {@code pos} with what {@code player} holds: a Tar Bucket mends every mark
     * within one block and gives the bucket back, Core's Field Repair Kit every mark within two. Nothing is used up
     * when there is nothing to mend. Returns whether the use was a mend.
     */
    public static boolean mend(ServerPlayer player, Level level, BlockPos pos, ItemStack stack) {
        boolean tar = stack.is(ModItems.item("tar_bucket"));
        boolean kit = !tar && FieldRepairKitItem.isKit(stack);
        if (!tar && !kit || !(level instanceof ServerLevel server)) {
            return false;
        }
        ShipBodies.Body body = ShipBodies.plotBodyAt(level, pos.getX(), pos.getY(), pos.getZ(), 0);
        if (body == null) {
            return false;
        }
        ShipStore store = ShipStore.get(server.getServer());
        SeaLife life = store.sea(body.shipId());
        HullDamage next = life.damage().mend(cell(body.plotOrigin(), pos), tar ? 1 : 2);
        if (next == life.damage()) {
            return false;
        }
        store.setSea(body.shipId(), life.withDamage(next));
        ShipBuoyancy.recount(body.shipId());
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
            if (tar) {
                ItemStack bucket = new ItemStack(Items.BUCKET);
                if (!player.getInventory().add(bucket)) {
                    //? if >=26.3 {
                    player.drop(bucket, false, net.minecraft.util.Prediction.SERVER_ONLY);
                    //?} else {
                    /*player.drop(bucket, false);
                    *///?}
                }
            }
        }
        Vec3 at = ShipBlockPlaces.seen(level, pos, 0.5);
        server.playSound(null, at.x, at.y, at.z, tar ? SoundEvents.BUCKET_EMPTY : SoundEvents.SMITHING_TABLE_USE,
                SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }
}
