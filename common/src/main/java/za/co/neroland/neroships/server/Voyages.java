package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.neroships.block.BerthMarkerBlockEntity;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.progression.ShipDeeds;
import za.co.neroland.neroships.progression.ShipMilestones;
import za.co.neroland.neroships.ship.ShipBlocks;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.crew.Role;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;
import za.co.neroland.neroships.ship.voyage.CargoOrder;
import za.co.neroland.neroships.ship.voyage.Stop;
import za.co.neroland.neroships.ship.voyage.Voyage;

/**
 * A ship's home berth and route, on the server: the helm screen's Route page changes it, the pilot panel points at its
 * next stop, and docking there moves the course on. A berth is saved only while the ship lies in it, so a route is made
 * of places she has been. Who may change it is {@link ShipAccess#mayPilot}; only the ship's own people see it. Names
 * and positions of berths are never logged.
 */
public final class Voyages {

    private Voyages() {
    }

    // ---- the helm screen ---------------------------------------------------------------------------------------

    /** One change asked for on the Route page ({@code ShipPayloads.HelmEdit}); the caller has checked the menu. */
    public static ShipHelm.Outcome edit(ServerPlayer player, ShipRecord ship, int op, int index) {
        if (!ShipAccess.mayPilot(player, ship)) {
            return ShipHelm.Outcome.no("neroships.refuse.route");
        }
        MinecraftServer server = player.level().getServer();
        ShipStore store = ShipStore.get(server);
        Voyage voyage = store.voyage(ship.id());
        switch (op) {
            case ShipPayloads.HelmEdit.SET_HOME, ShipPayloads.HelmEdit.ADD_STOP -> {
                Optional<Stop> here = lyingAt(server, ship);
                if (here.isEmpty()) {
                    return ShipHelm.Outcome.no("neroships.helm.route.status.not_docked");
                }
                if (op == ShipPayloads.HelmEdit.SET_HOME) {
                    store.setVoyage(ship.id(), voyage.withHome(here));
                    return ShipHelm.Outcome.ok("neroships.helm.route.status.home_set");
                }
                if (voyage.indexOf(here.get()) != Voyage.NONE) {
                    return ShipHelm.Outcome.no("neroships.helm.route.status.already");
                }
                if (voyage.full()) {
                    return ShipHelm.Outcome.no("neroships.helm.route.status.full", Voyage.MAX_STOPS);
                }
                store.setVoyage(ship.id(), voyage.with(here.get()));
                return ShipHelm.Outcome.ok("neroships.helm.route.status.added");
            }
            case ShipPayloads.HelmEdit.REMOVE_STOP -> {
                store.setVoyage(ship.id(), index == Voyage.HOME ? voyage.withHome(Optional.empty())
                        : voyage.without(index));
                return ShipHelm.Outcome.ok("neroships.helm.route.status.removed");
            }
            case ShipPayloads.HelmEdit.SET_COURSE -> {
                Voyage next = voyage.headingFor(index);
                if (next.target().isEmpty()) {
                    store.setVoyage(ship.id(), next);
                    return ShipHelm.Outcome.ok("neroships.helm.route.status.course_cleared");
                }
                if (lyingAt(server, ship).filter(next.target().get()::sameBerth).isPresent()) {
                    return ShipHelm.Outcome.no("neroships.helm.route.status.here");
                }
                store.setVoyage(ship.id(), next);
                return ShipHelm.Outcome.ok("neroships.helm.route.status.course_set", title(next.target().get()));
            }
            case ShipPayloads.HelmEdit.STOP_CARGO -> {
                Stop at = voyage.at(index).orElse(null);
                if (at == null) {
                    return new ShipHelm.Outcome(false, Component.empty());
                }
                CargoOrder order = at.cargo().next();
                Voyage next = voyage.withCargo(index, order);
                store.setVoyage(ship.id(), next);
                if (lyingAt(server, ship).filter(at::sameBerth).isPresent()) {
                    handleCargo(server, ship, player);
                }
                return ShipHelm.Outcome.ok("neroships.helm.route.status.cargo_" + order.id());
            }
            default -> {
                return new ShipHelm.Outcome(false, Component.empty());
            }
        }
    }

    /** Whether {@code viewer} may see {@code ship}'s route: its own people, operators, and anyone on an unowned ship. */
    public static boolean maySee(ServerPlayer viewer, ShipRecord ship) {
        return ShipAccess.role(viewer, ship) != Role.NONE || ShipAccess.mayPilot(viewer, ship);
    }

    /** {@code ship}'s route as the helm screen {@code containerId} shows it: distances and bearings, no positions. */
    public static ShipPayloads.HelmRoute view(MinecraftServer server, ShipRecord ship, int containerId) {
        Voyage voyage = ShipStore.get(server).voyage(ship.id());
        List<ShipPayloads.RouteStop> stops = new ArrayList<>();
        for (Stop s : voyage.stops()) {
            stops.add(view(server, ship, s));
        }
        Optional<Stop> here = lyingAt(server, ship);
        return new ShipPayloads.HelmRoute(containerId, here.isPresent(), here.map(Stop::name).orElse(""),
                voyage.course(), voyage.home().map(h -> view(server, ship, h)), stops,
                ShipFreight.aboard(server, ship.id()));
    }

