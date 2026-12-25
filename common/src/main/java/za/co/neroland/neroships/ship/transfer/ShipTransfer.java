package za.co.neroland.neroships.ship.transfer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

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
import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.BlockEntity;

import za.co.neroland.nerolandcore.protection.ClaimChecks;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.block.ShipHelmBlock;
import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.server.ServerShipBodies;
import za.co.neroland.neroships.server.HammockSleep;
import za.co.neroland.neroships.server.ShipBuoyancy;
import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.ShipBlocks;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.crew.ShipCrew;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.hull.HullOptions;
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
 * <p>Order for both directions: snapshot every block, open the journal entry ({@code PREPARED}) and save it, empty the
 * source containers (their contents are in the snapshot), write every destination ({@code COPIED}, saved), remove
 * every source top-down ({@code CLEARED}, saved), check every destination, send the held-back neighbour updates once,
 * settle the record and the plot's chunk tickets, delete the entry. Recovery finishes an entry from its snapshot alone
 * (see {@link JournalMachine}).
 *
 * <p>A large ship is moved in slices of {@code transferBlocksPerTick} blocks a tick ({@link TransferSlices}); the
 * first slice runs at once, so a ship within one slice launches or moors in the same call. While a transfer is open the
 * ship is {@code LAUNCHING} or {@code MOORING}, and no player may use, break or place at any block it moves
 * ({@link #locked}). A launch whose plot needs more than {@value PlotChunks#LOAD_NOW_CHUNKS} chunks first waits, up to
 * {@value #LOAD_TIMEOUT} ticks, for their forced tickets to load them, so a launch never generates many chunks in one
 * tick. Logs carry ship ids and counts only, never a position.
 */
public final class ShipTransfer {

    /** Ticks a launch waits for its plot chunks to load before it gives up. */
    public static final int LOAD_TIMEOUT = 600;

    /** Test hook: stop a transfer at a point, leaving its journal entry open as a crash would. */
    public enum StopAt {
        NONE,
        AFTER_PREPARE,
        /** After the first slice of destinations is written (the entry still says {@code PREPARED}). */
        MID_COPY,
        AFTER_COPY,
        /** After the first slice of sources is removed (the entry still says {@code COPIED}). */
        MID_CLEAR,
        AFTER_CLEAR
    }

    /**
     * A transfer's outcome. {@code message} is for the player or operator who asked (never logged); {@code where} is
     * the refused cell when a mooring is blocked. {@code pending} means it has started and goes on over the next ticks;
     * its final outcome goes to the {@code onDone} callback the call was given.
     */
    public record Result(boolean ok, Component message, int shipId, Optional<BlockPos> where, boolean pending) {

        public Result(boolean ok, Component message, int shipId, Optional<BlockPos> where) {
            this(ok, message, shipId, where, false);
        }

        public static Result fail(String key, Object... args) {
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

        static Result started(String key, int shipId) {
            return new Result(true, Component.translatable(key, shipId), shipId, Optional.empty(), true);
        }

        static Result stopped(int shipId) {
            return new Result(true, Component.empty(), shipId, Optional.empty());
        }
    }

    /** The open transfer, or a launch waiting for its plot to load. */
    private static final class Job {
        final MinecraftServer server;
        final ServerLevel level;
        final StopAt stop;
        final Consumer<Result> onDone;
        // Waiting for the plot (entry == null).
        final BlockPos helmPos;
        final ServerPlayer launcher;
        HullOptions options = HullOptions.NONE;
        int waited;
        int[] chunks;
        // Running.
        ShipJournal entry;
        List<ShipJournal.Block> removal;
        final LongOpenHashSet locked = new LongOpenHashSet();
        int cursor;

        Job(MinecraftServer server, ServerLevel level, StopAt stop, Consumer<Result> onDone, BlockPos helmPos,
                ServerPlayer launcher) {
            this.server = server;
            this.level = level;
            this.stop = stop;
            this.onDone = onDone;
            this.helmPos = helmPos;
            this.launcher = launcher;
        }
    }

    private static Job job;
    private static int budgetForTests;

    private ShipTransfer() {
    }

    /** Whether a transfer is open (or a launch is waiting for its plot), so no other may start. */
    public static boolean busy(MinecraftServer server) {
        return job != null || ShipStore.get(server).journal().isPresent();
    }

    /** Test hook: blocks per tick for transfers started from now on (0 for the server setting). */
    public static void setBudgetForTests(int blocks) {
        budgetForTests = Math.max(0, blocks);
    }

    private static int budget() {
        return budgetForTests > 0 ? budgetForTests : NeroShipsConfig.transferBlocksPerTick();
    }

    /** Whether block {@code pos} of {@code level} is moved by the open transfer (no player may touch it meanwhile). */
    public static boolean locked(Level level, BlockPos pos) {
        Job j = job;
        return j != null && j.entry != null && j.level == level && j.locked.contains(pos.asLong());
    }

    /**
     * Whether a ship's plot is the ship's whole copy to draw and collide with: afloat, mooring (until the transfer
     * ends), or launching once every block has been written to the plot.
     */
    public static boolean present(ShipStore store, ShipRecord ship) {
        return switch (ship.state()) {
            case AFLOAT, MOORING -> true;
            case LAUNCHING -> store.journal().filter(e -> e.ship().id() == ship.id()
                    && e.phase() != JournalMachine.Phase.PREPARED).isPresent();
        };
    }

    /** Drops the session's transfer state (server stopping). An open journal entry is recovered on the next start. */
    public static void clearSession() {
        Job j = job;
        job = null;
        if (j != null && j.entry == null) {
            // A launch still waiting for its plot: nothing was written, so its tickets go.
            try {
                PlotChunks.unforce(j.level, j.chunks);
            } catch (RuntimeException e) {
                NeroShipsCommon.LOGGER.debug("[NeroShips] plot tickets of a waiting launch not dropped", e);
            }
        }
    }

    // ---- launch -----------------------------------------------------------------------------------------------

    public static Result launch(ServerLevel level, BlockPos helmPos) {
        return launch(level, helmPos, StopAt.NONE);
    }

    public static Result launch(ServerLevel level, BlockPos helmPos, StopAt stop) {
        return launch(level, helmPos, stop, null);
    }

    public static Result launch(ServerLevel level, BlockPos helmPos, StopAt stop, ServerPlayer launcher) {
        return launch(level, helmPos, stop, launcher, null);
    }

    /**
     * Launches the hull around {@code helmPos}. With a {@code launcher}, every hull block must be one Core's claim
     * protection lets them interact with, and the ship is theirs; without one (the gallery, tests) it is unowned. A new
     * ship lies at anchor. {@code onDone}, when given, is told the final outcome once, whenever it comes.
     */
    public static Result launch(ServerLevel level, BlockPos helmPos, StopAt stop, ServerPlayer launcher,
            Consumer<Result> onDone) {
        return launch(level, helmPos, HullOptions.NONE, stop, launcher, onDone);
    }

    /** {@link #launch(ServerLevel, BlockPos, StopAt, ServerPlayer, Consumer)} with what the launch preview left out. */
    public static Result launch(ServerLevel level, BlockPos helmPos, HullOptions options, StopAt stop,
            ServerPlayer launcher, Consumer<Result> onDone) {
        MinecraftServer server = level.getServer();
        if (busy(server)) {
            return done(onDone, Result.fail("neroships.transfer.busy"));
        }
        Plan plan = plan(level, helmPos, options, launcher);
        if (plan.refused != null) {
            return done(onDone, plan.refused);
        }
        boolean now = plan.chunks.length / 2 <= PlotChunks.LOAD_NOW_CHUNKS;
        PlotChunks.force(level, plan.chunks, now);
        if (PlotChunks.loaded(level, plan.chunks)) {
            return prepareLaunch(server, level, plan, stop, launcher, onDone);
        }
        Job waiting = new Job(server, level, stop, onDone, helmPos.immutable(), launcher);
        waiting.chunks = plan.chunks;
        waiting.options = options;
        job = waiting;
        return Result.started("neroships.launch.loading", 0);
    }

    /** What a launch needs to know before it starts: the hull, its plot, or why it is refused. */
    private static final class Plan {
        Result refused;
        HullOptions options = HullOptions.NONE;
        HullScanner.Result scan;
        BlockState helm;
        String dimension;
        PlotLayout layout;
        int plotIndex;
        Cell origin;
        int[] chunks;
    }

    private static Plan plan(ServerLevel level, BlockPos helmPos, HullOptions options, ServerPlayer launcher) {
        Plan plan = new Plan();
        plan.options = options;
        ShipStore store = ShipStore.get(level.getServer());
        plan.helm = level.getBlockState(helmPos);
        if (!ShipHelmBlock.isHelm(plan.helm)) {
            plan.refused = Result.fail("neroships.launch.no_helm");
            return plan;
        }
        plan.dimension = level.dimension().identifier().toString();
        for (ShipRecord afloat : store.snapshot()) {
            // A helm in a ship's own plot is that ship's helm, used aboard: the ship is already launched.
            if (afloat.dimension().equals(plan.dimension) && PlotSpace.inHull(afloat.plotOrigin(), afloat.size(),
                    helmPos.getX(), helmPos.getY(), helmPos.getZ())) {
                plan.refused = Result.fail("neroships.launch.afloat", afloat.id());
                return plan;
            }
        }
        HullScanner.Limits limits = limits();
        HullScanner.Result scan = HullScanner.scan(ShipBlocks.cell(helmPos), options.over(new LevelHullProbe(level)),
                limits);
        switch (scan.status()) {
            case TOO_MANY_BLOCKS:
                plan.refused = Result.fail("neroships.launch.too_many", limits.maxBlocks());
                return plan;
            case TOO_LARGE:
                plan.refused = Result.fail("neroships.launch.too_large", limits.maxSpan());
                return plan;
            case TOO_TALL:
                plan.refused = Result.fail("neroships.launch.too_tall", limits.maxHeight());
                return plan;
            case UNLOADED:
                plan.refused = Result.fail("neroships.launch.unloaded");
                return plan;
            case NOT_HULL:
                plan.refused = Result.fail("neroships.launch.no_helm");
                return plan;
            default:
                break;
        }
        if (!options.whole() && !HullPairs.split(level, scan.cells()).isEmpty()) {
            plan.refused = Result.fail("neroships.launch.split");
            return plan;
        }
        if (launcher != null && ClaimChecks.active()) {
            for (Cell c : scan.cells()) {
                if (!ClaimChecks.mayInteract(launcher, level, ShipBlocks.pos(c))) {
                    plan.refused = Result.fail("neroships.launch.protected");
                    return plan;
                }
            }
        }
        plan.scan = scan;
        plan.layout = PlotLayout.fromBlocks(PlotLayout.CURRENT, NeroShipsConfig.plotOriginX(),
                NeroShipsConfig.plotOriginZ(), NeroShipsConfig.plotBaseY());
        if (!plan.layout.fitsHeight(level.getMinY(), level.getMaxY(), scan.size().y())) {
            plan.refused = Result.fail("neroships.launch.no_plot");
            return plan;
        }
        plan.plotIndex = store.freePlotIndex(plan.dimension, plan.layout.version());
        plan.origin = plan.layout.origin(plan.plotIndex);
        plan.chunks = PlotLayout.hullChunks(plan.origin, scan.size());
        return plan;
    }

    /** The hull limits of this server: its settings, within the plot layout's hard caps. */
    public static HullScanner.Limits limits() {
        int span = Math.min(PlotLayout.V2_PLOT_WIDTH, NeroShipsConfig.maxShipSpan());
        int height = Math.min(PlotLayout.V2_PLOT_HEIGHT, NeroShipsConfig.maxShipHeight());
        return new HullScanner.Limits(span, height, NeroShipsConfig.maxShipBlocks());
    }

    private static Result prepareLaunch(MinecraftServer server, ServerLevel level, Plan plan, StopAt stop,
            ServerPlayer launcher, Consumer<Result> onDone) {
        ShipStore store = ShipStore.get(server);
        PlotChunks.clear(level, plan.origin, plan.scan.size());
        HullScanner.Result scan = plan.scan;
        // Before the blocks are read: a sleeper gets up beside the bed on land, and no bed is launched as occupied.
        if (level.players().stream().anyMatch(ServerPlayer::isSleeping)) {
            Set<BlockPos> hull = new HashSet<>();
            scan.cells().forEach(c -> hull.add(ShipBlocks.pos(c)));
            HammockSleep.wakeIn(level, hull);
        }
        Cell min = scan.min();
        Cell origin = plan.origin;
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
        BlockPos helmPos = ShipBlocks.pos(scan.cells().get(0));
        Heading bow = plan.helm.hasProperty(HorizontalDirectionalBlock.FACING)
                ? ShipBlocks.heading(plan.helm.getValue(HorizontalDirectionalBlock.FACING))
                : Heading.NORTH;
        bow = bow.rotate(plan.options.bowTurns());
        double waterline = ShipBuoyancy.waterlineAround(level, scan.cells());
        ShipRecord ship = new ShipRecord(store.claimId(), plan.dimension, plan.plotIndex, origin, scan.size(),
                ShipBlocks.cell(helmPos).minus(min),
                ShipPose.atCellCentre(helmPos.getX(), helmPos.getY(), helmPos.getZ(), 0), bow,
                ShipLifecycle.LAUNCHING, launcher == null ? ShipCrew.NONE : ShipCrew.ownedBy(launcher.getUUID()), "",
                true, plan.layout.version(), waterline);
        ShipJournal entry = new ShipJournal(JournalMachine.Kind.LAUNCH, JournalMachine.Phase.PREPARED, ship, blocks);
        store.put(ship);
        store.setJournal(entry);
        ShipStore.saveNow(server);
        if (stop == StopAt.AFTER_PREPARE) {
            return done(onDone, Result.stopped(ship.id()));
        }
        return start(server, level, entry, stop, onDone);
    }

    // ---- mooring ----------------------------------------------------------------------------------------------

    /** Moors a ship at its current pose, snapped to the block grid and the nearest cardinal heading. */
    public static Result moor(MinecraftServer server, int shipId) {
        return moor(server, shipId, StopAt.NONE);
    }

    public static Result moor(MinecraftServer server, int shipId, StopAt stop) {
        return moor(server, shipId, stop, null);
    }

    /** {@link #moor(MinecraftServer, int)}, telling {@code onDone} the final outcome once, whenever it comes. */
    public static Result moor(MinecraftServer server, int shipId, StopAt stop, Consumer<Result> onDone) {
        ShipStore store = ShipStore.get(server);
        if (busy(server)) {
            return done(onDone, Result.fail("neroships.transfer.busy"));
        }
        ShipRecord ship = store.ship(shipId).filter(r -> r.state() == ShipLifecycle.AFLOAT).orElse(null);
        if (ship == null) {
            return done(onDone, Result.fail("neroships.command.no_ship"));
        }
        ServerLevel level = levelOf(server, ship.dimension());
        if (level == null) {
            return done(onDone, Result.fail("neroships.moor.no_dimension"));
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
                        return done(onDone, refused);
                    }
                    BlockState prior = level.getBlockState(dest);
                    blocks.add(new ShipJournal.Block(from, to, NbtUtils.writeBlockState(state),
                            NbtUtils.writeBlockState(state.rotate(rotation)), NbtUtils.writeBlockState(prior),
                            Optional.ofNullable(BlockMoves.saveBlockEntity(level, cursor.immutable()))));
                }
            }
        }
        if (blocks.isEmpty()) {
            return done(onDone, Result.fail("neroships.command.no_ship"));
        }
        ShipRecord mooring = ship.withState(ShipLifecycle.MOORING);
        ShipJournal entry = new ShipJournal(JournalMachine.Kind.MOOR, JournalMachine.Phase.PREPARED, mooring, blocks);
        store.put(mooring);
        store.setJournal(entry);
        ShipStore.saveNow(server);
        if (stop == StopAt.AFTER_PREPARE) {
            return done(onDone, Result.stopped(ship.id()));
        }
        return start(server, level, entry, stop, onDone);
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
        int width = PlotLayout.width(ship.layout());
        int height = PlotLayout.height(ship.layout());
        if (dest.getX() >= o.x() - 1 && dest.getX() <= o.x() + width
                && dest.getY() >= o.y() - 1 && dest.getY() <= o.y() + height
                && dest.getZ() >= o.z() - 1 && dest.getZ() <= o.z() + width) {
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

    // ---- the shared sliced run --------------------------------------------------------------------------------

    /** Seals the sources, opens the job and runs its first slice now. */
    private static Result start(MinecraftServer server, ServerLevel level, ShipJournal entry, StopAt stop,
            Consumer<Result> onDone) {
        Job j = new Job(server, level, stop, onDone, null, null);
        j.entry = entry;
        j.removal = new ArrayList<>(entry.blocks());
        j.removal.sort((a, b) -> Integer.compare(b.from().y(), a.from().y()));
        for (ShipJournal.Block b : entry.blocks()) {
            j.locked.add(ShipBlocks.pos(b.from()).asLong());
            j.locked.add(ShipBlocks.pos(b.to()).asLong());
            if (b.blockEntity().isPresent()) {
                // The contents are in the snapshot: an open source container could otherwise be emptied (or
                // filled by a hopper) between the copy and its removal.
                BlockEntity be = level.getBlockEntity(ShipBlocks.pos(b.from()));
                if (be instanceof Container container) {
                    container.clearContent();
                }
            }
        }
        job = j;
        Result result = run(j, budget());
        if (result != null) {
            return result;
        }
        String key = entry.kind() == JournalMachine.Kind.LAUNCH ? "neroships.launch.started"
                : "neroships.moor.started";
        return Result.started(key, entry.ship().id());
    }

    /**
     * One tick of the open transfer: a launch waiting for its plot checks its chunks; a running one does its next
     * slices. Called from the server tick.
     */
    public static void tick(MinecraftServer server) {
        Job j = job;
        if (j == null) {
            return;
        }
        if (j.server != server) {
            job = null;
            return;
        }
        if (j.entry == null) {
            if (PlotChunks.loaded(j.level, j.chunks)) {
                job = null;
                if (ShipStore.get(server).journal().isPresent()) {
                    PlotChunks.unforce(j.level, j.chunks);
                    done(j.onDone, Result.fail("neroships.transfer.busy"));
                    return;
                }
                Plan plan = plan(j.level, j.helmPos, j.options, j.launcher);
                if (plan.refused != null) {
                    PlotChunks.unforce(j.level, j.chunks);
                    done(j.onDone, plan.refused);
                    return;
                }
                if (!Arrays.equals(plan.chunks, j.chunks)) {
                    // The hull changed while its plot loaded: wait for the new chunks.
                    PlotChunks.unforce(j.level, j.chunks);
                    PlotChunks.force(j.level, plan.chunks, false);
                    j.chunks = plan.chunks;
                    job = j;
                    return;
                }
                prepareLaunch(server, j.level, plan, j.stop, j.launcher, j.onDone);
            } else if (++j.waited > LOAD_TIMEOUT) {
                job = null;
                PlotChunks.unforce(j.level, j.chunks);
                done(j.onDone, Result.fail("neroships.launch.unloaded"));
            }
            return;
        }
        run(j, budget());
    }

    /** Runs the job for up to {@code budget} block operations; returns its outcome when it ended, else null. */
    private static Result run(Job j, int budget) {
        int left = budget;
        int total = j.entry.blocks().size();
        while (true) {
            TransferSlices.Step step = TransferSlices.next(j.entry.phase(), j.cursor, total, left);
            switch (step.action()) {
                case WRITE -> {
                    for (int i = step.from(); i < step.to(); i++) {
                        ShipJournal.Block b = j.entry.blocks().get(i);
                        BlockMoves.place(j.level, ShipBlocks.pos(b.to()), BlockMoves.readState(j.level, b.toState()),
                                b.blockEntity().orElse(null));
                    }
                    j.cursor = step.to();
                    left -= step.cost();
                    if (j.stop == StopAt.MID_COPY) {
                        return stopHere(j);
                    }
                }
                case COPIED -> {
                    advance(j, JournalMachine.Phase.COPIED);
                    if (j.stop == StopAt.AFTER_COPY) {
                        return stopHere(j);
                    }
                }
                case REMOVE -> {
                    for (int i = step.from(); i < step.to(); i++) {
                        ShipJournal.Block b = j.removal.get(i);
                        BlockMoves.remove(j.level, ShipBlocks.pos(b.from()), vacated(j.level, j.entry.kind(), b));
                    }
                    j.cursor = step.to();
                    left -= step.cost();
                    if (j.stop == StopAt.MID_CLEAR) {
                        return stopHere(j);
                    }
                }
                case CLEARED -> {
                    advance(j, JournalMachine.Phase.CLEARED);
                    if (j.stop == StopAt.AFTER_CLEAR) {
                        return stopHere(j);
                    }
                }
                case FINISH -> {
                    job = null;
                    Result result = finish(j.server, j.level, ShipStore.get(j.server), j.entry,
                            JournalMachine.Recovery.COMPLETE);
                    NeroShipsCommon.LOGGER.info("[NeroShips] ship {} {} ({} blocks)", j.entry.ship().id(),
                            j.entry.kind() == JournalMachine.Kind.LAUNCH ? "launched" : "moored", total);
                    return done(j.onDone, result);
                }
            }
            if (left <= 0) {
                return null;
            }
        }
    }

    private static void advance(Job j, JournalMachine.Phase next) {
        j.entry = j.entry.advance(next);
        j.cursor = 0;
        ShipStore store = ShipStore.get(j.server);
        store.setJournal(j.entry);
        ShipStore.saveNow(j.server);
        if (next == JournalMachine.Phase.COPIED) {
            // A launching ship is drawn and stood on from its plot from now on.
            ServerShipBodies.refresh(j.server);
        }
    }

    private static Result stopHere(Job j) {
        job = null;
        return done(j.onDone, Result.stopped(j.entry.ship().id()));
    }

    private static Result done(Consumer<Result> onDone, Result result) {
        if (onDone != null) {
            onDone.accept(result);
        }
        return result;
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
        ShipBuoyancy.forget(entry.ship().id());
        if (mismatched > 0) {
            NeroShipsCommon.LOGGER.warn("[NeroShips] ship {}: {} of {} blocks did not check out after a {}",
                    entry.ship().id(), mismatched, entry.blocks().size(),
                    entry.kind() == JournalMachine.Kind.LAUNCH ? "launch" : "mooring");
        }
        BlockMoves.settle(level, changed);

        ShipRecord ship = entry.ship();
        if (JournalMachine.outcome(entry.kind(), how) == JournalMachine.RecordOutcome.AFLOAT) {
            store.put(ship.withState(ShipLifecycle.AFLOAT));
            PlotChunks.hold(level, ship);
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
                    PlotChunks.hold(level, ship);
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
