package za.co.neroland.neroships.client;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import za.co.neroland.neroships.block.PropellerBlock;
import za.co.neroland.neroships.deck.DeckCarry;
import za.co.neroland.neroships.deck.HullWater;
import za.co.neroland.neroships.deck.LevelDeckShapes;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.deck.SleepAboard;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.platform.Services;
import za.co.neroland.neroships.ship.buoyancy.Flooding;
import za.co.neroland.neroships.ship.buoyancy.Heave;
import za.co.neroland.neroships.ship.fitting.PropellerSpin;
import za.co.neroland.neroships.ship.damage.HullDamage;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Box3;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.deck.DeckGeometry;
import za.co.neroland.neroships.ship.deck.DeckRule;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;
import za.co.neroland.neroships.ship.storage.PlotLayout;

/**
 * The ships this client tracks, as the server sent them: plot, size, helm, weight and the last two poses (for
 * interpolation). Each client tick it steps the poses, adds each ship's bob (computed here from the ship id, its weight
 * and the level's game time, exactly as the server does), carries this client's player with the ship it rides, hands
 * the ships to {@link ShipBodies} so the player collides with them, and leaves a small wake behind a ship under way. Memory only, main thread only; emptied when the client's level
 * changes or it disconnects.
 */
public final class ClientShips {

    /** One tracked ship. */
    public static final class Ship {
        final int id;
        final Cell plotOrigin;
        final Cell size;
        final Point3 pivot;
        final long[] chunks;
        ShipPose previous;
        ShipPose current;
        ShipPose latest;
        /** Where the ship stood for collision (pose plus bob) after the last client tick and the one before it. */
        ShipPose shown;
        ShipPose shownBefore;
        /** The ship's drawable blocks (plot positions and states), rebuilt only when something aboard changed. */
        List<BlockPos> blockPositions = List.of();
        List<BlockState> blockStates = List.of();
        /**
         * The ship's spinning blocks (propellers), kept apart from the drawable blocks so a cached mesh never holds
         * them: they are drawn every frame with {@link #spinFrame}.
         */
        List<BlockPos> spinPositions = List.of();
        List<BlockState> spinStates = List.of();
        /** The frame the propellers are drawn with this tick ({@link PropellerSpin}); 0 at rest. */
        int spinFrame;
        /** Ticks the ship still counts as under way after it last moved (moves can arrive a tick or two apart). */
        int underWayTicks;
        /** The ship's name as the server sent it (for its plaques), empty for none. */
        String name = "";
        /** Bumped whenever the drawable blocks are rebuilt, so the cached mesh of them is too. */
        int blocksVersion;
        /** {@code ShipMeshCache}'s recorded mesh of the drawable blocks, or null. */
        Object mesh;
        /**
         * Ticks since this player was found standing in the ship as it began to be tracked (a hull launched under them,
         * a ship they logged in or respawned on), or -1 when not boarding. See {@link #board}.
         */
        int boardTicks = -1;
        /** Ticks the boarding player has been settled onto the deck since the ship's blocks arrived. */
        int boardSettled;
        /** The height the boarding player is held at until the ship's blocks arrive. */
        double boardY;
        /** Whether this player slept aboard at the end of the last tick, so waking can settle them onto the deck. */
        boolean slept;
        /** The ship's weight as the server last sent it, or null before the first. */
        ShipPayloads.ShipBuoy buoy;
        Heave.Swell swell;
        /** Whether the drawable blocks must be rebuilt (a chunk arrived, a block aboard changed). */
        boolean dirty = true;
        int loadedChunks = -1;
        /** The ship's cells for water (null until every plot chunk is here), and what follows from them. */
        /** Cracked and holed blocks, and the model part drawn for them (see {@code ShipDamage}). */
        HullDamage damage = HullDamage.NONE;
        int tied;
        Object damagePart;
        Flooding.Grid waterGrid;
        Flooding.Breach breach;
        int breachLayers = -1;
        byte[] waterClasses;
        int classesKey = Integer.MIN_VALUE;
        double floodLevel;
        /** Bumped whenever the water grid changes, so drawn water is rebuilt. */
        int waterVersion;
        /** {@code ShipRenderer}'s water mask and flood surface for this ship, and the keys they were built for. */
        Object maskPart;
        long maskKey = Long.MIN_VALUE;
        Object floodPart;
        long floodKey = Long.MIN_VALUE;

