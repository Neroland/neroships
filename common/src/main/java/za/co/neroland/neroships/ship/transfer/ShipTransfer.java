package za.co.neroland.neroships.ship.transfer;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerolandcore.protection.ClaimChecks;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.block.ShipHelmBlock;
import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.server.ServerShipBodies;
import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.ShipBlocks;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.crew.ShipCrew;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.hull.HullScanner;
import za.co.neroland.neroships.ship.pose.GridRotation;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.PlotChunks;
import za.co.neroland.neroships.ship.storage.PlotLayout;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.use.PlotSpace;

/**
 * Launch (world to plot) and mooring (plot to world), each one journalled transfer, plus recovery of a transfer that
 * did not finish. Server thread only; one transfer at a time.
 *
 * <p>Order for both directions: snapshot every block, open the journal entry ({@code PREPARED}) and save it, write
 * every destination ({@code COPIED}, saved), remove every source top-down with its container emptied
 * ({@code CLEARED}, saved), check every destination, send the held-back neighbour updates once, settle the record and
 * the plot's chunk ticket, delete the entry. Recovery finishes an entry from its snapshot alone (see
 * {@link JournalMachine}). Logs carry ship ids and counts only, never a position.
 */
public final class ShipTransfer {

    /** Test hook: stop a transfer after a phase, leaving its journal entry open as a crash would. */
    public enum StopAt {
        NONE,
        AFTER_PREPARE,
        AFTER_COPY,
        AFTER_CLEAR
    }

    /**
     * A transfer's outcome. {@code message} is for the player or operator who asked (never logged); {@code where} is
     * the refused cell when a mooring is blocked.
     */
    public record Result(boolean ok, Component message, int shipId, Optional<BlockPos> where) {

        static Result fail(String key, Object... args) {
            return new Result(false, Component.translatable(key, args), 0, Optional.empty());
        }

        static Result blocked(String key, BlockPos at, Object... extra) {
            Object[] args = new Object[3 + extra.length];
            args[0] = at.getX();
            args[1] = at.getY();
            args[2] = at.getZ();
            System.arraycopy(extra, 0, args, 3, extra.length);
            return new Result(false, Component.translatable(key, args), 0, Optional.of(at));
        }
    }

    private ShipTransfer() {
    }

    // ---- launch -----------------------------------------------------------------------------------------------

    public static Result launch(ServerLevel level, BlockPos helmPos) {
        return launch(level, helmPos, StopAt.NONE);
    }

    public static Result launch(ServerLevel level, BlockPos helmPos, StopAt stop) {
        return launch(level, helmPos, stop, null);
    }