    private static ShipPayloads.RouteStop view(MinecraftServer server, ShipRecord ship, Stop stop) {
        ShipPose at = ShipSailing.pose(ship);
        boolean near = stop.dimension().equals(ship.dimension());
        return new ShipPayloads.RouteStop(stop.name(), near ? (float) stop.distance(at.x(), at.z()) : 0f,
                near ? (float) stop.bearing(at.x(), at.z()) : 0f,
                near ? "" : StarTravel.worldName(stop.dimension()), gone(server, stop), stop.cargo());
    }

    /** Whether the stop's place is loaded and no Berth Marker stands there any more. Never loads a chunk. */
    static boolean gone(MinecraftServer server, Stop stop) {
        ServerLevel level = ShipTransfer.levelOf(server, stop.dimension());
        BlockPos pos = new BlockPos(stop.marker().x(), stop.marker().y(), stop.marker().z());
        return level != null && level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)
                && !(level.getBlockEntity(pos) instanceof BerthMarkerBlockEntity);
    }

    /** The berth {@code ship} lies in now. */
    private static Optional<Stop> lyingAt(MinecraftServer server, ShipRecord ship) {
        ServerLevel level = ShipTransfer.levelOf(server, ship.dimension());
        return level == null ? Optional.empty()
                : Optional.ofNullable(Berths.lyingAt(level, ship)).map(m -> stop(ship.dimension(), m));
    }

    static Stop stop(String dimension, BerthMarkerBlockEntity marker) {
        return new Stop(dimension, ShipBlocks.cell(marker.getBlockPos()), marker.name());
    }

    /** The stop's name, or "Berth". */
    static Component title(Stop stop) {
        return stop.name().isEmpty() ? Component.translatable("neroships.pilot.panel.berth")
                : Component.literal(stop.name());
    }

    // ---- under way ---------------------------------------------------------------------------------------------

    /**
     * {@code ship} has docked at {@code marker}: the course moves on when it was for here, and a finished round is
     * {@code pilot}'s milestone. Returns the next stop, empty when there is none.
     */
    static Optional<Stop> arrived(MinecraftServer server, ShipRecord ship, BerthMarkerBlockEntity marker,
            ServerPlayer pilot) {
        ShipStore store = ShipStore.get(server);
        Voyage before = store.voyage(ship.id());
        if (before.isEmpty()) {
            return Optional.empty();
        }
        Voyage.Arrival arrival = before.arrived(stop(ship.dimension(), marker));
        store.setVoyage(ship.id(), arrival.voyage());
        if (arrival.roundDone()) {
            ShipMilestones.record(server, pilot.getUUID(), ShipMilestones.ROUTE_COMPLETED);
        }
        if (arrival.onCourse()) {
            ShipDeeds.report(server, pilot.getUUID(), ShipDeeds.PORT_CALL);
        }
        return arrival.onCourse() ? arrival.voyage().target() : Optional.empty();
    }

    /** Sets the Cargo Hoists at the berth {@code ship} lies in to work on the order she has for it, if any. */
    static void handleCargo(MinecraftServer server, ShipRecord ship, ServerPlayer who) {
        ServerLevel level = ShipTransfer.levelOf(server, ship.dimension());
        BerthMarkerBlockEntity marker = level == null ? null : Berths.lyingAt(level, ship);
        if (marker != null) {
            CargoHoists.start(level, ship, marker,
                    ShipStore.get(server).voyage(ship.id()).cargoAt(stop(ship.dimension(), marker)), who);
        }
    }

    /**
     * The pilot panel's course for {@code ship}: none without a course, and none while the panel already guides its
     * pilot to that very berth ({@code guided}).
     */
    static ShipPayloads.PilotCourse course(ShipStore store, ShipRecord ship, BerthMarkerBlockEntity guided) {
        Optional<Stop> target = store.voyage(ship.id()).target();
        if (target.isEmpty() || guided != null && target.get().sameBerth(stop(ship.dimension(), guided))) {
            return ShipPayloads.PilotCourse.NONE;
        }
        Stop to = target.get();
        if (!to.dimension().equals(ship.dimension())) {
            return new ShipPayloads.PilotCourse(true, to.name(), 0f, 0f, StarTravel.worldName(to.dimension()),
                    StarTravel.climb(ship));
        }
        ShipPose at = ShipSailing.pose(ship);
        return new ShipPayloads.PilotCourse(true, to.name(), (float) to.distance(at.x(), at.z()),
                (float) to.bearing(at.x(), at.z()), "", 0);
    }
}