        Ship(ShipPayloads.ShipTrack p) {
            this.id = p.shipId();
            this.plotOrigin = p.plotOrigin();
            this.size = p.size();
            this.pivot = new Point3(p.helm().x() + 0.5, p.helm().y() + 0.5, p.helm().z() + 0.5);
            int[] xz = PlotLayout.hullChunks(plotOrigin, size);
            this.chunks = new long[xz.length / 2];
            for (int i = 0; i < chunks.length; i++) {
                chunks[i] = ChunkPos.pack(xz[2 * i], xz[2 * i + 1]);
            }
            this.previous = p.pose();
            this.current = p.pose();
            this.latest = p.pose();
            this.shown = p.pose();
            this.shownBefore = p.pose();
        }

        public int id() {
            return id;
        }

        /** The ship's name, empty for none. */
        public String name() {
            return name;
        }

        /** Whether the ship is under way (moved within the last few ticks). */
        public boolean underWay() {
            return underWayTicks > 0;
        }

        public Cell plotOrigin() {
            return plotOrigin;
        }

        public Cell size() {
            return size;
        }

        /** The pivot in ship space (the helm cell's centre). */
        public Point3 pivot() {
            return pivot;
        }

        /** The ship's weight as last sent, or null. */
        public ShipPayloads.ShipBuoy buoy() {
            return buoy;
        }

        /**
         * The pose between the last two client ticks, {@code partialTick} of the way: where the ship is drawn and
         * picked. It runs between the two poses the ship last stood at for collision, bob included, so the deck that is
         * drawn is the deck the player stands on.
         */
        public ShipPose pose(float partialTick) {
            double t = Math.min(1.0, Math.max(0.0, partialTick));
            double yaw = shownBefore.yaw() + Mth.wrapDegrees(shown.yaw() - shownBefore.yaw()) * t;
            return new ShipPose(Mth.lerp(t, shownBefore.x(), shown.x()), Mth.lerp(t, shownBefore.y(), shown.y()),
                    Mth.lerp(t, shownBefore.z(), shown.z()), yaw);
        }

        /**
         * The bob at game time {@code time}: the same function of ship id, weight and game time the server uses, so
         * the deck the client draws and stands on is where the server collides it, with no packet per tick.
         */
        double heave(double time) {
            ShipPayloads.ShipBuoy b = buoy;
            return b == null || swell == null ? 0 : swell.offset(time, b.bobbing());
        }

        /** {@code pose} raised by the bob at whole game tick {@code time}. */
        ShipPose heaved(ShipPose pose, long time) {
            double h = heave(time);
            return h == 0 ? pose : new ShipPose(pose.x(), pose.y() + h, pose.z(), pose.yaw());
        }
    }

    /** At most this many ticks a boarding player is held at their height while the ship's blocks are on their way. */
    static final int BOARD_HOLD_TICKS = 100;
    /** For this many ticks after the ship's blocks arrive, a boarding player whose feet sank into the deck is lifted. */
    static final int BOARD_SETTLE_TICKS = 10;

    /** Ticks a ship counts as under way after its last move. */
    static final int UNDER_WAY_HOLD = 10;

    /** Above this speed (blocks per tick) a ship leaves a wake. */
    static final double WAKE_SPEED = 0.08;
    /** At most this many wake particles per ship per tick (fewer with reduced particles, none with minimal). */
    static final int WAKE_PER_TICK = 2;
    /** At most this many ships leave a wake in one tick (the nearest are not chosen: any, cheaply). */
    static final int WAKE_SHIPS = 8;
    /** A ship's drawable blocks are checked again this often even when nothing reported a change. */
    static final int RESCAN_TICKS = 100;

    private static final Map<Integer, Ship> SHIPS = new HashMap<>();
    private static final LongSet EXPECTED = new LongOpenHashSet();
    private static ClientLevel seenLevel;
    private static int pilotShip;

    private ClientShips() {
    }

    /** Whether a tracked ship's plot chunk is {@code (chunkX, chunkZ)} (the chunk-cache mixin keeps it then). */
    public static boolean expectsChunk(int chunkX, int chunkZ) {
        return !EXPECTED.isEmpty() && EXPECTED.contains(ChunkPos.pack(chunkX, chunkZ));
    }

    /** The tracked ships. */
    public static Collection<Ship> ships() {
        return Collections.unmodifiableCollection(SHIPS.values());
    }

    /** The ship this player pilots, or 0. */
    public static int pilotShip() {
        return pilotShip;
    }

