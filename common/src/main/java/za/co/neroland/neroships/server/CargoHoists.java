package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import za.co.neroland.neroships.block.BerthMarkerBlockEntity;
import za.co.neroland.neroships.block.Nameplates;
import za.co.neroland.neroships.compat.nerologistics.NeroLogisticsCompat;
import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.registry.ModTags;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.cargo.HoistRules;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;
import za.co.neroland.neroships.ship.voyage.CargoOrder;

/**
 * Cargo between a docked ship and the pier. The Cargo Hoists within reach of a berth carry items from the containers
 * beside them into the ship's holds, or from her holds into those containers and into a NeroLogistics item network they
 * touch, as the ship's {@link CargoOrder} for that berth says. The ship's own people give the order at her helm, and
 * whoever brings her in must be allowed to use the land each hoist stands on.
 *
 * <p>Every item is put down before it is taken away, in one server tick, so none is lost or doubled when the server
 * stops between two lifts. Loaded chunks only. Session memory only: ships, blocks and counts, no player, nothing logged.
 */
public final class CargoHoists {

    private static final Map<ServerLevel, Set<BlockPos>> LOADED = new IdentityHashMap<>();
    private static final Map<Integer, Job> JOBS = new HashMap<>();

    /** One ship's handoff at the berth marked at {@code marker}, by the hoists it may use there. */
    private static final class Job {
        final BlockPos marker;
        final CargoOrder order;
        final List<BlockPos> hoists;
        long moved;
        int idle;

        Job(BlockPos marker, CargoOrder order, List<BlockPos> hoists) {
            this.marker = marker;
            this.order = order;
            this.hoists = hoists;
        }
    }

    private CargoHoists() {
    }

    // ---- the hoists --------------------------------------------------------------------------------------------

    public static void add(ServerLevel level, BlockPos pos) {
        LOADED.computeIfAbsent(level, k -> new HashSet<>()).add(pos.immutable());
    }

    public static void remove(ServerLevel level, BlockPos pos) {
        Set<BlockPos> here = LOADED.get(level);
        if (here != null) {
            here.remove(pos);
        }
    }

    /** A use of the hoist at {@code pos}: tells {@code player} which berth it serves and what it is joined to. */
    public static void use(ServerLevel level, BlockPos pos, ServerPlayer player) {
        if (ShipAccess.shipAt(level, pos).isPresent()) {
            player.sendOverlayMessage(Component.translatable("neroships.hoist.aboard"));
            return;
        }
        BerthMarkerBlockEntity marker = Berths.servedBy(level, pos);
        if (marker == null) {
            player.sendOverlayMessage(Component.translatable("neroships.hoist.no_berth", HoistRules.REACH));
            return;
        }
        Component berth = Berths.title(marker);
        boolean network = NeroLogisticsCompat.hasNetwork(level, pos);
        String key = level.hasNeighborSignal(pos) ? "neroships.hoist.held"
                : !beside(level, pos).isEmpty() ? network ? "neroships.hoist.both" : "neroships.hoist.container"
                : network ? "neroships.hoist.network" : "neroships.hoist.nothing";
        player.sendOverlayMessage(Component.translatable(key, berth));
    }

    // ---- a handoff ---------------------------------------------------------------------------------------------

    /**
     * Starts what {@code order} asks for {@code ship}, which lies in {@code marker}'s berth, with the hoists there on
     * land {@code who} may use. Any handoff of hers still going on ends. Tells {@code who} when no hoist can do it.
     */
    static void start(ServerLevel level, ShipRecord ship, BerthMarkerBlockEntity marker, CargoOrder order,
            ServerPlayer who) {
        JOBS.remove(ship.id());
        if (order == CargoOrder.NONE) {
            return;
        }
        List<BlockPos> hoists = new ArrayList<>();
        boolean refused = false;
        for (BlockPos pos : LOADED.getOrDefault(level, Set.of())) {
            if (!serves(marker, pos) || ShipAccess.shipAt(level, pos).isPresent()) {
                continue;
            }
            if (Nameplates.mayLetter(level, pos, who)) {
                hoists.add(pos);
            } else {
                refused = true;
            }
        }
        if (hoists.isEmpty()) {
            ShipNotices.warn(who, title(order), Component.translatable(refused ? "neroships.hoist.notice.refused"
                    : "neroships.hoist.notice.none"));
            return;
        }
        hoists.sort(BlockPos::compareTo);
        JOBS.put(ship.id(), new Job(marker.getBlockPos().immutable(), order, hoists));
    }

