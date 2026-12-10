package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;

import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

import za.co.neroland.neroships.network.ShipNetwork;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.motion.TrackingRange;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.ShipStore;

/**
 * Which players are sent which ships. A player tracks an afloat ship in their own dimension while its pivot is within
 * {@link TrackingRange} of them (the server's view distance). Tracking starts with {@link ShipPayloads.ShipTrack}; once
 * the client answers {@link ShipPayloads.ShipReady}, the ship's plot chunk is sent to that player as an ordinary chunk
 * (even though it is far outside their view), and from then on vanilla keeps it current for them: the
 * {@code ChunkMap.isChunkTracked} mixin answers true for exactly the plot chunks this class has delivered to that
 * player. Pose changes follow as {@link ShipPayloads.ShipMove}, at most one per ship per tick. Tracking ends with
 * {@link ShipPayloads.ShipForget} and a chunk forget when the player leaves the range or the dimension, the ship
 * moors, or the player respawns; a player who logs out is simply forgotten.
 *
 * <p>Only a tracking player is sent a ship's pose or blocks. Session memory only: nothing here is saved or logged.
 */
public final class ShipTracking {

    private static final class Tracked {
        final long chunk;
        ShipPose sent;
        boolean ready;

        Tracked(long chunk, ShipPose sent) {
            this.chunk = chunk;
            this.sent = sent;
        }
    }

    private static final class Viewer {
        final ServerPlayer player;
        final Level level;
        final Map<Integer, Tracked> ships = new HashMap<>();
        final LongSet delivered = new LongOpenHashSet();

        Viewer(ServerPlayer player) {
            this.player = player;
            this.level = player.level();
        }
    }

    private static final Map<UUID, Viewer> VIEWERS = new HashMap<>();
    /** Fast path for the chunk-map mixin: false while no player has a ship chunk delivered. */
    private static volatile boolean anyDelivered;

    private ShipTracking() {
    }

    /**
     * Whether ship-plot chunk {@code (chunkX, chunkZ)} has been delivered to {@code player} (the chunk-map mixin's
     * question). Server thread only.
     */
    public static boolean receives(ServerPlayer player, int chunkX, int chunkZ) {
        if (!anyDelivered) {
            return false;
        }
        Viewer v = VIEWERS.get(player.getUUID());
        return v != null && v.player == player && v.delivered.contains(ChunkPos.pack(chunkX, chunkZ));
    }

    /** Serverbound {@link ShipPayloads.ShipReady}: the sender's client registered the ship; send its blocks. */
    public static void ready(ShipPayloads.ShipReady payload, ServerPlayer sender) {
        Viewer v = VIEWERS.get(sender.getUUID());
        if (v == null || v.player != sender) {
            return;
        }
        Tracked t = v.ships.get(payload.shipId());
        if (t == null || t.ready) {
            return;
        }
        t.ready = true;
        deliver(v, t.chunk);
    }

    /** Whether {@code player} tracks ship {@code shipId}. */
    public static boolean tracks(ServerPlayer player, int shipId) {
        Viewer v = VIEWERS.get(player.getUUID());
        return v != null && v.player == player && v.ships.containsKey(shipId);
    }

