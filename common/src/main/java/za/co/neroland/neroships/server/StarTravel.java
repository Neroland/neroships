package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import za.co.neroland.neroships.compat.nerospace.NerospaceCompat;
import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.entity.SeatEntity;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.progression.ShipDeeds;
import za.co.neroland.neroships.progression.ShipMilestones;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.deck.DeckGeometry;
import za.co.neroland.neroships.ship.motion.Flight;
import za.co.neroland.neroships.ship.pose.Box3;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;
import za.co.neroland.neroships.ship.star.StarChart;
import za.co.neroland.neroships.ship.star.StarRules;
import za.co.neroland.neroships.ship.star.StarWorld;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;
import za.co.neroland.neroships.ship.voyage.Stop;
import za.co.neroland.neroships.ship.voyage.Voyage;

/**
 * Journeys between worlds. The one at the helm picks a world on the Star Chart; from the top of the sky (or anywhere
 * in the void the stations float in) the ship gives everyone aboard ten seconds' warning, spends her Star Drives'
 * energy and moves, as one journalled transfer ({@link ShipTransfer#journey}), to the top of the other world's sky or
 * to a station's side, with everyone aboard. {@link StarRules} holds the numbers.
 *
 * <p>A journey under way is session memory with no player in it; where a ship has been is not kept.
 */
public final class StarTravel {

    /** Why a ship cannot set off now, or that she can. The ordinals are {@code HelmStars.state}. */
    public enum State {
        READY,
        /** Not in the air. */
        NOT_FLYING,
        /** Still has to climb ({@code HelmStars.value} blocks). */
        TOO_LOW,
        /** The Star Drives hold too little. */
        LOW_ENERGY,
        /** Counting down ({@code HelmStars.value} seconds) or on the way. */
        LEAVING
    }

    private static final class Trip {
        final StarWorld to;
        int left = StarRules.COUNTDOWN;
        int waited;
        boolean leaving;

        Trip(StarWorld to) {
            this.to = to;
        }
    }

    private static final Map<Integer, Trip> TRIPS = new HashMap<>();
    /** How often the far side's chunk ticket is renewed; it lapses by itself after 300 ticks. */
    private static final int TICKET_EVERY = 40;
    /** How far from a station's middle a berth still belongs to it. */
    private static final int STATION_REACH = 512;

    private StarTravel() {
    }

    // ---- the helm ---------------------------------------------------------------------------------------------

    /** Whether {@code ship} has a Star Drive aboard, so her helm has a Star Chart. */
    public static boolean fitted(ShipRecord ship) {
        ShipBuoyancy.State buoy = ShipBuoyancy.known(ship.id());
        return buoy != null && !buoy.stars().isEmpty();
    }

    /** What one journey costs the ship {@code buoy} describes. */
    static long cost(ShipBuoyancy.State buoy) {
        return StarRules.cost(buoy.tonnes(), NeroShipsConfig.starEnergyPerTonne());
    }

    /**
     * Where {@code pilot} may take {@code ship}: home to the Overworld, the worlds Nerospace knows them to have
     * reached and the stations they own; never the world she is in.
     */
    public static List<StarWorld> destinations(ServerPlayer pilot, ShipRecord ship) {
        List<StarWorld> all = places(pilot);
        all.removeIf(w -> liesAt(ship, w));
        return all;
    }

    /** Everywhere {@code pilot} may take a ship, wherever she is now. */
    private static List<StarWorld> places(ServerPlayer pilot) {
        String home = Level.OVERWORLD.identifier().toString();
        List<StarWorld> all = new ArrayList<>();
        all.add(new StarWorld(home, home, worldName(home), false, false, Optional.empty()));
        all.addAll(NerospaceCompat.destinations(pilot, NeroShipsConfig.starVisitedOnly()));
        return all;
    }

    private static boolean liesAt(ShipRecord ship, StarWorld world) {
        return world.dimension().equals(ship.dimension())
                && world.station().map(s -> beside(s, ShipSailing.pose(ship), reach(ship))).orElse(true);
    }

    /** What the world {@code dimension} is called, a lang key. */
    static String worldName(String dimension) {
        if (dimension.equals(Level.OVERWORLD.identifier().toString())) {
            return "neroships.star.overworld";
        }
        if (dimension.equals(Level.NETHER.identifier().toString())) {
            return "neroships.star.nether";
        }
        if (dimension.equals(Level.END.identifier().toString())) {
            return "neroships.star.end";
        }
        String known = NerospaceCompat.worldName(dimension);
        return known.isEmpty() ? "neroships.star.elsewhere" : known;
    }

