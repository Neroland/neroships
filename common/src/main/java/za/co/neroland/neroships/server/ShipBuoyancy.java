package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.buoyancy.Handling;
import za.co.neroland.neroships.ship.buoyancy.Heave;
import za.co.neroland.neroships.ship.buoyancy.Hydrostatics;
import za.co.neroland.neroships.ship.buoyancy.MassClass;
import za.co.neroland.neroships.ship.buoyancy.ShipMass;
import za.co.neroland.neroships.ship.buoyancy.Waterline;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.motion.MoveRule;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;
import za.co.neroland.neroships.ship.storage.PlotChunks;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * The server's weight and buoyancy of every afloat ship: its mass (blocks by the {@code neroships:mass/*} tags, plus
 * filled container slots), how deep it floats ({@link Hydrostatics}), how it handles ({@link Handling}), its swell
 * ({@link Heave}) and the hull the move test reads ({@link MoveRule.Hull}). Read from the ship's plot when first
 * needed, and again at most once a second after a block or a container aboard changed (never every tick). The draft
 * shown eases towards the computed one by {@link Hydrostatics#EASE_PER_TICK} a tick. Session memory only, never saved
 * or logged beyond ship ids and counts.
 */
public final class ShipBuoyancy {

    /** Ticks between two recounts of one ship after a change aboard. */
    public static final int RECOUNT_TICKS = 20;

    public static final TagKey<Block> LIGHT = tag("mass/light");
    public static final TagKey<Block> MEDIUM = tag("mass/medium");
    public static final TagKey<Block> HEAVY = tag("mass/heavy");
    public static final TagKey<Block> VERY_HEAVY = tag("mass/very_heavy");

    /** One ship's buoyancy, as last counted. */
    public static final class State {
        MoveRule.Hull hull;
        Hydrostatics.Profile profile;
        ShipMass mass = ShipMass.NONE;
        Hydrostatics.Floating floating;
        double shownDraft = Double.NaN;
        boolean blocksChanged;
        boolean cargoChanged;
        long countedAt;

        public MoveRule.Hull hull() {
            return hull;
        }

        /** Tonnes, with the server's multiplier. */
        public double tonnes() {
            return mass.total(NeroShipsConfig.massMultiplier());
        }

        public double draft() {
            return floating.draft();
        }

        public double shownDraft() {
            return Double.isNaN(shownDraft) ? floating.draft() : shownDraft;
        }

        public boolean overloaded() {
            return floating.overloaded();
        }

        public Handling.Scales scales() {
            return Handling.scales(tonnes(), overloaded());
        }

        public int blocks() {
            return mass.blocks();
        }
    }

    private static final Map<Integer, State> STATES = new HashMap<>();
    private static double bobbingForTests = Double.NaN;

    private ShipBuoyancy() {
    }

    private static TagKey<Block> tag(String path) {
        return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, path));
    }

    /** The mass class of a block state, by tag. */
    public static MassClass classOf(BlockState state) {
        if (state.isAir()) {
            return MassClass.NONE;
        }
        if (state.is(VERY_HEAVY)) {
            return MassClass.VERY_HEAVY;
        }
        if (state.is(HEAVY)) {
            return MassClass.HEAVY;
        }
        if (state.is(MEDIUM)) {
            return MassClass.MEDIUM;
        }
        if (state.is(LIGHT)) {
            return MassClass.LIGHT;
        }
        return MassClass.DEFAULT;
    }

    /** Filled slots of a container block entity (0 for anything else). */
    public static int filledSlots(BlockEntity be) {
        if (!(be instanceof Container container) || container.isEmpty()) {
            return 0;
        }
        int filled = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (!container.getItem(i).isEmpty()) {
                filled++;
            }
        }
        return filled;
    }

    /**
     * Ship {@code ship}'s buoyancy, counted from its plot now if it has not been yet; null while a chunk of its plot is
     * not loaded (after a restart its forced tickets load them over the first ticks).
     */
    public static State of(ServerLevel level, ShipRecord ship) {
        State s = STATES.get(ship.id());
        if (s == null) {
            int[] chunks = PlotChunks.chunksOf(ship);
            if (!PlotChunks.loaded(level, chunks)) {
                return null;
            }
            s = new State();
            count(level, ship, s, true);
            STATES.put(ship.id(), s);
        }
        return s;
    }

    /** Ship {@code shipId}'s buoyancy if it has been counted this session, else null. */
    public static State known(int shipId) {
        return STATES.get(shipId);
    }

    /** Forgets ship {@code shipId} (it moored, or is being moved). */
    public static void forget(int shipId) {
        STATES.remove(shipId);
    }

    /** Forgets every ship (server stopping). */
    static void clear() {
        STATES.clear();
    }

    /** A block in a ship's plot changed (server only; the level mixin's call). */
    public static void blockChanged(Level level, BlockPos pos) {
        if (level.isClientSide()) {
            return;
        }
        ShipBodies.Body body = ShipBodies.plotBodyAt(level, pos.getX(), pos.getY(), pos.getZ(), 0);
        if (body != null) {
            State s = STATES.get(body.shipId());
            if (s != null) {
                s.blocksChanged = true;
            }
        }
    }

    /** A block entity in a ship's plot changed (a container filled or emptied; server only). */
    public static void blockEntityChanged(Level level, BlockPos pos) {
        if (level == null || level.isClientSide()) {
            return;
        }
        ShipBodies.Body body = ShipBodies.plotBodyAt(level, pos.getX(), pos.getY(), pos.getZ(), 0);
        if (body != null) {
            State s = STATES.get(body.shipId());
            if (s != null) {
                s.cargoChanged = true;
            }
        }
    }

    /** One tick: recounts ships changed aboard (at most once a second each) and eases every shown draft. */
    static void tick(MinecraftServer server) {
        long now = server.getTickCount();
        Set<Integer> afloat = new HashSet<>();
        for (ShipRecord ship : ShipStore.get(server).snapshot()) {
            if (ship.state() != ShipLifecycle.AFLOAT) {
                continue;
            }
            ServerLevel level = ShipTransfer.levelOf(server, ship.dimension());
            if (level == null) {
                continue;
            }
            afloat.add(ship.id());
            State s = of(level, ship);
            if (s == null) {
                continue;
            }
            if ((s.blocksChanged || s.cargoChanged) && now - s.countedAt >= RECOUNT_TICKS) {
                count(level, ship, s, s.blocksChanged);
                s.countedAt = now;
            }
            s.shownDraft = Hydrostatics.ease(s.shownDraft, s.floating.draft());
        }
        STATES.keySet().removeIf(id -> !afloat.contains(id));
    }

    /** Counts a ship: its blocks and hull when {@code blocks}, its cargo always. */
    private static void count(ServerLevel level, ShipRecord ship, State s, boolean blocks) {
        Cell o = ship.plotOrigin();
        Cell size = ship.size();
        if (blocks || s.hull == null) {
            List<Cell> cells = new ArrayList<>();
            ShipMass.Builder mass = new ShipMass.Builder();
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int x = 0; x < size.x(); x++) {
                for (int z = 0; z < size.z(); z++) {
                    LevelChunk chunk = level.getChunkSource().getChunkNow((o.x() + x) >> 4, (o.z() + z) >> 4);
                    if (chunk == null) {
                        continue;
                    }
                    for (int y = 0; y < size.y(); y++) {
                        BlockState state = chunk.getBlockState(p.set(o.x() + x, o.y() + y, o.z() + z));
                        if (!state.isAir()) {
                            cells.add(new Cell(x, y, z));
                            mass.add(classOf(state));
                        }
                    }
                }
            }
            s.hull = MoveRule.Hull.of(cells);
            s.profile = Hydrostatics.Profile.of(cells);
            s.mass = mass.build(0);
        }
        s.mass = s.mass.withCargo(ShipMass.cargoOf(filledSlotsIn(level, o, size)));
        s.floating = Hydrostatics.solve(s.profile, s.tonnes());
        s.blocksChanged = false;
        s.cargoChanged = false;
    }

    private static int filledSlotsIn(ServerLevel level, Cell o, Cell size) {
        int filled = 0;
        for (int cx = o.x() >> 4; cx <= (o.x() + size.x() - 1) >> 4; cx++) {
            for (int cz = o.z() >> 4; cz <= (o.z() + size.z() - 1) >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (Map.Entry<BlockPos, BlockEntity> e : chunk.getBlockEntities().entrySet()) {
                    BlockPos p = e.getKey();
                    if (p.getX() >= o.x() && p.getX() < o.x() + size.x() && p.getY() >= o.y()
                            && p.getY() < o.y() + size.y() && p.getZ() >= o.z() && p.getZ() < o.z() + size.z()) {
                        filled += filledSlots(e.getValue());
                    }
                }
            }
        }
        return filled;
    }

    /**
     * The pivot height at which ship {@code ship} floats at rest with its waterline at its shown draft, or
     * {@link Double#NaN} when its waterline is not known.
     */
    public static double restY(ShipRecord ship, State s) {
        if (Double.isNaN(ship.waterline())) {
            return Double.NaN;
        }
        return ship.waterline() - s.shownDraft() + ship.pivot().y();
    }

    /** The bob's strength in use: the server setting {@code shipBobbing}, unless a test has set its own. */
    public static double bobbing() {
        return Double.isNaN(bobbingForTests) ? NeroShipsConfig.shipBobbing() : bobbingForTests;
    }

    /** Test hook: the bob's strength from now on (0 holds every deck still); {@link Double#NaN} for the setting. */
    public static void setBobbingForTests(double bobbing) {
        bobbingForTests = bobbing;
    }

    /** The vertical bob of ship {@code ship} at game time {@code gameTime} (0 when it is not afloat). */
    public static double heave(ShipRecord ship, long gameTime) {
        if (ship.state() != ShipLifecycle.AFLOAT) {
            return 0;
        }
        State s = STATES.get(ship.id());
        if (s == null) {
            return 0;
        }
        return Heave.swell(ship.id(), s.tonnes()).offset(gameTime, bobbing());
    }

    /** {@code pose} raised by ship {@code ship}'s bob at {@code gameTime}: where its deck is drawn and stood on. */
    public static ShipPose presented(ShipRecord ship, ShipPose pose, long gameTime) {
        double h = heave(ship, gameTime);
        return h == 0 ? pose : new ShipPose(pose.x(), pose.y() + h, pose.z(), pose.yaw());
    }

    // ---- the waterline ----------------------------------------------------------------------------------------

    /** At most this many columns are read to find a waterline. */
    private static final int MAX_SAMPLES = 64;

    /** The water's surface around a hull standing in the world ({@code cells} in world cells), or NaN. */
    public static double waterlineAround(ServerLevel level, List<Cell> cells) {
        int keel = Integer.MAX_VALUE;
        Set<Cell> hull = new HashSet<>(cells);
        for (Cell c : cells) {
            keel = Math.min(keel, c.y());
        }
        List<Integer> xz = new ArrayList<>();
        int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (Cell c : cells) {
            if (c.y() != keel) {
                continue;
            }
            for (int[] d : sides) {
                Cell n = c.offset(d[0], 0, d[1]);
                if (!hull.contains(n)) {
                    xz.add(n.x());
                    xz.add(n.z());
                }
            }
        }
        return Waterline.find(sample(xz), keel, probe(level));
    }

    /** The water's surface under a ship afloat at its pose, or NaN (a ship launched before its waterline was kept). */
    public static double waterlineUnder(ServerLevel level, ShipRecord ship, State s) {
        ShipTransform t = new ShipTransform(ship.pose(), ship.pivot());
        int[] keel = s.hull.keel();
        List<Integer> xz = new ArrayList<>();
        for (int i = 0; i + 1 < keel.length; i += 2) {
            Point3 w = t.toWorld(new Point3(keel[i] + 0.5, s.hull.bottomY(), keel[i + 1] + 0.5));
            xz.add((int) Math.floor(w.x()));
            xz.add((int) Math.floor(w.z()));
        }
        Point3 bottom = t.toWorld(new Point3(0, s.hull.bottomY(), 0));
        return Waterline.find(sample(xz), (int) Math.floor(bottom.y()), probe(level));
    }

    private static int[] sample(List<Integer> xz) {
        int pairs = xz.size() / 2;
        int step = Math.max(1, (pairs + MAX_SAMPLES - 1) / MAX_SAMPLES);
        List<Integer> picked = new ArrayList<>();
        for (int i = 0; i < pairs; i += step) {
            picked.add(xz.get(2 * i));
            picked.add(xz.get(2 * i + 1));
        }
        int[] out = new int[picked.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = picked.get(i);
        }
        return out;
    }

    private static Waterline.Probe probe(ServerLevel level) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        return (x, y, z) -> {
            LevelChunk chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            if (chunk == null || level.isOutsideBuildHeight(y)) {
                return Double.NaN;
            }
            p.set(x, y, z);
            FluidState fluid = chunk.getFluidState(p);
            if (fluid.isEmpty() || !fluid.is(FluidTags.WATER)) {
                return Double.NaN;
            }
            return y + fluid.getHeight(level, p);
        };
    }
}