    static boolean serves(BerthMarkerBlockEntity marker, BlockPos pos) {
        return HoistRules.serves(marker.berth().rect(), marker.getBlockPos().getY(), pos.getX(), pos.getY(),
                pos.getZ());
    }

    /** Whether the hoists are still working on ship {@code shipId}. */
    public static boolean working(int shipId) {
        return JOBS.containsKey(shipId);
    }

    static void tick(MinecraftServer server) {
        if (JOBS.isEmpty() || server.getTickCount() % HoistRules.LIFT_TICKS != 0) {
            return;
        }
        ShipStore store = ShipStore.get(server);
        for (Iterator<Map.Entry<Integer, Job>> it = JOBS.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Integer, Job> e = it.next();
            ShipRecord ship = store.ship(e.getKey()).orElse(null);
            if (ship == null || !lift(server, ship, e.getValue())) {
                it.remove();
            }
        }
    }

    /** One lift of every hoist at work on {@code ship}. False when the handoff is over. */
    private static boolean lift(MinecraftServer server, ShipRecord ship, Job job) {
        ServerLevel level = ShipTransfer.levelOf(server, ship.dimension());
        if (level == null || ship.state() != ShipLifecycle.AFLOAT) {
            return false;
        }
        BerthMarkerBlockEntity marker = Berths.lyingAt(level, ship);
        if (!ship.anchored() || marker == null || !marker.getBlockPos().equals(job.marker)) {
            finish(ship, job, null);
            return false;
        }
        ShipBuoyancy.State buoy = ShipBuoyancy.known(ship.id());
        if (job.order == CargoOrder.LOAD && buoy != null && buoy.overloaded()) {
            finish(ship, job, "neroships.hoist.notice.laden");
            return false;
        }
        List<Container> holds = holds(level, ship);
        long moved = 0;
        boolean held = false;
        for (BlockPos pos : job.hoists) {
            if (!LOADED.getOrDefault(level, Set.of()).contains(pos)) {
                continue;
            }
            if (level.hasNeighborSignal(pos)) {
                held = true;
                continue;
            }
            int n = job.order == CargoOrder.LOAD ? load(level, pos, holds) : unload(level, pos, holds);
            if (n > 0) {
                level.playSound(null, pos, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.6f, 0.7f);
            }
            moved += n;
        }
        job.moved += moved;
        job.idle = HoistRules.idle(job.idle, moved, held);
        if (HoistRules.done(job.idle)) {
            finish(ship, job, job.moved > 0 ? null : job.order == CargoOrder.LOAD ? "neroships.hoist.notice.no_goods"
                    : "neroships.hoist.notice.no_cargo");
            return false;
        }
        return true;
    }

    /** Tells the ship's pilot how it went: {@code key}'s line, or how many items were moved. */
    private static void finish(ShipRecord ship, Job job, String key) {
        if (key == null && job.moved == 0) {
            return;
        }
        ShipPilots.pilotOf(ship.id()).ifPresent(pilot -> ShipNotices.info(pilot, title(job.order), key == null
                ? Component.translatable("neroships.hoist.notice.moved", job.moved) : Component.translatable(key)));
    }

    private static Component title(CargoOrder order) {
        return Component.translatable("neroships.hoist.notice." + order.id());
    }

    // ---- containers --------------------------------------------------------------------------------------------