    /**
     * Where {@code stop} is on the chart: its world, or in the void the stations float in the one of {@code places}
     * it belongs to.
     */
    private static String place(Stop stop, List<StarWorld> places) {
        if (!NerospaceCompat.isVoid(stop.dimension())) {
            return stop.dimension();
        }
        return places.stream().filter(w -> w.station().isPresent() && stationDistance(stop, w) <= STATION_REACH)
                .min(Comparator.comparingDouble(w -> stationDistance(stop, w))).map(StarChart::place)
                .orElse(stop.dimension());
    }

    private static double stationDistance(Stop stop, StarWorld station) {
        return stop.distance(station.station().get().x(), station.station().get().z());
    }

    /** The berth {@code ship} makes for when she comes out at {@code to}: her next stop, when it is there. */
    private static Optional<Stop> berthAt(MinecraftServer server, ShipRecord ship, StarWorld to) {
        return ShipStore.get(server).voyage(ship.id()).target().filter(stop -> to.dimension().equals(stop.dimension())
                && (to.station().isEmpty() || stationDistance(stop, to) <= STATION_REACH));
    }

    /** Whether a ship at {@code at} already lies beside the station at {@code middle}. */
    private static boolean beside(Point3 middle, ShipPose at, double reach) {
        double room = StarRules.BERTHING + reach + 64;
        return Math.abs(middle.x() - at.x()) < room && Math.abs(middle.z() - at.z()) < room;
    }

    /** An order from the helm screen's Star Chart: set off for the world {@code key}, or call it off. */
    public static ShipHelm.Outcome edit(ServerPlayer player, ShipRecord ship, int op, String key) {
        if (!ShipAccess.mayPilot(player, ship)) {
            return ShipHelm.Outcome.no("neroships.refuse.pilot");
        }
        if (op == ShipPayloads.HelmEdit.STAR_STAY) {
            Trip trip = TRIPS.get(ship.id());
            if (trip == null || trip.leaving) {
                return ShipHelm.Outcome.no("neroships.helm.stars.status.nothing");
            }
            callOff(player.level().getServer(), ship, trip, "neroships.notice.star_stay");
            return ShipHelm.Outcome.ok("neroships.helm.stars.status.stay");
        }
        StarWorld to = destinations(player, ship).stream().filter(w -> w.key().equals(key)).findFirst().orElse(null);
        if (to == null) {
            return ShipHelm.Outcome.no("neroships.helm.stars.status.unknown");
        }
        return depart(player.level().getServer(), ship, to);
    }

    /** Starts the countdown to {@code to}, unless something stands in the way. */
    public static ShipHelm.Outcome depart(MinecraftServer server, ShipRecord ship, StarWorld to) {
        ServerLevel level = ShipTransfer.levelOf(server, ship.dimension());
        State state = level == null ? State.NOT_FLYING : state(level, ship);
        if (state != State.READY) {
            return ShipHelm.Outcome.no(stateKey(state));
        }
        if (ShipTransfer.levelOf(server, to.dimension()) == null) {
            return ShipHelm.Outcome.no("neroships.helm.stars.status.unknown");
        }
        TRIPS.put(ship.id(), new Trip(to));
        for (ServerPlayer p : ShipBuoyancy.aboard(level, ship.id())) {
            ShipNotices.info(p, Component.translatable("neroships.notice.star_leaving", name(to)),
                    Component.translatable(to.airless() ? "neroships.notice.star_leaving.suit"
                            : "neroships.notice.star_leaving.body"));
        }
        sound(level, ShipSailing.pose(ship), 0.6F);
        return ShipHelm.Outcome.ok("neroships.helm.stars.status.leaving", name(to));
    }

    private static String stateKey(State state) {
        return switch (state) {
            case NOT_FLYING -> "neroships.helm.stars.state.not_flying";
            case TOO_LOW -> "neroships.helm.stars.status.too_low";
            case LOW_ENERGY -> "neroships.helm.stars.state.low_energy";
            case READY, LEAVING -> "neroships.helm.stars.status.busy";
        };
    }

    static Component name(StarWorld world) {
        return world.literal() ? Component.literal(world.name()) : Component.translatable(world.name());
    }

    /** Whether {@code ship} could set off now. */
    static State state(ServerLevel level, ShipRecord ship) {
        if (TRIPS.containsKey(ship.id())) {
            return State.LEAVING;
        }
        return obstacle(level, ship);
    }

