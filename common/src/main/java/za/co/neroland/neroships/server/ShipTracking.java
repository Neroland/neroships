package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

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
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.damage.HullDamage;
import za.co.neroland.neroships.ship.deck.DeckHold;
import za.co.neroland.neroships.ship.motion.TrackingRange;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.PlotLayout;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * Which players are sent which ships. A player tracks a ship in their own dimension whose plot is its whole copy
 * ({@code ShipTransfer.present}: afloat, or launching or mooring with the plot written) while its pivot is within
 * {@link TrackingRange} of them (the server's view distance). Tracking starts with {@link ShipPayloads.ShipTrack} and
 * the ship's weight ({@link ShipPayloads.ShipBuoy}, again whenever it changes); once the client answers
 * {@link ShipPayloads.ShipReady}, every chunk the ship's hull covers in its plot is sent to that player as an ordinary
 * chunk (even though it is far outside their view), and from then on vanilla keeps them current for them: the
 * {@code ChunkMap.isChunkTracked} mixin answers true for exactly the plot chunks this class has delivered to that
 * player. A chunk that was not loaded yet is sent on a later tick. Pose changes follow as
 * {@link ShipPayloads.ShipMove}, at most one per ship per tick; the bob is not sent (each side computes it). Tracking ends with
 * {@link ShipPayloads.ShipForget} and a chunk forget when the player leaves the range or the dimension, the ship
 * moors, or the player respawns; a player who logs out is simply forgotten.
 *
 * <p>A player who is aboard when tracking starts is kept on the deck until they have it ({@link DeckPlaces}).
 *
 * <p>Only a tracking player is sent a ship's pose or blocks. Session memory only: nothing here is saved or logged.
 */
public final class ShipTracking {

    private static final class Tracked {
        final long[] chunks;
        ShipPose sent;
        ShipPayloads.ShipBuoy buoy;
        String name;
        HullDamage damage = HullDamage.NONE;
        int tied;
        boolean ready;
        /** Whether every plot chunk has gone out once. */
        boolean complete;
        /** The player's place aboard until they have the ship's blocks and stand on them; null when not needed. */
        DeckHold hold;

        Tracked(long[] chunks, ShipPose sent) {
            this.chunks = chunks;
            this.sent = sent;
        }
    }

    private static final class Viewer {
        final ServerPlayer player;
        final Level level;
        final Map<Integer, Tracked> ships = new HashMap<>();
        /** Plot chunks about to be sent, each with the light work it waits for. */
        final Map<Long, CompletableFuture<?>> lighting = new HashMap<>();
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
        for (long key : t.chunks) {
            deliver(v, key);
        }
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
        ShipStore store = ShipStore.get(server);
        float bobbing = (float) ShipBuoyancy.bobbing();
        for (ShipRecord ship : store.snapshot()) {
            if (ShipTransfer.present(store, ship)) {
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
            update(v, store, ships, range, bobbing);
            if (v.ships.isEmpty() && v.delivered.isEmpty()) {
                VIEWERS.remove(player.getUUID());
            }
        }
        VIEWERS.keySet().removeIf(id -> !online.contains(id));
        refreshFastPath();
    }

    private static void update(Viewer v, ShipStore store, List<ShipRecord> ships, double range, float bobbing) {
        ServerPlayer player = v.player;
        Set<Integer> seen = new HashSet<>();
        for (ShipRecord ship : ships) {
            ShipPose pose = ShipSailing.pose(ship);
            Tracked t = v.ships.get(ship.id());
            boolean should = TrackingRange.shouldTrack(t != null, player.getX(), player.getZ(), pose.x(), pose.z(),
                    range);
            // A ship that came out elsewhere in the same world lies in another plot: she is told of afresh next tick.
            if (!should || t != null && t.chunks[0] != plotKey(ship)) {
                continue;
            }
            seen.add(ship.id());
            if (t == null) {
                boolean sent = ShipNetwork.send(player, new ShipPayloads.ShipTrack(ship.id(), ship.plotOrigin(),
                        ship.size(), ship.helm(), pose));
                if (sent) {
                    int[] xz = PlotLayout.hullChunks(ship.plotOrigin(), ship.size());
                    long[] chunks = new long[xz.length / 2];
                    for (int i = 0; i < chunks.length; i++) {
                        chunks[i] = ChunkPos.pack(xz[2 * i], xz[2 * i + 1]);
                    }
                    t = new Tracked(chunks, pose);
                    t.hold = DeckPlaces.begin(player, ship, pose);
                    v.ships.put(ship.id(), t);
                    sendBuoy(player, t, ship, bobbing);
                    sendName(player, t, ship);
                    sendMarks(player, t, ship, store);
                }
                continue;
            }
            sendBuoy(player, t, ship, bobbing);
            sendName(player, t, ship);
            sendMarks(player, t, ship, store);
            if (!samePose(t.sent, pose)) {
                ShipNetwork.send(player, new ShipPayloads.ShipMove(ship.id(), pose));
                t.sent = pose;
            }
            if (t.ready) {
                for (long key : t.chunks) {
                    if (!v.delivered.contains(key)) {
                        deliver(v, key);
                    }
                }
            }
            if (t.hold != null || !t.complete) {
                t.complete = t.ready && sentAll(v, t);
                if (t.hold == null) {
                    t.hold = DeckPlaces.begin(player, ship, pose); // came aboard before her blocks had all gone out
                } else if (!DeckPlaces.tick(player, ship, pose, t.hold, t.complete)) {
                    t.hold = null;
                }
            }
        }
        Iterator<Map.Entry<Integer, Tracked>> it = v.ships.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Tracked> e = it.next();
            if (!seen.contains(e.getKey())) {
                it.remove();
                ShipNetwork.send(player, new ShipPayloads.ShipForget(e.getKey()));
                for (long key : e.getValue().chunks) {
                    withdraw(v, key, player);
                }
            }
        }
        // A plot chunk inside the player's own view is vanilla's to send and forget.
        v.delivered.removeIf((long key) -> player.getChunkTrackingView().contains(ChunkPos.getX(key),
                ChunkPos.getZ(key)));
    }

    /** Whether every plot chunk of a ship has gone to the viewer, from here or from vanilla. */
    private static boolean sentAll(Viewer v, Tracked t) {
        for (long key : t.chunks) {
            if (!v.delivered.contains(key)
                    && !v.player.getChunkTrackingView().contains(ChunkPos.getX(key), ChunkPos.getZ(key))) {
                return false;
            }
        }
        return true;
    }

    /** The first of the ship's plot chunks, as {@link Tracked#chunks} lists them. */
    private static long plotKey(ShipRecord ship) {
        int[] xz = PlotLayout.hullChunks(ship.plotOrigin(), ship.size());
        return ChunkPos.pack(xz[0], xz[1]);
    }

    /** Sends the ship's weight to a tracking player when it is new or has changed. */
    private static void sendBuoy(ServerPlayer player, Tracked t, ShipRecord ship, float bobbing) {
        ShipBuoyancy.State s = ShipBuoyancy.known(ship.id());
        if (s == null) {
            return;
        }
        // Water and waterline rounded, so a filling hull is not re-sent every tick.
        double flood = Math.round(s.flood() * 4) / 4.0;
        boolean onWater = !Double.isNaN(ship.waterline());
        int flags = (onWater && s.overloaded() ? ShipPayloads.ShipBuoy.OVERLOADED : 0)
                | (s.flooding() ? ShipPayloads.ShipBuoy.FLOODING : 0)
                | (onWater && s.sinking() ? ShipPayloads.ShipBuoy.SINKING : 0);
        ShipPayloads.ShipBuoy now = new ShipPayloads.ShipBuoy(ship.id(), s.tonnes() - s.flood() + flood,
                (float) s.draft(), s.blocks(), flags, onWater ? bobbing : 0, (float) ship.waterline(),
                (float) (Math.round(s.localWaterline() * 20) / 20.0), (float) flood);
        if (!now.equals(t.buoy) && ShipNetwork.send(player, now)) {
            t.buoy = now;
        }
    }

    /** Sends the damage to the ship's hull, and the ship a line ties her to, to a tracking player on a change. */
    private static void sendMarks(ServerPlayer player, Tracked t, ShipRecord ship, ShipStore store) {
        HullDamage damage = store.sea(ship.id()).damage();
        List<Integer> lines = Grapples.tied(ship.id());
        int tied = lines.isEmpty() ? 0 : lines.get(0);
        if ((tied != t.tied || !damage.equals(t.damage))
                && ShipNetwork.send(player, new ShipPayloads.HullMarks(ship.id(), damage, tied))) {
            t.damage = damage;
            t.tied = tied;
        }
    }

    /** Sends the ship's name to a tracking player when it is new or has changed. */
    private static void sendName(ServerPlayer player, Tracked t, ShipRecord ship) {
        String name = ship.name() == null ? "" : ship.name();
        if (!name.equals(t.name) && ShipNetwork.send(player, new ShipPayloads.ShipName(ship.id(), name))) {
            t.name = name;
        }
    }

    /**
     * Sends a plot chunk to the viewer, unless vanilla already sends it to them. It goes out once the light engine has
     * done its work there: a chunk sent before that (just loaded, or just filled by a launch) is drawn black.
     */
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
        CompletableFuture<?> light = v.lighting.get(key);
        if (light == null) {
            //? if >=1.20.2 {
            v.lighting.put(key, level.getChunkSource().getLightEngine().waitForPendingTasks(cx, cz));
            //?} else {
            /*// The light engine cannot be asked before 1.20.2: give it a second.
            v.lighting.put(key, CompletableFuture.runAsync(() -> { },
                    CompletableFuture.delayedExecutor(1, java.util.concurrent.TimeUnit.SECONDS)));
            *///?}
            return;
        }
        if (!light.isDone()) {
            return;
        }
        v.lighting.remove(key);
        v.player.connection.send(new ClientboundLevelChunkWithLightPacket(chunk, level.getLightEngine(), null, null));
        v.delivered.add(key);
        anyDelivered = true;
    }

    /** Takes a delivered plot chunk back from {@code to} (the viewer's player, or its respawned successor). */
    private static void withdraw(Viewer v, long key, ServerPlayer to) {
        v.lighting.remove(key);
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
        v.lighting.clear();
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