    /** The ship's holds: the containers aboard whose block is in {@code neroships:cargo_holds}, in a fixed order. */
    private static List<Container> holds(ServerLevel level, ShipRecord ship) {
        Cell o = ship.plotOrigin();
        Cell size = ship.size();
        List<BlockEntity> found = new ArrayList<>();
        for (int cx = o.x() >> 4; cx <= (o.x() + size.x() - 1) >> 4; cx++) {
            for (int cz = o.z() >> 4; cz <= (o.z() + size.z() - 1) >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    BlockPos p = be.getBlockPos();
                    if (be instanceof Container && !be.isRemoved() && be.getBlockState().is(ModTags.CARGO_HOLDS)
                            && p.getX() >= o.x() && p.getX() < o.x() + size.x() && p.getY() >= o.y()
                            && p.getY() < o.y() + size.y() && p.getZ() >= o.z() && p.getZ() < o.z() + size.z()) {
                        found.add(be);
                    }
                }
            }
        }
        found.sort((a, b) -> a.getBlockPos().compareTo(b.getBlockPos()));
        List<Container> out = new ArrayList<>(found.size());
        found.forEach(be -> out.add((Container) be));
        return out;
    }

    /** A container on the pier and the side of it the hoist is on. */
    private record Beside(Container container, Direction face) {
    }

    private static List<Beside> beside(ServerLevel level, BlockPos hoist) {
        List<Beside> out = new ArrayList<>();
        for (Direction d : Direction.values()) {
            BlockPos at = hoist.relative(d);
            Container c = level.hasChunk(at.getX() >> 4, at.getZ() >> 4) ? HopperBlockEntity.getContainerAt(level, at)
                    : null;
            if (c != null) {
                out.add(new Beside(c, d.getOpposite()));
            }
        }
        return out;
    }

    private static int load(ServerLevel level, BlockPos hoist, List<Container> holds) {
        int left = NeroShipsConfig.cargoHoistRate();
        for (Beside from : beside(level, hoist)) {
            left -= move(from.container(), from.face(), left, stack -> {
                ItemStack rest = stack;
                for (Container hold : holds) {
                    rest = rest.isEmpty() ? rest : HopperBlockEntity.addItem(null, hold, rest, Direction.UP);
                }
                return rest.getCount();
            });
        }
        return NeroShipsConfig.cargoHoistRate() - left;
    }

    private static int unload(ServerLevel level, BlockPos hoist, List<Container> holds) {
        int left = NeroShipsConfig.cargoHoistRate();
        List<Beside> ashore = beside(level, hoist);
        for (Container hold : holds) {
            left -= move(hold, Direction.DOWN, left, stack -> {
                ItemStack rest = stack;
                for (Beside to : ashore) {
                    rest = rest.isEmpty() ? rest : HopperBlockEntity.addItem(null, to.container(), rest, to.face());
                }
                return rest.isEmpty() ? 0 : rest.getCount() - NeroLogisticsCompat.insert(level, hoist, rest);
            });
        }
        return NeroShipsConfig.cargoHoistRate() - left;
    }

    /** Puts a stack down somewhere and answers how many of it were left over. It may change the stack it is given. */
    @FunctionalInterface
    private interface Drop {
        int leftOver(ItemStack stack);
    }

    /**
     * Moves up to {@code most} items out of {@code from} through {@code face}: a copy of each stack is put down first,
     * then exactly what was taken there leaves its slot. An item that found no room is not offered again this lift.
     */
    private static int move(Container from, Direction face, int most, Drop drop) {
        int moved = 0;
        List<ItemStack> noRoom = new ArrayList<>();
        int[] slots = from instanceof WorldlyContainer w ? w.getSlotsForFace(face) : null;
        int n = slots == null ? from.getContainerSize() : slots.length;
        for (int i = 0; i < n && moved < most; i++) {
            int slot = slots == null ? i : slots[i];
            ItemStack stack = from.getItem(slot);
            if (stack.isEmpty() || from instanceof WorldlyContainer w && !w.canTakeItemThroughFace(slot, stack, face)) {
                continue;
            }
            ItemStack one = stack.copyWithCount(1);
            if (noRoom.stream().anyMatch(s -> ItemStack.matches(s, one))) {
                continue;
            }
            int offered = Math.min(stack.getCount(), most - moved);
            int taken = offered - drop.leftOver(stack.copyWithCount(offered));
            if (taken < offered) {
                noRoom.add(one);
            }
            if (taken > 0) {
                from.removeItem(slot, taken);
                from.setChanged();
                moved += taken;
            }
        }
        return moved;
    }

    static void clear() {
        LOADED.clear();
        JOBS.clear();
    }
}