    private static State obstacle(ServerLevel level, ShipRecord ship) {
        ShipBuoyancy.State buoy = ShipBuoyancy.known(ship.id());
        if (buoy == null || buoy.hull() == null || buoy.stars().isEmpty()
                || ShipStore.get(level.getServer()).phase(ship.id()) != Flight.Phase.AIRBORNE) {
            return State.NOT_FLYING;
        }
        if (climb(ship, buoy) > 0) {
            return State.TOO_LOW;
        }
        return LiftDrives.stored(level, buoy.stars()) < cost(buoy) ? State.LOW_ENERGY : State.READY;
    }

    /** How far {@code ship} still climbs before she can leave this world; {@code -1} without a Star Drive aboard. */
    static int climb(ShipRecord ship) {
        ShipBuoyancy.State buoy = ShipBuoyancy.known(ship.id());
        return buoy == null || buoy.hull() == null || buoy.stars().isEmpty() ? -1 : climb(ship, buoy);
    }

    private static int climb(ShipRecord ship, ShipBuoyancy.State buoy) {
        return StarRules.climb(ShipFlight.bottom(ship, buoy, ShipSailing.pose(ship)),
                NeroShipsConfig.airshipCeiling(), NerospaceCompat.isVoid(ship.dimension()));
    }

    /**
     * {@code ship}'s Star Chart for {@code viewer}'s helm screen {@code containerId}; {@code front} when it was opened
     * from a Chart Table.
     */
    public static ShipPayloads.HelmStars view(ServerPlayer viewer, ShipRecord ship, int containerId, boolean front) {
        ServerLevel level = viewer.level().getServer().getLevel(viewer.level().dimension());
        ShipBuoyancy.State buoy = ShipBuoyancy.known(ship.id());
        if (level == null || buoy == null) {
            return new ShipPayloads.HelmStars(containerId, 0, 0, 0, 0, "", false, front, List.of());
        }
        State state = state(level, ship);
        Trip trip = TRIPS.get(ship.id());
        long room = (long) buoy.stars().size()
                * za.co.neroland.neroships.block.StarDriveBlockEntity.CAPACITY;
        int value = switch (state) {
            case TOO_LOW -> climb(ship, buoy);
            case LEAVING -> Math.max(0, (trip.left + 19) / 20);
            default -> 0;
        };
        return new ShipPayloads.HelmStars(containerId, state.ordinal(), value,
                LiftDrives.share(LiftDrives.stored(level, buoy.stars()), room), LiftDrives.share(cost(buoy), room),
                trip == null ? "" : trip.to.name(), trip != null && trip.to.literal(), front, chart(viewer, ship));
    }

    /** The sky as {@code viewer} may see it, with where {@code ship} is, where they may take her and her route. */
    static List<StarChart.Body> chart(ServerPlayer viewer, ShipRecord ship) {
        List<StarWorld> places = places(viewer);
        Voyage voyage = ShipStore.get(viewer.level().getServer()).voyage(ship.id());
        Map<String, Integer> stops = new HashMap<>();
        voyage.stops().forEach(stop -> stops.merge(place(stop, places), 1, Integer::sum));
        String here = places.stream().filter(w -> liesAt(ship, w)).findFirst().map(StarChart::place)
                .orElse(ship.dimension());
        return StarChart.build(NerospaceCompat.sky(viewer), places, Level.OVERWORLD.identifier().toString(),
                new StarChart.Ship(here, worldName(ship.dimension()), NerospaceCompat.stationVoid(), stops,
                        voyage.target().map(stop -> place(stop, places)).orElse("")));
    }

    // ---- under way --------------------------------------------------------------------------------------------

    /** Each server tick: every countdown, and the departures that are due. */
    static void tick(MinecraftServer server) {
        if (TRIPS.isEmpty()) {
            return;
        }
        ShipStore store = ShipStore.get(server);
        for (Map.Entry<Integer, Trip> e : new ArrayList<>(TRIPS.entrySet())) {
            Trip trip = e.getValue();
            if (trip.leaving) {
                continue;
            }
            ShipRecord ship = store.ship(e.getKey()).filter(r -> r.state() == ShipLifecycle.AFLOAT).orElse(null);
            ServerLevel level = ship == null ? null : ShipTransfer.levelOf(server, ship.dimension());
            ServerLevel target = ShipTransfer.levelOf(server, trip.to.dimension());
            if (level == null || target == null) {
                TRIPS.remove(e.getKey());
                continue;
            }
            if (obstacle(level, ship) != State.READY) {
                callOff(server, ship, trip, "neroships.notice.star_off");
                continue;
            }
            if ((trip.left + trip.waited) % TICKET_EVERY == 0) {
                load(target, first(target, ship, trip.to), StarRules.chunkRadius(reach(ship)));
            }
            if (trip.left > 0) {
                trip.left--;
                continue;
            }
            ShipPose arrival = ShipTransfer.busy(server) ? null : room(store, target, ship, trip.to);
            if (arrival != null) {
                trip.leaving = true;
                go(server, ship, trip, target, arrival, ShipTransfer.StopAt.NONE, null);
            } else if (++trip.waited > StarRules.ARRIVAL_WAIT) {
                callOff(server, ship, trip, "neroships.notice.star_no_room");
            }
        }
    }