    /**
     * Launches the hull around {@code helmPos}. With a {@code launcher}, every hull block must be one Core's claim
     * protection lets them interact with, and the ship is theirs; without one (the gallery, tests) it is unowned. A new
     * ship lies at anchor.
     */
    public static Result launch(ServerLevel level, BlockPos helmPos, StopAt stop, ServerPlayer launcher) {
        MinecraftServer server = level.getServer();
        ShipStore store = ShipStore.get(server);
        if (store.journal().isPresent()) {
            return Result.fail("neroships.transfer.busy");
        }
        BlockState helm = level.getBlockState(helmPos);
        if (!(helm.getBlock() instanceof ShipHelmBlock)) {
            return Result.fail("neroships.launch.no_helm");
        }
        String helmDimension = level.dimension().identifier().toString();
        for (ShipRecord afloat : store.snapshot()) {
            // A helm in a ship's own plot is that ship's helm, used aboard: the ship is already launched.
            if (afloat.dimension().equals(helmDimension) && PlotSpace.inHull(afloat.plotOrigin(), afloat.size(),
                    helmPos.getX(), helmPos.getY(), helmPos.getZ())) {
                return Result.fail("neroships.launch.afloat", afloat.id());
            }
        }
        HullScanner.Limits limits = HullScanner.PROOF_LIMITS;
        HullScanner.Result scan = HullScanner.scan(ShipBlocks.cell(helmPos), new LevelHullProbe(level), limits);
        switch (scan.status()) {
            case TOO_MANY_BLOCKS:
                return Result.fail("neroships.launch.too_many", limits.maxBlocks());
            case TOO_LARGE:
                return Result.fail("neroships.launch.too_large", limits.maxSpan());
            case UNLOADED:
                return Result.fail("neroships.launch.unloaded");
            case NOT_HULL:
                return Result.fail("neroships.launch.no_helm");
            default:
                break;
        }
        if (launcher != null && ClaimChecks.active()) {
            for (Cell c : scan.cells()) {
                if (!ClaimChecks.mayInteract(launcher, level, ShipBlocks.pos(c))) {
                    return Result.fail("neroships.launch.protected");
                }
            }
        }
        String dimension = level.dimension().identifier().toString();
        PlotLayout layout = PlotLayout.fromBlocks(NeroShipsConfig.plotOriginX(), NeroShipsConfig.plotOriginZ(),
                NeroShipsConfig.plotBaseY());
        if (!layout.fitsHeight(level.getMinY(), level.getMaxY())) {
            return Result.fail("neroships.launch.no_plot");
        }
        int plotIndex = store.freePlotIndex(dimension);
        Cell origin = layout.origin(plotIndex);
        PlotChunks.claim(level, layout.centreChunkX(plotIndex), layout.centreChunkZ(plotIndex));
        PlotChunks.clear(level, origin);

        Cell min = scan.min();
        List<ShipJournal.Block> blocks = new ArrayList<>(scan.cells().size());
        for (Cell c : scan.cells()) {
            BlockPos from = ShipBlocks.pos(c);
            Cell to = origin.plus(c.minus(min));
            BlockState state = level.getBlockState(from);
            CompoundTag stateTag = NbtUtils.writeBlockState(state);
            CompoundTag prior = NbtUtils.writeBlockState(level.getBlockState(ShipBlocks.pos(to)));
            blocks.add(new ShipJournal.Block(c, to, stateTag, stateTag, prior,
                    Optional.ofNullable(BlockMoves.saveBlockEntity(level, from))));
        }
        Heading bow = helm.hasProperty(HorizontalDirectionalBlock.FACING)
                ? ShipBlocks.heading(helm.getValue(HorizontalDirectionalBlock.FACING))
                : Heading.NORTH;
        ShipRecord ship = new ShipRecord(store.claimId(), dimension, plotIndex, origin, scan.size(),
                ShipBlocks.cell(helmPos).minus(min),
                ShipPose.atCellCentre(helmPos.getX(), helmPos.getY(), helmPos.getZ(), 0), bow,
                ShipLifecycle.LAUNCHING, launcher == null ? ShipCrew.NONE : ShipCrew.ownedBy(launcher.getUUID()), "",
                true);
        ShipJournal entry = new ShipJournal(JournalMachine.Kind.LAUNCH, JournalMachine.Phase.PREPARED, ship, blocks);
        store.put(ship);
        store.setJournal(entry);
        ShipStore.saveNow(server);
        if (stop == StopAt.AFTER_PREPARE) {
            return new Result(true, Component.empty(), ship.id(), Optional.empty());
        }
        Result result = runForward(server, level, store, entry, stop);
        if (result.ok() && stop == StopAt.NONE) {
            NeroShipsCommon.LOGGER.info("[NeroShips] ship {} launched ({} blocks)", ship.id(), blocks.size());
        }
        return result;
    }

    // ---- mooring ----------------------------------------------------------------------------------------------

    /** Moors a ship at its current pose, snapped to the block grid and the nearest cardinal heading. */
    public static Result moor(MinecraftServer server, int shipId) {
        return moor(server, shipId, StopAt.NONE);
    }