    /** One tick: starts, updates and ends tracking for every online player. */
    static void tick(MinecraftServer server) {
        double range = TrackingRange.forViewDistance(server.getPlayerList().getViewDistance());
        Map<String, List<ShipRecord>> afloat = new HashMap<>();
        for (ShipRecord ship : ShipStore.get(server).snapshot()) {
            if (ship.state() == ShipLifecycle.AFLOAT) {
                afloat.computeIfAbsent(ship.dimension(), d -> new ArrayList<>()).add(ship);
            }
        }
        Set<UUID> online = new HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            online.add(player.getUUID());
            Viewer v = VIEWERS.get(player.getUUID());
            if (v != null && (v.player != player || v.level != player.level())) {
                // Respawned or changed dimension: the old view is void. After a respawn in the same dimension the
                // client may keep its level, so it is told; after a dimension change its level is new and holds none.
                if (v.level == player.level()) {
                    end(v, player);
                }
                VIEWERS.remove(player.getUUID());
                v = null;
            }
            String dimension = player.level().dimension().identifier().toString();
            List<ShipRecord> ships = afloat.getOrDefault(dimension, List.of());
            if (v == null) {
                if (ships.isEmpty()) {
                    continue;
                }
                v = new Viewer(player);
                VIEWERS.put(player.getUUID(), v);
            }
            update(v, ships, range);
            if (v.ships.isEmpty() && v.delivered.isEmpty()) {
                VIEWERS.remove(player.getUUID());
            }
        }
        VIEWERS.keySet().removeIf(id -> !online.contains(id));
        refreshFastPath();
    }

    private static void update(Viewer v, List<ShipRecord> ships, double range) {
        ServerPlayer player = v.player;
        Set<Integer> seen = new HashSet<>();
        for (ShipRecord ship : ships) {
            ShipPose pose = ShipSailing.pose(ship);
            Tracked t = v.ships.get(ship.id());
            boolean should = TrackingRange.shouldTrack(t != null, player.getX(), player.getZ(), pose.x(), pose.z(),
                    range);
            if (!should) {
                continue;
            }
            seen.add(ship.id());
            if (t == null) {
                boolean sent = ShipNetwork.send(player, new ShipPayloads.ShipTrack(ship.id(), ship.plotOrigin(),
                        ship.size(), ship.helm(), pose));
                if (sent) {
                    long chunk = ChunkPos.pack(Math.floorDiv(ship.plotOrigin().x(), 16),
                            Math.floorDiv(ship.plotOrigin().z(), 16));
                    v.ships.put(ship.id(), new Tracked(chunk, pose));
                }
                continue;
            }
            if (!samePose(t.sent, pose)) {
                ShipNetwork.send(player, new ShipPayloads.ShipMove(ship.id(), pose));
                t.sent = pose;
            }
            if (t.ready && !v.delivered.contains(t.chunk)) {
                deliver(v, t.chunk);
            }
        }
        Iterator<Map.Entry<Integer, Tracked>> it = v.ships.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Tracked> e = it.next();
            if (!seen.contains(e.getKey())) {
                it.remove();
                ShipNetwork.send(player, new ShipPayloads.ShipForget(e.getKey()));
                withdraw(v, e.getValue().chunk, player);
            }
        }
        // A plot chunk inside the player's own view is vanilla's to send and forget.
        v.delivered.removeIf((long key) -> player.getChunkTrackingView().contains(ChunkPos.getX(key),
                ChunkPos.getZ(key)));
    }

    /** Sends a plot chunk to the viewer, unless vanilla already sends it to them. */
    private static void deliver(Viewer v, long key) {
        int cx = ChunkPos.getX(key);
        int cz = ChunkPos.getZ(key);
        if (v.player.getChunkTrackingView().contains(cx, cz) || !(v.level instanceof ServerLevel level)) {
            return;
        }
        LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
        if (chunk == null) {
            return;
        }
        v.player.connection.send(new ClientboundLevelChunkWithLightPacket(chunk, level.getLightEngine(), null, null));
        v.delivered.add(key);
        anyDelivered = true;
    }

    /** Takes a delivered plot chunk back from {@code to} (the viewer's player, or its respawned successor). */
    private static void withdraw(Viewer v, long key, ServerPlayer to) {
        if (!v.delivered.remove(key)) {
            return;
        }
        int cx = ChunkPos.getX(key);
        int cz = ChunkPos.getZ(key);
        if (!to.getChunkTrackingView().contains(cx, cz)) {
            to.connection.send(new ClientboundForgetLevelChunkPacket(new ChunkPos(cx, cz)));
        }
    }

    /** Ends every tracking of a viewer, telling {@code to}'s client. */
    private static void end(Viewer v, ServerPlayer to) {
        for (Integer id : v.ships.keySet()) {
            ShipNetwork.send(to, new ShipPayloads.ShipForget(id));
        }
        v.ships.clear();
        for (long key : v.delivered.toLongArray()) {
            withdraw(v, key, to);
        }
    }

    private static void refreshFastPath() {
        boolean any = false;
        for (Viewer v : VIEWERS.values()) {
            if (!v.delivered.isEmpty()) {
                any = true;
                break;
            }
        }
        anyDelivered = any;
    }

    private static boolean samePose(ShipPose a, ShipPose b) {
        return a.x() == b.x() && a.y() == b.y() && a.z() == b.z() && a.yaw() == b.yaw();
    }

    /** Forgets everything (server stopping). */
    static void clear() {
        VIEWERS.clear();
        anyDelivered = false;
    }
}