    private static void callOff(MinecraftServer server, ShipRecord ship, Trip trip, String key) {
        TRIPS.remove(ship.id(), trip);
        ServerLevel level = ShipTransfer.levelOf(server, ship.dimension());
        if (level != null) {
            ShipBuoyancy.tellAboard(level, ship.id(), key);
        }
    }

    /**
     * Takes {@code ship} to {@code arrival} in {@code target} now, with everyone aboard. {@code stop} leaves the
     * transfer half done, as a crash would (tests).
     */
    public static ShipTransfer.Result go(MinecraftServer server, ShipRecord ship, StarWorld to, ServerLevel target,
            ShipPose arrival, ShipTransfer.StopAt stop, Consumer<ShipTransfer.Result> onDone) {
        Trip trip = new Trip(to);
        trip.left = 0;
        trip.leaving = true;
        TRIPS.put(ship.id(), trip);
        return go(server, ship, trip, target, arrival, stop, onDone);
    }

    private static ShipTransfer.Result go(MinecraftServer server, ShipRecord ship, Trip trip, ServerLevel target,
            ShipPose arrival, ShipTransfer.StopAt stop, Consumer<ShipTransfer.Result> onDone) {
        int id = ship.id();
        ServerLevel level = ShipTransfer.levelOf(server, ship.dimension());
        return ShipTransfer.journey(server, id, target, arrival, stop, new ShipTransfer.JourneyHooks() {
            @Override
            public boolean ready() {
                return level != null && TRIPS.get(id) == trip && prepare(server, level, id);
            }

            @Override
            public void arrived(ShipRecord from, ShipRecord at) {
                bring(server, level, target, from, at, trip.to);
            }
        }, result -> {
            TRIPS.remove(id, trip);
            if (!result.ok() && level != null) {
                ShipBuoyancy.tellAboard(level, id, "neroships.notice.star_off");
            }
            if (onDone != null) {
                onDone.accept(result);
            }
        });
    }

    /** The last look before the ship is recorded: the wheel let go, everyone on their feet, the energy spent. */
    private static boolean prepare(MinecraftServer server, ServerLevel level, int id) {
        ShipStore store = ShipStore.get(server);
        ShipRecord ship = store.ship(id).orElse(null);
        ShipBuoyancy.State buoy = ShipBuoyancy.known(id);
        if (ship == null || buoy == null || obstacle(level, ship) != State.READY) {
            return false;
        }
        ShipPilots.pilotOf(id).ifPresent(ShipPilots::release);
        ShipSailing.settle(server, id);
        store.ship(id).ifPresent(r -> store.put(r.withAnchored(true)));
        ship = store.ship(id).orElse(ship);
        BedSleep.wakeAboard(level, ship);
        SeatsAboard.getOff(level, ship);
        ShipCarry.seats(level, ship, ship.pose()).forEach(SeatEntity::ejectPassengers);
        LiftDrives.burn(level, buoy.stars(), cost(buoy));
        return true;
    }