    static void track(ShipPayloads.ShipTrack p) {
        checkLevel();
        Ship ship = new Ship(p);
        SHIPS.put(ship.id, ship);
        for (long key : ship.chunks) {
            EXPECTED.add(key);
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (boardable(player) && player.level() == seenLevel && bounds(ship).contains(player.position())) {
            ship.boardTicks = 0;
            ship.boardY = player.getY();
        }
        // Ready for the blocks: the server sends the plot chunk only after this, so the chunk cache knows to keep it.
        Services.NETWORK.sendToServer(new ShipPayloads.ShipReady(ship.id));
    }

    static void move(ShipPayloads.ShipMove p) {
        Ship ship = SHIPS.get(p.shipId());
        if (ship != null) {
            ship.latest = p.pose();
        }
    }

    static void forget(ShipPayloads.ShipForget p) {
        Ship gone = SHIPS.remove(p.shipId());
        if (gone != null) {
            for (long key : gone.chunks) {
                boolean shared = false;
                for (Ship other : SHIPS.values()) {
                    for (long k : other.chunks) {
                        shared |= k == key;
                    }
                }
                if (!shared) {
                    EXPECTED.remove(key);
                }
            }
        }
    }

    static void buoy(ShipPayloads.ShipBuoy p) {
        Ship ship = SHIPS.get(p.shipId());
        if (ship != null) {
            ship.buoy = p;
            ship.swell = Heave.swell(ship.id, p.tonnes());
        }
    }

    static void hullMarks(ShipPayloads.HullMarks p) {
        Ship ship = SHIPS.get(p.shipId());
        if (ship != null) {
            ship.tied = p.tied();
            if (!p.damage().equals(ship.damage)) {
                ship.damage = p.damage();
                ship.damagePart = null;
                ship.dirty = true;
            }
        }
    }

    static void name(ShipPayloads.ShipName p) {
        Ship ship = SHIPS.get(p.shipId());
        if (ship != null) {
            ship.name = p.name();
        }
    }

    /** A tracked ship by id, or null. */
    public static Ship ship(int shipId) {
        return SHIPS.get(shipId);
    }

    /** A block of a tracked ship changed: its drawable blocks are rebuilt on the next tick. */
    static void blockChanged(ShipBodies.Body body) {
        Ship ship = SHIPS.get(body.shipId());
        if (ship != null) {
            ship.dirty = true;
        }
    }

    static void pilot(ShipPayloads.PilotState p) {
        pilotShip = Math.max(0, p.shipId());
    }

    /** Each client tick: steps the interpolation and refreshes each ship's drawable blocks. */
    static void tick() {
        checkLevel();
        ClientLevel level = seenLevel;
        if (level == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        long now = level.getGameTime();
        boolean carried = false;
        int wakes = 0;
        int perShip = switch (mc.options.particles().get()) {
            case ALL -> WAKE_PER_TICK;
            case DECREASED -> 1;
            case MINIMAL -> 0;
        };
        List<ShipBodies.Body> bodies = new ArrayList<>(SHIPS.size());
        for (Ship ship : SHIPS.values()) {
            // From where the ship last stood for collision, not from a pose worked out again: the level's game time
            // can jump (the server corrects it every second), and a step that differs from the one the deck really
            // made would leave the player's feet inside the deck, to fall through it on the next tick.
            ShipPose from = ship.shown;
            ship.previous = ship.current;
            ship.current = ship.latest;
            ShipPose to = ship.heaved(ship.current, now);
            ship.shownBefore = from;
            ship.shown = to;
            double mx = ship.current.x() - ship.previous.x();
            double mz = ship.current.z() - ship.previous.z();
            if (PropellerSpin.underWay(Math.sqrt(mx * mx + mz * mz))
                    || Math.abs(ship.current.yaw() - ship.previous.yaw()) > 0.01) {
                ship.underWayTicks = UNDER_WAY_HOLD;
            } else if (ship.underWayTicks > 0) {
                ship.underWayTicks--;
            }
            ship.spinFrame = PropellerSpin.frame(now, ship.underWay());
            if (!carried && !samePose(from, to)) {
                carried = carry(level, player, ship, from, to);
            }
            refreshBlocks(level, ship, now);
            if (perShip > 0 && wakes < WAKE_SHIPS && wake(level, ship, perShip)) {
                wakes++;
            }
            bodies.add(ShipBodies.Body.of(ship.id, ship.plotOrigin, ship.size, new ShipTransform(to, ship.pivot),
                    water(ship)));
            if (ship.slept && player != null && !player.isSleeping()) {
                // The server stood the player up on the deck where it saw the ship; the swell may have lifted it since.
                ship.boardTicks = 0;
                ship.boardSettled = 0;
                ship.boardY = player.getY();
            }
            ShipBodies.Body bed = player == null ? null : SleepAboard.shipOf(player);
            ship.slept = bed != null && bed.shipId() == ship.id;
            if (ship.boardTicks >= 0) {
                board(level, player, ship);
            }
        }
        ShipBodies.set(level, bodies);
        ShipSleepers.tick(level);
        ClientSeats.tick(level);
    }

    /** Whether {@code player} can be held or settled while boarding (not riding, flying, asleep or spectating). */
    private static boolean boardable(LocalPlayer player) {
        return player != null && !player.isPassenger() && !player.isSpectator() && !player.isSleeping()
                && !player.getAbilities().flying;
    }

    /** The box collision looks for the ship in, at the pose it stands at for collision. */
    private static AABB bounds(Ship ship) {
        return ShipBodies.Body.of(ship.id, ship.plotOrigin, ship.size, new ShipTransform(ship.shown, ship.pivot))
                .bounds();
    }

    /**
     * Boarding: this player stood in the ship when this client began to track it, most often because the hull was
     * launched under their feet. The server clears the hull's blocks from the world at once, but the ship's own blocks
     * reach this client only after it has answered the tracking message, a round trip later; in between there is
     * nothing to stand on. So, for at most {@link #BOARD_HOLD_TICKS}, the player is held at the height they stood at
     * (they can still walk and jump), and once the ship's blocks are here, feet that sank into the deck in the
     * meantime are lifted back onto it ({@link DeckRule#sunkFeetTop}), where there is room. Without this the player
     * ends up inside the deck, which vanilla collision lets them fall through.
     */
    private static void board(ClientLevel level, LocalPlayer player, Ship ship) {
        if (!boardable(player) || player.level() != level || !bounds(ship).contains(player.position())) {
            ship.boardTicks = -1;
            return;
        }
        ship.boardTicks++;
        if (ship.loadedChunks < ship.chunks.length) {
            if (ship.boardTicks > BOARD_HOLD_TICKS) {
                ship.boardTicks = -1;
                return;
            }
            if (player.getY() < ship.boardY) {
                player.setPos(player.getX(), ship.boardY, player.getZ());
                Vec3 v = player.getDeltaMovement();
                player.setDeltaMovement(v.x, 0, v.z);
                player.resetFallDistance();
            }
            return;
        }
        settle(level, player, ship);
        if (++ship.boardSettled >= BOARD_SETTLE_TICKS) {
            ship.boardTicks = -1;
        }
    }

    /** Lifts this player onto the deck their feet sank into, when there is room above it. */
    private static void settle(ClientLevel level, LocalPlayer player, Ship ship) {
        ShipTransform t = new ShipTransform(ship.shown, ship.pivot);
        LevelDeckShapes shapes = new LevelDeckShapes(level, ship.plotOrigin, CollisionContext.empty());
        Box3 box = ShipBodies.box3(player.getBoundingBox());
        List<Box3> found = new ArrayList<>();
        DeckGeometry.forEachWorldBox(t, ship.size, box, shapes, found::add);
        double top = DeckRule.sunkFeetTop(box, found, DeckRule.BOARD_LIFT);
        if (Double.isNaN(top)) {
            return;
        }
        Box3 lifted = box.move(0, top - box.minY(), 0);
        AABB room = new AABB(lifted.minX(), lifted.minY() + 1.0e-3, lifted.minZ(), lifted.maxX(), lifted.maxY(),
                lifted.maxZ());
        if (DeckGeometry.touches(t, ship.size, ShipBodies.box3(room), shapes) || !level.noCollision(player, room)) {
            return;
        }
        player.setPos(player.getX(), top, player.getZ());
        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(v.x, Math.max(0, v.y), v.z);
        player.resetFallDistance();
        player.setOnGround(true);
    }

    /**
     * A ship's water classes ({@link Flooding#classes}) from its cells and the server's waterline and flood water, or
     * null while either is missing. Rebuilt only when the breach or the flood level's layer changes.
     */
    static byte[] water(Ship ship) {
        ShipPayloads.ShipBuoy b = ship.buoy;
        if (ship.waterGrid == null || b == null || Float.isNaN(b.surface())) {
            return null;
        }
        int layers = Flooding.layers(ship.waterGrid, b.waterline());
        if (layers != ship.breachLayers || ship.breach == null) {
            ship.breach = Flooding.breach(ship.waterGrid, layers);
            ship.breachLayers = layers;
            ship.waterClasses = null;
        }
        double level = ship.breach.level(b.flood());
        ship.floodLevel = level;
        int key = layers * 4096 + (int) Math.floor(level - 0.5);
        if (ship.waterClasses == null || key != ship.classesKey) {
            ship.waterClasses = Flooding.classes(ship.waterGrid, ship.breach, level);
            ship.classesKey = key;
        }
        return ship.waterClasses;
    }

    /**
     * A few splash particles at the bow and stern of a ship moving faster than {@link #WAKE_SPEED}, at its waterline.
     * Bow and stern are taken along the way the ship moves this tick. Returns whether any was added.
     */
    private static boolean wake(ClientLevel level, Ship ship, int count) {
        ShipPayloads.ShipBuoy b = ship.buoy;
        double dx = ship.current.x() - ship.previous.x();
        double dz = ship.current.z() - ship.previous.z();
        double speed = Math.sqrt(dx * dx + dz * dz);
        if (b == null || Float.isNaN(b.surface()) || speed < WAKE_SPEED) {
            return false;
        }
        ShipTransform t = new ShipTransform(ship.current, ship.pivot);
        Point3 centre = t.toWorld(new Point3(ship.size.x() / 2.0, 0, ship.size.z() / 2.0));
        double half = 0.5 * Math.max(ship.size.x(), ship.size.z());
        double ux = dx / speed;
        double uz = dz / speed;
        double y = centre.y() + b.draft() + 0.1;
        var random = level.getRandom();
        for (int i = 0; i < count; i++) {
            double side = (random.nextDouble() - 0.5) * 2.0;
            level.addParticle(ParticleTypes.SPLASH, centre.x() + ux * half - uz * side, y,
                    centre.z() + uz * half + ux * side, -ux * 0.1, 0.05, -uz * 0.1);
            level.addParticle(ParticleTypes.SPLASH, centre.x() - ux * half + uz * side, y,
                    centre.z() - uz * half - ux * side, 0, 0.05, 0);
        }
        return true;
    }

    /**
     * Carries this client's own player with a ship that moved from {@code from} to {@code to} this tick, when the player
     * rides it ({@link DeckRule#aboard} at {@code from}). Done here, at the end of the client tick and with the same pose
     * step the ship is drawn with, so the player and the deck move together frame by frame: the player's last-tick
     * position and yaw are left as they were and vanilla's own interpolation carries the camera smoothly to the new
     * ones, exactly as the ship's drawing goes from its previous pose to its current one. The server receives the
     * result as the player's ordinary movement. Returns whether the player was carried.
     */
    private static boolean carry(ClientLevel level, LocalPlayer player, Ship ship, ShipPose from, ShipPose to) {
        if (player == null || player.level() != level || player.isPassenger() || player.isSpectator()
                || player.isSleeping()) {
            return false;
        }
        ShipTransform t0 = new ShipTransform(from, ship.pivot);
        LevelDeckShapes shapes = new LevelDeckShapes(level, ship.plotOrigin, CollisionContext.empty());
        if (!DeckRule.aboard(player.onGround(), t0, ship.size, ShipBodies.box3(player.getBoundingBox()), shapes)) {
            return false;
        }
        DeckCarry.carry(player, t0, new ShipTransform(to, ship.pivot));
        return true;
    }

    private static boolean samePose(ShipPose a, ShipPose b) {
        return a.x() == b.x() && a.y() == b.y() && a.z() == b.z() && a.yaw() == b.yaw();
    }

    /**
     * Rebuilds a ship's drawable blocks when something aboard changed (a block, a chunk arriving or going), and at
     * most every {@link #RESCAN_TICKS} otherwise. A block whose six neighbours are all whole opaque blocks of the ship
     * cannot be seen and is left out, so a solid hull costs about its surface, not its volume.
     */
    private static void refreshBlocks(ClientLevel level, Ship ship, long now) {
        int loaded = 0;
        for (long key : ship.chunks) {
            if (level.getChunkSource().getChunk(ChunkPos.getX(key), ChunkPos.getZ(key), false) != null) {
                loaded++;
            }
        }
        if (loaded != ship.loadedChunks) {
            ship.loadedChunks = loaded;
            ship.dirty = true;
        }
        if (!ship.dirty && Math.floorMod(now + ship.id, RESCAN_TICKS) != 0) {
            return;
        }
        ship.dirty = false;
        if (loaded == 0) {
            ship.blockPositions = List.of();
            ship.blockStates = List.of();
            ship.spinPositions = List.of();
            ship.spinStates = List.of();
            ship.blocksVersion++;
            setWaterGrid(ship, null);
            return;
        }
        Cell o = ship.plotOrigin;
        int sx = ship.size.x();
        int sy = ship.size.y();
        int sz = ship.size.z();
        BlockState[] grid = new BlockState[sx * sy * sz];
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = 0; y < sy; y++) {
            for (int x = 0; x < sx; x++) {
                for (int z = 0; z < sz; z++) {
                    grid[(y * sx + x) * sz + z] = level.getBlockState(at.set(o.x() + x, o.y() + y, o.z() + z));
                }
            }
        }
        List<BlockPos> positions = new ArrayList<>();
        List<BlockState> states = new ArrayList<>();
        List<BlockPos> spinPositions = new ArrayList<>();
        List<BlockState> spinStates = new ArrayList<>();
        for (int y = 0; y < sy; y++) {
            for (int x = 0; x < sx; x++) {
                for (int z = 0; z < sz; z++) {
                    BlockState state = grid[(y * sx + x) * sz + z];
                    if (state.getRenderShape() != RenderShape.MODEL || hidden(grid, sx, sy, sz, x, y, z)) {
                        continue;
                    }
                    BlockPos pos = new BlockPos(o.x() + x, o.y() + y, o.z() + z);
                    if (state.getBlock() instanceof PropellerBlock) {
                        spinPositions.add(pos);
                        spinStates.add(state);
                    } else {
                        positions.add(pos);
                        states.add(state);
                    }
                }
            }
        }
        ship.blockPositions = positions;
        ship.blockStates = states;
        ship.spinPositions = spinPositions;
        ship.spinStates = spinStates;
        ship.blocksVersion++;
        if (loaded < ship.chunks.length) {
            setWaterGrid(ship, null);
            return;
        }
        Flooding.Grid water = new Flooding.Grid(sx, sy, sz);
        for (int y = 0; y < sy; y++) {
            for (int x = 0; x < sx; x++) {
                for (int z = 0; z < sz; z++) {
                    BlockState state = grid[(y * sx + x) * sz + z];
                    if (!state.isAir()) {
                        byte code = HullWater.code(state, level, at.set(o.x() + x, o.y() + y, o.z() + z));
                        water.set(x, y, z, code == Flooding.TIGHT && ship.damage.holed(new Cell(x, y, z))
                                ? Flooding.HOLE : code);
                    }
                }
            }
        }
        setWaterGrid(ship, water);
    }

    private static void setWaterGrid(Ship ship, Flooding.Grid grid) {
        if (grid == null ? ship.waterGrid == null : grid.sameCells(ship.waterGrid)) {
            return;
        }
        ship.waterGrid = grid;
        ship.breach = null;
        ship.breachLayers = -1;
        ship.waterClasses = null;
        ship.waterVersion++;
    }

    /** Whether all six neighbours of ship cell {@code (x, y, z)} are whole opaque blocks of the ship. */
    private static boolean hidden(BlockState[] grid, int sx, int sy, int sz, int x, int y, int z) {
        return solid(grid, sx, sy, sz, x - 1, y, z) && solid(grid, sx, sy, sz, x + 1, y, z)
                && solid(grid, sx, sy, sz, x, y - 1, z) && solid(grid, sx, sy, sz, x, y + 1, z)
                && solid(grid, sx, sy, sz, x, y, z - 1) && solid(grid, sx, sy, sz, x, y, z + 1);
    }

    private static boolean solid(BlockState[] grid, int sx, int sy, int sz, int x, int y, int z) {
        if (x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz) {
            return false;
        }
        BlockState state = grid[(y * sx + x) * sz + z];
        return state.isSolidRender() && state.getRenderShape() == RenderShape.MODEL;
    }

    /** A new or absent level empties everything: the server tracks afresh after a respawn or dimension change. */
    private static void checkLevel() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != seenLevel) {
            SHIPS.clear();
            EXPECTED.clear();
            ClientSeats.clear();
            ShipBodies.clearSide(true);
            if (level == null) {
                pilotShip = 0;
            }
            seenLevel = level;
        }
    }
}
