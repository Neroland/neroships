package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.neroships.block.BerthMarkerBlockEntity;
import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.network.ShipNetwork;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.progression.ShipMilestones;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.berth.Berth;
import za.co.neroland.neroships.ship.berth.BerthState;
import za.co.neroland.neroships.ship.berth.Docking;
import za.co.neroland.neroships.ship.buoyancy.Handling;
import za.co.neroland.neroships.ship.combat.Helmsman;
import za.co.neroland.neroships.ship.motion.Compass;
import za.co.neroland.neroships.ship.motion.Conn;
import za.co.neroland.neroships.ship.motion.Flight;
import za.co.neroland.neroships.ship.motion.MoveRule;
import za.co.neroland.neroships.ship.motion.Steering;
import za.co.neroland.neroships.ship.motion.Throttle;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;
import za.co.neroland.neroships.ship.voyage.Stop;

/**
 * Moves ships. Each afloat ship has a bridge ({@link Conn}: the telegraph, the pilot's keys, the anchor). Each server
 * tick, a ship that is not at anchor and has somewhere to go gets one {@link Steering} step towards its telegraph speed
 * and one {@link MoveRule} test against the world (loaded chunks only), with its top speed, acceleration and turn rate
 * scaled by its weight ({@link Handling}) and the water it needs as deep as its draft plus {@code keelClearance}. Its
 * height eases towards the height at which it floats at its draft ({@link ShipBuoyancy#restY}), and it is presented
 * raised by its bob ({@link ShipBuoyancy#presented}); whatever rides it is carried by the step of its presented pose
 * ({@link ShipCarry}), so riders move exactly with the deck. A ship nobody pilots brakes and drops anchor once at
 * rest; while anchored its pose is locked and the wheel is ignored. The anchor is saved on the ship's record; the
 * telegraph is session memory.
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
        int sinceSave;
        boolean unsaved;

        Live(ShipPose pose) {
            this.pose = pose;
        }
    }

    private static final class Bridge {
        final Conn conn;
        long lastNotice = Long.MIN_VALUE / 2;
        MoveRule.Verdict lastStop = MoveRule.Verdict.CLEAR;
        /** The berth its pilot is guided to; null when none is near. Looked up every few ticks. */
        Berths.Approach approach;
        /** The telegraph has been off Stop since the ship last docked or was taken out of a berth. */
        boolean mayDock;
        /** The place it is being eased into; null when its pilot steers. */
        Berth.Place docking;
        /** The marker of the berth it is being eased into. */
        BerthMarkerBlockEntity dockingAt;
        /** Ticks the ship has not moved while docking. */
        int stuck;

        Bridge(boolean anchored) {
            this.conn = new Conn(anchored);
        }
    }

    private static final Map<Integer, Live> LIVE = new HashMap<>();
    /** Where each afloat ship was presented (its pose raised by its bob) last tick, to carry what rides it. */
    private static final Map<Integer, ShipPose> PRESENTED = new HashMap<>();
    /** When each ship with no known waterline was last searched for one. */
    private static final Map<Integer, Long> WATERLINE_SEARCH = new HashMap<>();
    /** Ticks a docking ship may stand still against something before its pilot is given the wheel back. */
    private static final int DOCK_PATIENCE = 40;
    /** Ships whose waterline has been found or checked this session. */
    private static final Set<Integer> WATERLINE_CHECKED = new HashSet<>();
    /** Ticks between two searches for the waterline of a ship that has none. */
    private static final int WATERLINE_RETRY = 100;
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

    /**
     * One tick of motion for every afloat ship: steering and the move test for a ship under way (its top speed, turn
     * rate and acceleration scaled by its mass, the water test at its draft), its height eased to float at its draft,
     * and whatever rides it carried by however its presented pose (its pose plus its bob) moved.
     */
    static void tick(MinecraftServer server) {
        ShipStore store = ShipStore.get(server);
        double baseTop = NeroShipsConfig.shipTopSpeed();
        double baseRate = NeroShipsConfig.shipTurnRate();
        int depth = NeroShipsConfig.minWaterDepth();
        double clearance = NeroShipsConfig.keelClearance();
        long now = server.getTickCount();
        for (ShipRecord ship : store.snapshot()) {
            if (ship.state() != ShipLifecycle.AFLOAT) {
                LIVE.remove(ship.id());
                BRIDGES.remove(ship.id());
                PRESENTED.remove(ship.id());
                continue;
            }
            ServerLevel level = ShipTransfer.levelOf(server, ship.dimension());
            if (level == null) {
                continue;
            }
            ShipBuoyancy.State buoy = ShipBuoyancy.of(level, ship);
            if (buoy == null) {
                // Its plot is still loading after a restart: it waits where it is.
                continue;
            }
            Flight.Phase phase = store.phase(ship.id());
            if (phase == Flight.Phase.WATER) {
                ship = findWaterline(store, level, ship, buoy, now);
                if (Double.isNaN(ship.waterline()) && !buoy.lifts().isEmpty()) {
                    // Launched on dry land: she lies on it until her drives lift her.
                    phase = Flight.Phase.LANDED;
                    store.setPhase(ship.id(), phase);
                }
            } else if (phase == Flight.Phase.LANDED && buoy.lifts().isEmpty()) {
                phase = Flight.Phase.WATER;
                store.setPhase(ship.id(), phase);
            }
            boolean airborne = phase == Flight.Phase.AIRBORNE;
            if (phase == Flight.Phase.WATER && buoy.sinking()) {
                // Going down or lying sunk: no steering, its telegraph to stop, its height down as it sinks.
                settle(server, ship.id());
                bridge(ship).conn.setThrottle(Throttle.STOP);
                ShipBuoyancy.sink(level, ship, buoy, pose(ship));
                floatAtDraft(store, ship, buoy);
                ship = store.ship(ship.id()).orElse(ship);
                carryRiders(level, ship);
                continue;
            }
            Handling.Scales scales = airborne ? Handling.scales(buoy.tonnes(), false) : buoy.scales();
            double top = baseTop * scales.speed() * ShipCombat.speedFactor(ship.id(), now)
                    * Pirates.pace(ship.id());
            double rate = baseRate * scales.turn() * Pirates.pace(ship.id());
            MoveRule.Water water = airborne ? new MoveRule.Water(0, 0)
                    : Double.isNaN(ship.waterline()) ? MoveRule.Water.ofDepth(depth)
                    : new MoveRule.Water(buoy.shownDraft(),
                            depth == 0 ? 0 : Math.max(depth, buoy.shownDraft() + clearance));
            Bridge bridge = bridge(ship);
            Conn conn = bridge.conn;
            Optional<ServerPlayer> pilot = ShipPilots.pilotOf(ship.id());
            int lift = 0;
            if (pilot.isPresent()) {
                int flags = ShipPilots.flagsFor(ship.id());
                if (airborne || !buoy.lifts().isEmpty()) {
                    // With drives aboard, jump and sprint are her height; the telegraph alone stops her.
                    lift = flags & (Steering.STOP | Steering.DESCEND);
                    flags &= ~(Steering.STOP | Steering.DESCEND);
                }
                if (phase == Flight.Phase.LANDED) {
                    flags = 0;
                    conn.setThrottle(Throttle.STOP);
                }
                boolean held = conn.input(flags) == Conn.Effect.IGNORED_ANCHORED
                        || lift != 0 && (conn.anchored() || conn.anchoring());
                if (held
                        && now - bridge.lastNotice >= NOTICE_COOLDOWN) {
                    bridge.lastNotice = now;
                    ShipNotices.info(pilot.get(), Component.translatable("neroships.notice.at_anchor"),
                            Component.translatable("neroships.notice.at_anchor.body"));
                }
            } else if (!conn.anchored() && !conn.anchoring()) {
                Helmsman.Order order = Pirates.steer(ship.id());
                if (order == null) {
                    conn.release();
                } else {
                    conn.setThrottle(order.throttle());
                    conn.input(order.turn());
                }
            }
            if (now % HUD_INTERVAL == 0) {
                bridge.approach = pilot.isEmpty() || phase == Flight.Phase.LANDED ? null
                        : Berths.nearest(level, store, ship, pose(ship), buoy, water, speed(ship.id()));
            }
            if (lift != 0) {
                bridge.mayDock = true;
            }
            boolean free = phase == Flight.Phase.WATER || airborne && lift == 0 && ShipFlight.steady(ship.id());
            if (!free) {
                bridge.docking = null;
            }
            if (!free || !dock(server, store, level, ship, bridge, pilot.orElse(null), buoy, water, now)) {
                sail(server, store, level, ship, bridge, pilot, buoy, top, rate, scales.accel(), water, now);
            }
            ship = store.ship(ship.id()).orElse(ship);
            if (airborne || !buoy.lifts().isEmpty()) {
                ShipFlight.tick(store, level, ship, buoy, lift, conn.anchored() || conn.anchoring(),
                        pilot.orElse(null), now);
                ship = store.ship(ship.id()).orElse(ship);
            }
            haul(store, level, ship, buoy, water, now);
            floatAtDraft(store, ship, buoy);
            ship = store.ship(ship.id()).orElse(ship);
            carryRiders(level, ship);
        }
        if (now % HUD_INTERVAL == 0) {
            sendPanels(store);
        }
    }

    /**
     * Eases a ship into its berth, one tick at a time. It starts once a pilot who has sailed puts the telegraph to Stop
     * close to a free berth, nearly square to it, and the ship has slowed (an airship hovers, near a tower berth's height);
     * the pilot takes over again by touching the telegraph, a turn key or, in the air, climb or descend. Every step passes the same move test as steering. Returns whether the ship is docking.
     */
    private static boolean dock(MinecraftServer server, ShipStore store, ServerLevel level, ShipRecord ship,
            Bridge bridge, ServerPlayer pilot, ShipBuoyancy.State buoy, MoveRule.Water water, long now) {
        Conn conn = bridge.conn;
        boolean steering = conn.throttle() != Throttle.STOP
                || (conn.steeringFlags() & (Steering.LEFT | Steering.RIGHT)) != 0;
        if (conn.throttle() != Throttle.STOP) {
            bridge.mayDock = true;
        }
        if (pilot == null || steering || conn.anchored() || conn.anchoring()) {
            bridge.docking = null;
            return false;
        }
        if (bridge.docking == null) {
            Berths.Approach a = bridge.approach;
            if (!bridge.mayDock || a == null || a.place() == null || a.marker().isRemoved()
                    || a.place().tower() != ShipFlight.airborne(store, ship.id()) || !a.state().free()
                    || !Docking.offsets(pose(ship), ship.bow(), a.place()).inReach(speed(ship.id()))) {
                return false;
            }
            bridge.mayDock = false;
            bridge.docking = a.place();
            bridge.dockingAt = a.marker();
            bridge.stuck = 0;
        }
        Live live = LIVE.computeIfAbsent(ship.id(), k -> new Live(ship.pose()));
        live.state = Steering.State.REST;
        MoveRule.Outcome out = MoveRule.resolve(buoy.hull(), ship.pivot(), live.pose,
                Docking.next(live.pose, bridge.docking), water, new LevelMoveProbe(level),
                ShipContact.around(level, ship, buoy, live.pose));
        if (out.kind() == MoveRule.Kind.NONE) {
            bridge.stuck++;
        } else {
            bridge.stuck = 0;
            live.pose = out.pose();
            live.unsaved = true;
        }
        if (Docking.offsets(live.pose, ship.bow(), bridge.docking).arrived()) {
            bridge.docking = null;
            settle(server, ship.id());
            conn.anchor();
            conn.settle(Steering.State.REST);
            store.ship(ship.id()).ifPresent(r -> store.put(r.withAnchored(true)));
            Optional<Stop> next = Voyages.arrived(server, ship, bridge.dockingAt, pilot);
            Stop here = Voyages.stop(ship.dimension(), bridge.dockingAt);
            Ferries.arrived(server, ship, here);
            String berth = bridge.dockingAt.name();
            ShipNotices.good(pilot, Component.translatable("neroships.notice.docked"),
                    next.isPresent() ? Component.translatable("neroships.notice.docked.next",
                            Voyages.title(next.get()))
                            : berth.isEmpty() ? Component.translatable("neroships.notice.docked.body")
                            : Component.literal(berth));
            store.ship(ship.id()).ifPresent(r -> Voyages.handleCargo(server, r, pilot));
            store.ship(ship.id()).ifPresent(r -> ShipFreight.docked(server, r, here));
            ShipMilestones.record(server, pilot.getUUID(), ShipMilestones.FIRST_DOCKING);
        } else if (bridge.stuck > DOCK_PATIENCE) {
            bridge.docking = null;
            settle(server, ship.id());
            ShipNotices.warn(pilot, Component.translatable("neroships.notice.dock_blocked"),
                    Component.translatable("neroships.notice.dock_blocked.body"));
        } else if (++live.sinceSave >= SAVE_INTERVAL && live.unsaved) {
            write(store, ship.id(), live);
        }
        return true;
    }

    /** Whether ship {@code shipId} is being eased into a berth. */
    public static boolean docking(int shipId) {
        Bridge b = BRIDGES.get(shipId);
        return b != null && b.docking != null;
    }

    /** Steering and the move test for one ship (nothing when it lies still at anchor or has nowhere to go). */
    private static void sail(MinecraftServer server, ShipStore store, ServerLevel level, ShipRecord ship,
            Bridge bridge, Optional<ServerPlayer> pilot, ShipBuoyancy.State buoy, double top, double rate,
            double accel, MoveRule.Water water, long now) {
        Conn conn = bridge.conn;
        Live live = LIVE.get(ship.id());
        if (live == null) {
            if (conn.anchored() || conn.anchoring()) {
                conn.settle(Steering.State.REST);
                if (!ship.anchored()) {
                    store.put(ship.withAnchored(true));
                    pilot.ifPresent(p -> ShipNotices.good(p, Component.translatable("neroships.notice.anchored"),
                            Component.translatable("neroships.notice.anchored.body")));
                }
                return;
            }
            boolean turning = (conn.steeringFlags() & (Steering.LEFT | Steering.RIGHT)) != 0;
            if (conn.targetSpeed(top) == 0 && !turning) {
                return;
            }
            if (ship.anchored()) {
                store.put(ship.withAnchored(false));
            }
            live = new Live(ship.pose());
            LIVE.put(ship.id(), live);
        }
        live.state = conn.step(live.state, top, rate, accel);
        if (!live.state.atRest()) {
            ShipPose desired = Steering.advance(live.pose, ship.bow().stepX(), ship.bow().stepZ(), live.state);
            MoveRule.Outcome out = MoveRule.resolve(buoy.hull(), ship.pivot(), live.pose, desired, water,
                    new LevelMoveProbe(level), ShipContact.around(level, ship, buoy, live.pose));
            if (!out.translated()) {
                live.state = live.state.withSpeed(0);
            }
            if (!out.rotated()) {
                live.state = live.state.withTurn(0);
            }
            if (out.kind() != MoveRule.Kind.NONE) {
                live.pose = out.pose();
                live.unsaved = true;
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

    /** How far below the water found under the ship a kept waterline may be before it is raised, in blocks. */
    private static final double WATERLINE_SLACK = 0.25;

    /**
     * A ship with no known waterline (launched before it was kept) looks for one now and then. A kept waterline is
     * checked once a session against the water under the ship: ships with overhanging sides used to keep one too low.
     * It is only ever raised: just after a launch the water has not yet filled the place the hull stood in.
     */
    private static ShipRecord findWaterline(ShipStore store, ServerLevel level, ShipRecord ship,
            ShipBuoyancy.State buoy, long now) {
        boolean known = !Double.isNaN(ship.waterline());
        if (known && (WATERLINE_CHECKED.contains(ship.id()) || !PRESENTED.containsKey(ship.id()))) {
            return ship;
        }
        Long last = WATERLINE_SEARCH.get(ship.id());
        if (last != null && now - last < WATERLINE_RETRY) {
            return ship;
        }
        WATERLINE_SEARCH.put(ship.id(), now);
        double found = ShipBuoyancy.waterlineUnder(level, ship.withPose(pose(ship)), buoy);
        if (Double.isNaN(found)) {
            return ship;
        }
        WATERLINE_SEARCH.remove(ship.id());
        WATERLINE_CHECKED.add(ship.id());
        if (known && found <= ship.waterline() + WATERLINE_SLACK) {
            return ship;
        }
        ShipRecord next = ship.withWaterline(found);
        store.put(next);
        return next;
    }

    /** Eases the ship's height so it floats at its shown draft (its waterline on the water's surface). */
    private static void floatAtDraft(ShipStore store, ShipRecord ship, ShipBuoyancy.State buoy) {
        double rest = ShipBuoyancy.restY(ship, buoy);
        ShipPose now = pose(ship);
        if (Double.isNaN(rest) || Math.abs(now.y() - rest) < 1.0e-6) {
            return;
        }
        moveTo(store, ship, new ShipPose(now.x(), rest, now.z(), now.yaw()));
    }

    /** Puts an airship straight into a tower berth, at anchor (the gallery's airship); nothing when it does not fit. */
    public static void dockAt(MinecraftServer server, int shipId, Berth berth) {
        ShipStore store = ShipStore.get(server);
        store.ship(shipId).ifPresent(ship -> {
            Berth.Place place = berth.place(ship.size(), ship.helm(), ship.bow());
            if (place == null || !place.tower()) {
                return;
            }
            store.put(ship.withWaterline(Double.NaN).withAnchored(true));
            store.setPhase(shipId, Flight.Phase.AIRBORNE);
            moveTo(store, ship, new ShipPose(place.x(), place.y(), place.z(), place.turns() * 90.0));
        });
    }

    /** Puts {@code ship} at {@code next}: its live pose while it is under way, else its record. */
    static void moveTo(ShipStore store, ShipRecord ship, ShipPose next) {
        Live live = LIVE.get(ship.id());
        if (live != null) {
            live.pose = next;
            live.unsaved = true;
        } else {
            store.ship(ship.id()).ifPresent(r -> store.put(r.withPose(next)));
        }
    }

    /** Carries whatever rides a ship by however its presented pose moved since last tick. */
    private static void carryRiders(ServerLevel level, ShipRecord ship) {
        ShipPose presented = ShipBuoyancy.presented(ship, pose(ship), level.getGameTime());
        ShipPose before = PRESENTED.put(ship.id(), presented);
        if (before != null && !same(before, presented)) {
            ShipCarry.carry(level, ship, before, presented);
        }
    }

    /** Where ship {@code ship} is drawn and stood on now: its pose raised by its bob. */
    public static ShipPose presented(ShipRecord ship, long gameTime) {
        return ShipBuoyancy.presented(ship, pose(ship), gameTime);
    }

    private static boolean same(ShipPose a, ShipPose b) {
        return a.x() == b.x() && a.y() == b.y() && a.z() == b.z() && a.yaw() == b.yaw();
    }

    /** Tells the pilot once when the ship stops against the shore or in shallow water. */
    private static void stopped(Bridge bridge, MoveRule.Outcome out, ServerPlayer pilot, long now) {
        MoveRule.Verdict v = out.translated() ? MoveRule.Verdict.CLEAR : out.steered();
        if (v != bridge.lastStop && (v == MoveRule.Verdict.BLOCKED || v == MoveRule.Verdict.SHALLOW
                || v == MoveRule.Verdict.SHIP)
                && pilot != null && now - bridge.lastNotice >= NOTICE_COOLDOWN) {
            bridge.lastNotice = now;
            String key = v == MoveRule.Verdict.SHIP ? "neroships.notice.ship_ahead"
                    : v == MoveRule.Verdict.BLOCKED ? "neroships.notice.blocked" : "neroships.notice.shallow";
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
                    (float) (speed(ship.id()) * 20.0), (float) Compass.bearing(ship.bow(), p.yaw()),
                    Voyages.course(store, ship, b == null || b.approach == null ? null : b.approach.marker()),
                    ShipFlight.panel(store, (ServerLevel) pilot.get().level(), ship),
                    Guns.panel((ServerLevel) pilot.get().level(), ship)));
            if (b != null && b.approach != null) {
                Berths.sendGuide(pilot.get(), ship, b.docking == null ? b.approach
                        : new Berths.Approach(b.approach.marker(), b.approach.berth(), b.docking, BerthState.DOCKING,
                                Docking.offsets(p, ship.bow(), b.docking)));
            }
        }
    }

    /** Draws a ship at the end of a grapple line toward the other; a ship at anchor holds her ground. */
    private static void haul(ShipStore store, ServerLevel level, ShipRecord ship, ShipBuoyancy.State buoy,
            MoveRule.Water water, long now) {
        Point3 pull = Grapples.pull(level, ship, now);
        if (pull == null || ship.anchored()) {
            return;
        }
        ShipPose at = pose(ship);
        MoveRule.Outcome out = MoveRule.resolve(buoy.hull(), ship.pivot(), at,
                new ShipPose(at.x() + pull.x(), at.y(), at.z() + pull.z(), at.yaw()), water,
                new LevelMoveProbe(level), ShipContact.around(level, ship, buoy, at));
        if (out.kind() != MoveRule.Kind.NONE) {
            moveTo(store, ship, out.pose());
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
        PRESENTED.clear();
        WATERLINE_SEARCH.clear();
        WATERLINE_CHECKED.clear();
        ShipFlight.clear();
    }

    private static void write(ShipStore store, int shipId, Live live) {
        store.ship(shipId).ifPresent(r -> store.put(r.withPose(live.pose)));
        live.unsaved = false;
        live.sinceSave = 0;
    }

    /** Drops the live motion and bridges of ships that no longer exist. */
    static void prune(ShipStore store) {
        LIVE.keySet().removeIf(id -> store.ship(id).isEmpty());
        BRIDGES.keySet().removeIf(id -> store.ship(id).isEmpty());
        PRESENTED.keySet().removeIf(id -> store.ship(id).isEmpty());
        WATERLINE_SEARCH.keySet().removeIf(id -> store.ship(id).isEmpty());
        WATERLINE_CHECKED.removeIf(id -> store.ship(id).isEmpty());
        ShipFlight.prune(store);
    }
}