    /** Brings everyone and everything standing aboard over to the ship at {@code at}, at the same place on her deck. */
    private static void bring(MinecraftServer server, ServerLevel level, ServerLevel target, ShipRecord from,
            ShipRecord at, StarWorld to) {
        ShipFlight.forget(from.id());
        double dx = at.pose().x() - from.pose().x();
        double dy = at.pose().y() - from.pose().y();
        double dz = at.pose().z() - from.pose().z();
        Box3 b = DeckGeometry.worldBounds(new ShipTransform(from.pose(), from.pivot()), from.size());
        List<ServerPlayer> people = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (p.isAlive() && !p.isSpectator() && p.getX() > b.minX() - 1 && p.getX() < b.maxX() + 1
                    && p.getZ() > b.minZ() - 1 && p.getZ() < b.maxZ() + 1 && p.getY() > b.minY() - 1
                    && p.getY() < b.maxY() + 4) {
                people.add(p);
            }
        }
        people.forEach(Entity::stopRiding);
        for (Entity e : ShipCarry.aboard(level, from, from.pose())) {
            move(e, target, dx, dy, dz);
        }
        for (ServerPlayer p : people) {
            move(p, target, dx, dy, dz);
            p.resetFallDistance();
            ShipNotices.good(p, Component.translatable("neroships.notice.star_arrived", name(to)),
                    Component.translatable(to.airless() ? "neroships.notice.star_arrived.suit"
                            : "neroships.notice.star_arrived.body"));
            ShipMilestones.record(server, p.getUUID(), ShipMilestones.FIRST_JOURNEY);
            ShipDeeds.report(server, p.getUUID(), ShipDeeds.STAR_JOURNEY);
        }
        if (!people.isEmpty()) {
            // The ship is saved at her new place: so are they, or a crash now would leave them behind in the sky.
            server.getPlayerList().saveAll();
        }
        sound(target, at.pose(), 1.0F);
    }

    private static void move(Entity e, ServerLevel target, double dx, double dy, double dz) {
        //? if >=1.21.2 {
        e.teleportTo(target, e.getX() + dx, e.getY() + dy, e.getZ() + dz, Set.of(), e.getYRot(), e.getXRot(), true);
        //?} else {
        /*e.teleportTo(target, e.getX() + dx, e.getY() + dy, e.getZ() + dz, Set.of(), e.getYRot(), e.getXRot());
        *///?}
    }

    // ---- finding room -----------------------------------------------------------------------------------------

    /** The farthest any part of {@code ship} lies from her helm, sideways. */
    static double reach(ShipRecord ship) {
        double x = Math.max(ship.pivot().x(), ship.size().x() - ship.pivot().x());
        double z = Math.max(ship.pivot().z(), ship.size().z() - ship.pivot().z());
        return Math.hypot(x, z);
    }

    private static List<ShipPose> choices(ServerLevel target, ShipRecord ship, StarWorld to) {
        ShipPose now = ShipSailing.pose(ship);
        Optional<Stop> berth = berthAt(target.getServer(), ship, to);
        double x = berth.map(stop -> stop.marker().x() + 0.5).orElse(now.x());
        double z = berth.map(stop -> stop.marker().z() + 0.5).orElse(now.z());
        if (to.station().isPresent()) {
            Point3 s = to.station().get();
            return StarRules.besideStation(s.x(), s.y(), s.z(), now.yaw(), reach(ship), berth.isPresent() ? x : s.x(),
                    berth.isPresent() ? z : s.z());
        }
        ShipBuoyancy.State buoy = ShipBuoyancy.known(ship.id());
        double keelToHelm = buoy == null || buoy.hull() == null ? ship.pivot().y()
                : ship.pivot().y() - buoy.hull().bottomY();
        double limit = Math.max(0, target.getWorldBorder().getSize() / 2 - reach(ship) - 16);
        return StarRules.overWorld(x, z, now.yaw(), NeroShipsConfig.airshipCeiling(), keelToHelm, limit);
    }

    private static ShipPose first(ServerLevel target, ShipRecord ship, StarWorld to) {
        if (to.station().isPresent()) {
            Point3 s = to.station().get();
            return new ShipPose(s.x(), s.y(), s.z(), 0);
        }
        return choices(target, ship, to).get(0);
    }

    /** The first choice where nothing is in her way, neither a block nor another ship; null while there is none. */
    public static ShipPose room(ShipStore store, ServerLevel target, ShipRecord ship, StarWorld to) {
        ShipBuoyancy.State buoy = ShipBuoyancy.known(ship.id());
        if (buoy == null || buoy.hull() == null) {
            return null;
        }
        for (ShipPose pose : choices(target, ship, to)) {
            boolean taken = store.ships().stream().anyMatch(other -> other.id() != ship.id()
                    && other.dimension().equals(to.dimension())
                    && StarRules.near(pose, reach(ship), ShipSailing.pose(other), reach(other)));
            if (!taken && ShipFlight.clear(target, ship, buoy, pose)) {
                return pose;
            }
        }
        return null;
    }

    /** Loads the far side for a while: a portal's own ticket, which lapses by itself and is never saved for good. */
    private static void load(ServerLevel target, ShipPose at, int radius) {
        BlockPos pos = BlockPos.containing(at.x(), at.y(), at.z());
        ChunkPos chunk = new ChunkPos(pos.getX() >> 4, pos.getZ() >> 4);
        //? if >=1.21.5 {
        target.getChunkSource().addTicketWithRadius(TicketType.PORTAL, chunk, radius);
        //?} else {
        /*target.getChunkSource().addRegionTicket(TicketType.PORTAL, chunk, radius, pos);
        *///?}
    }

    private static void sound(ServerLevel level, ShipPose at, float pitch) {
        level.playSound(null, at.x(), at.y(), at.z(), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, pitch);
    }

    static void clear() {
        TRIPS.clear();
    }
}
