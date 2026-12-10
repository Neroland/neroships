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
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.platform.Services;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;

/**
 * The ships this client tracks, as the server sent them: plot, size, helm and the last two poses (for interpolation).
 * Memory only, main thread only; emptied when the client's level changes or it disconnects.
 */
public final class ClientShips {

    /** One tracked ship. */
    public static final class Ship {
        final int id;
        final Cell plotOrigin;
        final Cell size;
        final Point3 pivot;
        final long chunk;
        ShipPose previous;
        ShipPose current;
        ShipPose latest;
        /** The ship's drawable blocks (plot positions and states), refreshed each client tick. */
        List<BlockPos> blockPositions = List.of();
        List<BlockState> blockStates = List.of();

        Ship(ShipPayloads.ShipTrack p) {
            this.id = p.shipId();
            this.plotOrigin = p.plotOrigin();
            this.size = p.size();
            this.pivot = new Point3(p.helm().x() + 0.5, p.helm().y() + 0.5, p.helm().z() + 0.5);
            this.chunk = ChunkPos.pack(Math.floorDiv(plotOrigin.x(), 16), Math.floorDiv(plotOrigin.z(), 16));
            this.previous = p.pose();
            this.current = p.pose();
            this.latest = p.pose();
        }

        public int id() {
            return id;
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

        /** The pose between the last two client ticks, {@code partialTick} of the way. */
        public ShipPose pose(float partialTick) {
            double t = Math.min(1.0, Math.max(0.0, partialTick));
            double yaw = previous.yaw() + Mth.wrapDegrees(current.yaw() - previous.yaw()) * t;
            return new ShipPose(Mth.lerp(t, previous.x(), current.x()), Mth.lerp(t, previous.y(), current.y()),
                    Mth.lerp(t, previous.z(), current.z()), yaw);
        }
    }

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
        EXPECTED.add(ship.chunk);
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
            boolean shared = false;
            for (Ship other : SHIPS.values()) {
                shared |= other.chunk == gone.chunk;
            }
            if (!shared) {
                EXPECTED.remove(gone.chunk);
            }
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
        for (Ship ship : SHIPS.values()) {
            ship.previous = ship.current;
            ship.current = ship.latest;
            refreshBlocks(level, ship);
        }
    }

    private static void refreshBlocks(ClientLevel level, Ship ship) {
        if (level.getChunkSource().getChunk(ChunkPos.getX(ship.chunk), ChunkPos.getZ(ship.chunk), false) == null) {
            ship.blockPositions = List.of();
            ship.blockStates = List.of();
            return;
        }
        List<BlockPos> positions = new ArrayList<>();
        List<BlockState> states = new ArrayList<>();
        Cell o = ship.plotOrigin;
        for (int y = 0; y < ship.size.y(); y++) {
            for (int x = 0; x < ship.size.x(); x++) {
                for (int z = 0; z < ship.size.z(); z++) {
                    BlockPos pos = new BlockPos(o.x() + x, o.y() + y, o.z() + z);
                    BlockState state = level.getBlockState(pos);
                    if (state.getRenderShape() == RenderShape.MODEL) {
                        positions.add(pos);
                        states.add(state);
                    }
                }
            }
        }
        ship.blockPositions = positions;
        ship.blockStates = states;
    }

    /** A new or absent level empties everything: the server tracks afresh after a respawn or dimension change. */
    private static void checkLevel() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != seenLevel) {
            SHIPS.clear();
            EXPECTED.clear();
            if (level == null) {
                pilotShip = 0;
            }
            seenLevel = level;
        }
    }
}