    public static Result moor(MinecraftServer server, int shipId, StopAt stop) {
        ShipStore store = ShipStore.get(server);
        if (store.journal().isPresent()) {
            return Result.fail("neroships.transfer.busy");
        }
        ShipRecord ship = store.ship(shipId).filter(r -> r.state() == ShipLifecycle.AFLOAT).orElse(null);
        if (ship == null) {
            return Result.fail("neroships.command.no_ship");
        }
        ServerLevel level = levelOf(server, ship.dimension());
        if (level == null) {
            return Result.fail("neroships.moor.no_dimension");
        }
        PlotChunks.claim(level, ship);
        int turns = ship.pose().nearestQuarterTurns();
        Rotation rotation = ShipBlocks.rotation(turns);
        Cell helmWorld = new Cell((int) Math.floor(ship.pose().x()), (int) Math.floor(ship.pose().y()),
                (int) Math.floor(ship.pose().z()));
        Cell origin = ship.plotOrigin();
        Cell size = ship.size();

        List<ShipJournal.Block> blocks = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = 0; y < size.y(); y++) {
            for (int x = 0; x < size.x(); x++) {
                for (int z = 0; z < size.z(); z++) {
                    Cell local = new Cell(x, y, z);
                    Cell from = origin.plus(local);
                    cursor.set(from.x(), from.y(), from.z());
                    BlockState state = level.getBlockState(cursor);
                    if (state.isAir()) {
                        continue;
                    }
                    Cell to = GridRotation.toWorld(local, ship.helm(), helmWorld, turns);
                    BlockPos dest = ShipBlocks.pos(to);
                    Result refused = checkDestination(level, ship, dest);
                    if (refused != null) {
                        return refused;
                    }
                    BlockState prior = level.getBlockState(dest);
                    blocks.add(new ShipJournal.Block(from, to, NbtUtils.writeBlockState(state),
                            NbtUtils.writeBlockState(state.rotate(rotation)), NbtUtils.writeBlockState(prior),
                            Optional.ofNullable(BlockMoves.saveBlockEntity(level, cursor.immutable()))));
                }
            }
        }
        if (blocks.isEmpty()) {
            return Result.fail("neroships.command.no_ship");
        }
        ShipRecord mooring = ship.withState(ShipLifecycle.MOORING);
        ShipJournal entry = new ShipJournal(JournalMachine.Kind.MOOR, JournalMachine.Phase.PREPARED, mooring, blocks);
        store.put(mooring);
        store.setJournal(entry);
        ShipStore.saveNow(server);
        if (stop == StopAt.AFTER_PREPARE) {
            return new Result(true, Component.empty(), ship.id(), Optional.empty());
        }
        Result result = runForward(server, level, store, entry, stop);
        if (result.ok() && stop == StopAt.NONE) {
            NeroShipsCommon.LOGGER.info("[NeroShips] ship {} moored ({} blocks)", ship.id(), blocks.size());
        }
        return result;
    }

    /** {@code null} when a hull block may be written at {@code dest}, else the refusal naming the cell. */
    private static Result checkDestination(ServerLevel level, ShipRecord ship, BlockPos dest) {
        if (level.isOutsideBuildHeight(dest)) {
            return Result.blocked("neroships.moor.outside", dest);
        }
        if (!level.isLoaded(dest)) {
            return Result.blocked("neroships.moor.unloaded", dest);
        }
        Cell o = ship.plotOrigin();
        if (dest.getX() >= o.x() - 1 && dest.getX() <= o.x() + PlotLayout.PLOT_WIDTH
                && dest.getY() >= o.y() - 1 && dest.getY() <= o.y() + PlotLayout.PLOT_HEIGHT
                && dest.getZ() >= o.z() - 1 && dest.getZ() <= o.z() + PlotLayout.PLOT_WIDTH) {
            return Result.blocked("neroships.moor.in_plot", dest);
        }
        BlockState there = level.getBlockState(dest);
        if (!there.isAir() && !there.liquid()) {
            return Result.blocked("neroships.moor.blocked", dest, there.getBlock().getName());
        }
        return null;
    }

    /** Sets where a ship will moor: its helm on cell {@code helm}, turned {@code quarterTurns} from its launch heading. */
    public static Result setPose(MinecraftServer server, int shipId, BlockPos helm, int quarterTurns) {
        ShipStore store = ShipStore.get(server);
        ShipRecord ship = store.ship(shipId).filter(r -> r.state() == ShipLifecycle.AFLOAT).orElse(null);
        if (ship == null) {
            return Result.fail("neroships.command.no_ship");
        }
        store.put(ship.withPose(ShipPose.atCellCentre(helm.getX(), helm.getY(), helm.getZ(), quarterTurns)));
        ServerShipBodies.refresh(server);
        return new Result(true, Component.translatable("neroships.command.pose_set", shipId, helm.getX(),
                helm.getY(), helm.getZ(), GridRotation.normalise(quarterTurns)), shipId, Optional.empty());
    }

    // ---- the shared forward run -------------------------------------------------------------------------------

    private static Result runForward(MinecraftServer server, ServerLevel level, ShipStore store, ShipJournal entry,
            StopAt stop) {
        writeDestinations(level, entry);
        entry = entry.advance(JournalMachine.Phase.COPIED);
        store.setJournal(entry);
        ShipStore.saveNow(server);
        if (stop == StopAt.AFTER_COPY) {
            return new Result(true, Component.empty(), entry.ship().id(), Optional.empty());
        }
        removeSources(level, entry);
        entry = entry.advance(JournalMachine.Phase.CLEARED);
        store.setJournal(entry);
        ShipStore.saveNow(server);
        if (stop == StopAt.AFTER_CLEAR) {
            return new Result(true, Component.empty(), entry.ship().id(), Optional.empty());
        }
        return finish(server, level, store, entry, JournalMachine.Recovery.COMPLETE);
    }

    private static void writeDestinations(ServerLevel level, ShipJournal entry) {
        for (ShipJournal.Block b : entry.blocks()) {
            BlockMoves.place(level, ShipBlocks.pos(b.to()), BlockMoves.readState(level, b.toState()),
                    b.blockEntity().orElse(null));
        }
    }

    /** Removes every source, top layer first, containers emptied, leaving a liquid where a block was waterlogged. */
    private static void removeSources(ServerLevel level, ShipJournal entry) {
        List<ShipJournal.Block> order = new ArrayList<>(entry.blocks());
        order.sort((a, b) -> Integer.compare(b.from().y(), a.from().y()));
        for (ShipJournal.Block b : order) {
            BlockMoves.remove(level, ShipBlocks.pos(b.from()), vacated(level, entry.kind(), b));
        }
    }

    private static void restoreSources(ServerLevel level, ShipJournal entry) {
        for (ShipJournal.Block b : entry.blocks()) {
            BlockMoves.place(level, ShipBlocks.pos(b.from()), BlockMoves.readState(level, b.fromState()),
                    b.blockEntity().orElse(null));
        }
    }

    private static void restoreDestinations(ServerLevel level, ShipJournal entry) {
        List<ShipJournal.Block> order = new ArrayList<>(entry.blocks());
        order.sort((a, b) -> Integer.compare(b.to().y(), a.to().y()));
        for (ShipJournal.Block b : order) {
            BlockMoves.remove(level, ShipBlocks.pos(b.to()), BlockMoves.readState(level, b.priorState()));
        }
    }

    /** What a source cell holds once its block has gone: the plot is left as air; the world keeps any water. */
    private static BlockState vacated(ServerLevel level, JournalMachine.Kind kind, ShipJournal.Block b) {
        if (kind == JournalMachine.Kind.MOOR) {
            return Blocks.AIR.defaultBlockState();
        }
        return BlockMoves.readState(level, b.fromState()).getFluidState().createLegacyBlock();
    }

    /**
     * The last check and the end of a transfer that is at its end state ({@code how}): checks every block, sends the
     * held-back neighbour updates, settles the record and the plot ticket, deletes the entry.
     */
    private static Result finish(MinecraftServer server, ServerLevel level, ShipStore store, ShipJournal entry,
            JournalMachine.Recovery how) {
        boolean complete = how == JournalMachine.Recovery.COMPLETE;
        int mismatched = 0;
        Set<BlockPos> changed = new LinkedHashSet<>();
        for (ShipJournal.Block b : entry.blocks()) {
            BlockPos placed = ShipBlocks.pos(complete ? b.to() : b.from());
            BlockState expected = BlockMoves.readState(level, complete ? b.toState() : b.fromState());
            if (level.getBlockState(placed) != expected
                    || b.blockEntity().isPresent() != (level.getBlockEntity(placed) != null)) {
                mismatched++;
            }
            changed.add(placed);
            changed.add(ShipBlocks.pos(complete ? b.from() : b.to()));
        }
        if (mismatched > 0) {
            NeroShipsCommon.LOGGER.warn("[NeroShips] ship {}: {} of {} blocks did not check out after a {}",
                    entry.ship().id(), mismatched, entry.blocks().size(),
                    entry.kind() == JournalMachine.Kind.LAUNCH ? "launch" : "mooring");
        }
        BlockMoves.settle(level, changed);

        ShipRecord ship = entry.ship();
        if (JournalMachine.outcome(entry.kind(), how) == JournalMachine.RecordOutcome.AFLOAT) {
            store.put(ship.withState(ShipLifecycle.AFLOAT));
            PlotChunks.claim(level, ship);
        } else {
            store.remove(ship.id());
            PlotChunks.release(level, ship);
        }
        store.clearJournal();
        ShipStore.saveNow(server);
        ServerShipBodies.refresh(server);

        String key = entry.kind() == JournalMachine.Kind.LAUNCH
                ? (complete ? "neroships.launch.launched" : "neroships.launch.rolled_back")
                : (complete ? "neroships.moor.moored" : "neroships.moor.rolled_back");
        return new Result(true, Component.translatable(key, ship.id(), entry.blocks().size()), ship.id(),
                Optional.empty());
    }

    // ---- recovery ---------------------------------------------------------------------------------------------

    /**
     * Finishes a transfer whose journal entry is still open (found on server start, or left by a test): rolls it back
     * or completes it from the entry's snapshot so exactly one copy of every block remains. Returns what was done, or
     * empty when there was nothing to do (or the entry's dimension is not loaded, in which case it is kept).
     */
    public static Optional<JournalMachine.Recovery> recover(MinecraftServer server) {
        ShipStore store = ShipStore.get(server);
        ShipJournal entry = store.journal().orElse(null);
        if (entry == null) {
            return Optional.empty();
        }
        ServerLevel level = levelOf(server, entry.ship().dimension());
        if (level == null) {
            NeroShipsCommon.LOGGER.warn("[NeroShips] ship {}: unfinished transfer kept, its dimension is not loaded",
                    entry.ship().id());
            return Optional.empty();
        }
        PlotChunks.claim(level, entry.ship());
        for (ShipJournal.Block b : entry.blocks()) {
            level.getChunk(Math.floorDiv(b.from().x(), 16), Math.floorDiv(b.from().z(), 16));
            level.getChunk(Math.floorDiv(b.to().x(), 16), Math.floorDiv(b.to().z(), 16));
        }
        JournalMachine.Recovery how = JournalMachine.recoveryFor(entry.phase());
        if (how == JournalMachine.Recovery.COMPLETE) {
            writeDestinations(level, entry);
            removeSources(level, entry);
        } else {
            restoreDestinations(level, entry);
            restoreSources(level, entry);
        }
        finish(server, level, store, entry, how);
        NeroShipsCommon.LOGGER.info("[NeroShips] ship {}: unfinished {} {}", entry.ship().id(),
                entry.kind() == JournalMachine.Kind.LAUNCH ? "launch" : "mooring",
                how == JournalMachine.Recovery.COMPLETE ? "completed" : "rolled back");
        return Optional.of(how);
    }

    /** Re-asserts the plot tickets of every afloat ship (they are saved with the world; this only repairs a loss). */
    public static void holdAfloatPlots(MinecraftServer server) {
        for (ShipRecord ship : ShipStore.get(server).snapshot()) {
            if (ship.state() == ShipLifecycle.AFLOAT) {
                ServerLevel level = levelOf(server, ship.dimension());
                if (level != null) {
                    PlotChunks.claim(level, ship);
                }
            }
        }
    }

    /** The loaded level for a stored dimension id, or {@code null}. */
    public static ServerLevel levelOf(MinecraftServer server, String dimension) {
        Identifier id = Identifier.tryParse(dimension);
        if (id == null) {
            return null;
        }
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, id);
        return server.getLevel(key);
    }
}
