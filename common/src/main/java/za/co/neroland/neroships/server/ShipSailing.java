package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.network.ShipNetwork;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.motion.Compass;
import za.co.neroland.neroships.ship.motion.Conn;
import za.co.neroland.neroships.ship.motion.MoveRule;
import za.co.neroland.neroships.ship.motion.Steering;
import za.co.neroland.neroships.ship.motion.Throttle;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * Moves ships. Each afloat ship has a bridge ({@link Conn}: the telegraph, the pilot's keys, the anchor). Each server
 * tick, a ship that is not at anchor and has somewhere to go gets one {@link Steering} step towards its telegraph speed
 * and one {@link MoveRule} test against the world (loaded chunks only), its live pose is updated, and whatever rides it
 * is carried along ({@link ShipCarry}). A ship nobody pilots brakes and drops anchor once at rest; while anchored its
 * pose is locked and the wheel is ignored. The anchor is saved on the ship's record; the telegraph is session memory.
 * The live pose is written to the record at a low rate: when the ship comes to rest, every {@value #SAVE_INTERVAL}
 * ticks while it moves, and before it moors or the server stops. The pilot gets the panel every
 * {@value #HUD_INTERVAL} ticks.
 */
public final class ShipSailing {

    /** Ticks between pose writes while a ship is under way. */
    public static final int SAVE_INTERVAL = 100;
    /** Ticks between pilot panel updates. */
    public static final int HUD_INTERVAL = 5;
    /** Ticks between two notices of the same kind for one ship. */
    private static final int NOTICE_COOLDOWN = 60;

    private static final class Live {
        ShipPose pose;
        Steering.State state = Steering.State.REST;
        final MoveRule.Hull hull;
        int sinceSave;
        boolean unsaved;

        Live(ShipPose pose, MoveRule.Hull hull) {
            this.pose = pose;
            this.hull = hull;
        }
    }

    private static final class Bridge {
        final Conn conn;
        long lastNotice = Long.MIN_VALUE / 2;
        MoveRule.Verdict lastStop = MoveRule.Verdict.CLEAR;

        Bridge(boolean anchored) {
            this.conn = new Conn(anchored);
        }
    }

    private static final Map<Integer, Live> LIVE = new HashMap<>();
    private static final Map<Integer, Bridge> BRIDGES = new HashMap<>();

    private ShipSailing() {
    }

    /** Where {@code ship} is now: its live pose while it is under way, else the pose in its record. */
    public static ShipPose pose(ShipRecord ship) {
        Live live = LIVE.get(ship.id());
        return live == null ? ship.pose() : live.pose;
    }

    /** Whether ship {@code shipId} is under way (has live motion). */
    public static boolean underWay(int shipId) {
        return LIVE.containsKey(shipId);
    }

    /** Ship {@code shipId}'s speed in blocks per tick (0 at rest). */
    public static double speed(int shipId) {
        Live live = LIVE.get(shipId);
        return live == null ? 0 : live.state.speed();
    }

    private static Bridge bridge(ShipRecord ship) {
        return BRIDGES.computeIfAbsent(ship.id(), k -> new Bridge(ship.anchored()));
    }

    /** Ship {@code ship}'s telegraph setting. */
    public static Throttle throttle(ShipRecord ship) {
        Bridge b = BRIDGES.get(ship.id());
        return b == null ? Throttle.STOP : b.conn.throttle();
    }

    /** Whether ship {@code ship}'s anchor is waiting for it to stop. */
    public static boolean anchoring(ShipRecord ship) {
        Bridge b = BRIDGES.get(ship.id());
        return b != null && b.conn.anchoring();
    }

    /**
     * Asks ship {@code shipId} to anchor: telegraph to stop, brake, and drop anchor once at rest (at once if it is at
     * rest). False when it is not afloat or already anchored. The caller has checked the player's rights.
     */
    public static boolean anchor(MinecraftServer server, int shipId) {
        ShipRecord ship = afloat(server, shipId);
        if (ship == null || ship.anchored()) {
            return false;
        }
        return bridge(ship).conn.anchor();
    }

    /** Weighs ship {@code shipId}'s anchor. False when it is not afloat or not anchored. */
    public static boolean weigh(MinecraftServer server, int shipId) {
        ShipRecord ship = afloat(server, shipId);
        if (ship == null) {
            return false;
        }
        boolean was = bridge(ship).conn.weigh();
        if (ship.anchored()) {
            ShipStore.get(server).put(ship.withAnchored(false));
            return true;
        }
        return was;
    }

    /** Sets ship {@code shipId}'s telegraph directly (tests and server drives). Ignored while it is anchored. */
    public static void setThrottle(MinecraftServer server, int shipId, Throttle throttle) {
        ShipRecord ship = afloat(server, shipId);
        if (ship != null) {
            bridge(ship).conn.setThrottle(throttle);
        }
    }

    private static ShipRecord afloat(MinecraftServer server, int shipId) {
        return ShipStore.get(server).ship(shipId).filter(r -> r.state() == ShipLifecycle.AFLOAT).orElse(null);
    }

    /** One tick of motion for every afloat ship. */
    static void tick(MinecraftServer server) {
        ShipStore store = ShipStore.get(server);
        double top = NeroShipsConfig.shipTopSpeed();
        double rate = NeroShipsConfig.shipTurnRate();
        int depth = NeroShipsConfig.minWaterDepth();
        long now = server.getTickCount();
        for (ShipRecord ship : store.snapshot()) {
            if (ship.state() != ShipLifecycle.AFLOAT) {
                LIVE.remove(ship.id());
                BRIDGES.remove(ship.id());
                continue;
            }
            Bridge bridge = bridge(ship);
            Conn conn = bridge.conn;
            Optional<ServerPlayer> pilot = ShipPilots.pilotOf(ship.id());
            if (pilot.isPresent()) {
                if (conn.input(ShipPilots.flagsFor(ship.id())) == Conn.Effect.IGNORED_ANCHORED
                        && now - bridge.lastNotice >= NOTICE_COOLDOWN) {
                    bridge.lastNotice = now;
                    ShipNotices.info(pilot.get(), Component.translatable("neroships.notice.at_anchor"),
                            Component.translatable("neroships.notice.at_anchor.body"));
                }
            } else if (!conn.anchored() && !conn.anchoring()) {
                conn.release();
            }
            Live live = LIVE.get(ship.id());
            if (live == null) {
                if (conn.anchored() || conn.anchoring()) {
                    conn.settle(Steering.State.REST);
                    if (!ship.anchored()) {
                        store.put(ship.withAnchored(true));
                        pilot.ifPresent(p -> ShipNotices.good(p, Component.translatable("neroships.notice.anchored"),
                                Component.translatable("neroships.notice.anchored.body")));
                    }
                    continue;
                }
                boolean turning = (conn.steeringFlags() & (Steering.LEFT | Steering.RIGHT)) != 0;
                if (conn.targetSpeed(top) == 0 && !turning) {
                    continue;
                }
                ServerLevel level = ShipTransfer.levelOf(server, ship.dimension());
                if (level == null) {
                    continue;
                }
                if (ship.anchored()) {
                    store.put(ship.withAnchored(false));
                }
                live = new Live(ship.pose(), hullOf(level, ship));
                LIVE.put(ship.id(), live);
            }
            ServerLevel level = ShipTransfer.levelOf(server, ship.dimension());
            if (level == null) {
                continue;
            }
            live.state = conn.step(live.state, top, rate);
            if (!live.state.atRest()) {
                ShipPose desired = Steering.advance(live.pose, ship.bow().stepX(), ship.bow().stepZ(), live.state);
                MoveRule.Outcome out = MoveRule.resolve(live.hull, ship.pivot(), live.pose, desired, depth,
                        new LevelMoveProbe(level));
                if (!out.translated()) {
                    live.state = live.state.withSpeed(0);
                }
                if (!out.rotated()) {
                    live.state = live.state.withTurn(0);
                }
                if (out.kind() != MoveRule.Kind.NONE) {
                    ShipPose before = live.pose;
                    live.pose = out.pose();
                    live.unsaved = true;
                    ShipCarry.carry(level, ship, before, live.pose);
                }
                stopped(bridge, out, pilot.orElse(null), now);
            }
            live.sinceSave++;
            boolean dropped = conn.settle(live.state);
            boolean turning = (conn.steeringFlags() & (Steering.LEFT | Steering.RIGHT)) != 0;
            if (dropped) {
                settle(server, ship.id());
                store.ship(ship.id()).ifPresent(r -> store.put(r.withAnchored(true)));
                pilot.ifPresent(p -> ShipNotices.good(p, Component.translatable("neroships.notice.anchored"),
                        Component.translatable("neroships.notice.anchored.body")));
            } else if (live.state.atRest() && conn.targetSpeed(top) == 0 && !turning) {
                settle(server, ship.id());
            } else if (live.unsaved && live.sinceSave >= SAVE_INTERVAL) {
                write(store, ship.id(), live);
            }
        }
        if (now % HUD_INTERVAL == 0) {
            sendPanels(store);
        }
    }

    /** Tells the pilot once when the ship stops against the shore or in shallow water. */
    private static void stopped(Bridge bridge, MoveRule.Outcome out, ServerPlayer pilot, long now) {
        MoveRule.Verdict v = out.translated() ? MoveRule.Verdict.CLEAR : out.steered();
        if (v != bridge.lastStop && (v == MoveRule.Verdict.BLOCKED || v == MoveRule.Verdict.SHALLOW)
                && pilot != null && now - bridge.lastNotice >= NOTICE_COOLDOWN) {
            bridge.lastNotice = now;
            String key = v == MoveRule.Verdict.BLOCKED ? "neroships.notice.blocked" : "neroships.notice.shallow";
            ShipNotices.warn(pilot, Component.translatable(key), Component.translatable(key + ".body"));
        }
        bridge.lastStop = v;
    }

    /** The pilot panel, to every pilot. */
    private static void sendPanels(ShipStore store) {
        for (ShipRecord ship : store.ships()) {
            Optional<ServerPlayer> pilot = ShipPilots.pilotOf(ship.id());
            if (pilot.isEmpty() || ship.state() != ShipLifecycle.AFLOAT) {
                continue;
            }
            Bridge b = BRIDGES.get(ship.id());
            int anchor = ship.anchored() ? ShipPayloads.PilotHud.ANCHORED
                    : b != null && b.conn.anchoring() ? ShipPayloads.PilotHud.ANCHORING
                    : ShipPayloads.PilotHud.UNDER_WAY;
            ShipPose p = pose(ship);
            ShipNetwork.send(pilot.get(), new ShipPayloads.PilotHud(ship.id(),
                    b == null ? Throttle.STOP.ordinal() : b.conn.throttle().ordinal(), anchor,
                    (float) (speed(ship.id()) * 20.0), (float) Compass.bearing(ship.bow(), p.yaw())));
        }
    }

    /** Writes ship {@code shipId}'s live pose to its record and stops tracking its motion. */
    public static void settle(MinecraftServer server, int shipId) {
        Live live = LIVE.remove(shipId);
        if (live != null && live.unsaved) {
            write(ShipStore.get(server), shipId, live);
        }
    }

    /** Settles every ship (server stopping). */
    static void settleAll(MinecraftServer server) {
        for (Integer id : new ArrayList<>(LIVE.keySet())) {
            settle(server, id);
        }
    }

    /** Forgets all live motion and every bridge without writing them. */
    static void clear() {
        LIVE.clear();
        BRIDGES.clear();
    }

    private static void write(ShipStore store, int shipId, Live live) {
        store.ship(shipId).ifPresent(r -> store.put(r.withPose(live.pose)));
        live.unsaved = false;
        live.sinceSave = 0;
    }

    /** The hull's blocks in ship space, read from the ship's plot. */
    private static MoveRule.Hull hullOf(ServerLevel level, ShipRecord ship) {
        List<Cell> cells = new ArrayList<>();
        Cell o = ship.plotOrigin();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = 0; y < ship.size().y(); y++) {
            for (int x = 0; x < ship.size().x(); x++) {
                for (int z = 0; z < ship.size().z(); z++) {
                    if (!level.getBlockState(cursor.set(o.x() + x, o.y() + y, o.z() + z)).isAir()) {
                        cells.add(new Cell(x, y, z));
                    }
                }
            }
        }
        return MoveRule.Hull.of(cells);
    }

    /** Drops the live motion and bridges of ships that no longer exist. */
    static void prune(ShipStore store) {
        LIVE.keySet().removeIf(id -> store.ship(id).isEmpty());
        BRIDGES.keySet().removeIf(id -> store.ship(id).isEmpty());
    }
}
