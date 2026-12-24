package za.co.neroland.neroships.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import za.co.neroland.nerolandcore.map.MapBounds;
import za.co.neroland.nerolandcore.map.MapCard;
import za.co.neroland.nerolandcore.map.MapFlow;
import za.co.neroland.nerolandcore.map.MapLabel;
import za.co.neroland.nerolandcore.map.MapLayerInfo;
import za.co.neroland.nerolandcore.map.MapLayerProvider;
import za.co.neroland.nerolandcore.map.MapLayerRegistry;
import za.co.neroland.nerolandcore.map.MapLayerSink;
import za.co.neroland.nerolandcore.map.MapLine;
import za.co.neroland.nerolandcore.map.MapMarker;
import za.co.neroland.nerolandcore.map.MapScope;
import za.co.neroland.nerolandcore.map.MapViewer;
import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.fleet.BerthView;
import za.co.neroland.neroships.fleet.FleetRules;
import za.co.neroland.neroships.fleet.FleetState;
import za.co.neroland.neroships.fleet.FleetView;
import za.co.neroland.neroships.fleet.ShipHandles;
import za.co.neroland.neroships.ship.crew.Role;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.motion.Compass;
import za.co.neroland.neroships.ship.voyage.Stop;
import za.co.neroland.neroships.ship.voyage.Voyage;

/**
 * NeroShips' answers to Core's map layer API (any map mod may draw them; NeroShips depends on none).
 *
 * <ul>
 *   <li>{@code neroships:ships} ({@link MapScope#MEMBERS}): a marker for every ship the viewer owns, captains or
 *       crews, in the dimension asked about. Its label is the ship's name; its details are its state, its heading
 *       and the viewer's own role; its card opens the link module's {@code ships} section for that ship (no
 *       actions). An unowned ship has nobody on it, so it is on nobody's map.</li>
 *   <li>{@code neroships:course} ({@link MapScope#OWNER}): while the viewer is at a ship's wheel (online, same
 *       dimension), a short directed line from the pivot along the bow: flowing under way, idle at rest, stalled at
 *       anchor.</li>
 *   <li>{@code neroships:route} ({@link MapScope#MEMBERS}): the home berth and the stops of every ship the viewer owns,
 *       captains or crews, a line through the stops in order, and a directed line from the ship to the berth she is
 *       heading for.</li>
 *   <li>{@code neroships:berths} ({@link MapScope#PROXIMITY}): the Berth Markers standing near the viewer, by
 *       name.</li>
 * </ul>
 *
 * <p>Markers and lines carry an opaque per-session handle, never the ship id, an owner, a crew member or a pilot.
 * Nothing is stored; every answer is built from the ship store at query time.
 */
public final class NeroShipsMapLayers implements MapLayerProvider {

    public static final Identifier SHIPS = id("ships");
    public static final Identifier COURSE = id("course");
    public static final Identifier ROUTE = id("route");
    public static final Identifier BERTHS = id("berths");
    /** How near the viewer a berth must stand to be on their map, in blocks. */
    static final int BERTH_RANGE = 128;

    /** The link module and section a ship marker's card opens, and its one parameter. */
    public static final String CARD_MODULE = NeroShipsCommon.MOD_ID;
    public static final String CARD_SECTION = "ships";
    public static final String CARD_PARAM_SHIP = "ship";

    private static final int SHIP_ARGB = 0xFFD9A441;
    private static final int COURSE_FLOWING = 0xFF56B4E9;
    private static final int COURSE_IDLE = 0xFF8899AA;
    private static final int COURSE_STALLED = 0xFFE69F00;

    private static final int ROUTE_ARGB = 0xFF52D9F2;
    private static final int BERTH_ARGB = 0xFF7FB8E6;

    private static final List<MapLayerInfo> LAYERS = List.of(
            MapLayerInfo.of(SHIPS, "map.layer.neroships.ships", id("ship"), MapScope.MEMBERS),
            MapLayerInfo.of(COURSE, "map.layer.neroships.course", id("course"), MapScope.OWNER),
            MapLayerInfo.of(ROUTE, "map.layer.neroships.route", id("berth"), MapScope.MEMBERS),
            MapLayerInfo.proximityBuilt(BERTHS, "map.layer.neroships.berths", id("berth"))
                    .withProximityRadius(BERTH_RANGE).withDefaults(true, true));

    private final NeroShipsMapSource source;

    public NeroShipsMapLayers() {
        this(new ServerMapSource());
    }

    /** For tests: the same rules over a seeded source. */
    public NeroShipsMapLayers(NeroShipsMapSource source) {
        this.source = Objects.requireNonNull(source);
    }

    /** Registers the provider with Core. A failure is logged and never takes the mod down. */
    public static void register() {
        try {
            MapLayerRegistry.register(new NeroShipsMapLayers());
        } catch (RuntimeException | LinkageError e) {
            NeroShipsCommon.LOGGER.warn("[NeroShips] map layers not registered: {}", e.getClass().getSimpleName());
        }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, path);
    }

    /** The dimension key for a stored dimension id, or {@code null} when it does not parse. */
    static ResourceKey<Level> dimensionKey(String dimension) {
        Identifier parsed = Identifier.tryParse(dimension);
        return parsed == null ? null : ResourceKey.create(Registries.DIMENSION, parsed);
    }

    @Override
    public String modId() {
        return NeroShipsCommon.MOD_ID;
    }

    @Override
    public List<MapLayerInfo> layers() {
        return LAYERS;
    }

    @Override
    public void query(MapViewer viewer, ResourceKey<Level> dimension, MapBounds bounds, MapLayerSink sink) {
        UUID who = viewer.id();
        String dim = dimension.identifier().toString();
        boolean onlineHere = viewer.online() && viewer.dimension().map(dimension::equals).orElse(false);
        for (BerthView berth : source.berths(viewer.server(), dim)) {
            if (sink.isFull(BERTHS)) {
                break;
            }
            if (dim.equals(berth.dimension()) && bounds.contains(berth.x(), berth.z())
                    && viewer.within(dimension, berth.x(), berth.z(), BERTH_RANGE)) {
                sink.marker(MapMarker.builder("berth/" + berth.x() + "/" + berth.y() + "/" + berth.z(), BERTHS,
                        dimension, berth.x(), berth.y(), berth.z()).icon(id("berth")).label(berthLabel(berth.name()))
                        .argb(BERTH_ARGB).build());
            }
        }
        for (FleetView ship : source.ships(viewer.server())) {
            if (FleetRules.roleOf(ship, who) != Role.NONE) {
                route(ship, source.voyage(viewer.server(), ship.id()), dimension, bounds, sink);
            }
            if (!dim.equals(ship.dimension())) {
                continue;
            }
            Role role = FleetRules.roleOf(ship, who);
            if (role != Role.NONE && !sink.isFull(SHIPS) && bounds.contains(ship.x(), ship.z())) {
                sink.marker(marker(ship, role, dimension));
            }
            if (onlineHere && who.equals(ship.pilot()) && !sink.isFull(COURSE)) {
                MapLine line = course(ship, dimension);
                if (line.bounds().intersects(bounds)) {
                    sink.line(line);
                }
            }
        }
    }

    private static MapLabel shipLabel(FleetView ship) {
        return ship.name().isEmpty() ? MapLabel.translatable("map.neroships.ship.unnamed")
                : MapLabel.literal(ship.name());
    }

    private static MapMarker marker(FleetView ship, Role role, ResourceKey<Level> dimension) {
        String handle = ShipHandles.of(ship.id());
        return MapMarker.builder("ship/" + handle, SHIPS, dimension, ship.x(), ship.y(), ship.z())
                .icon(id("ship"))
                .label(shipLabel(ship))
                .argb(SHIP_ARGB)
                .detail(MapLabel.translatable(ship.state().langKey()))
                .detail(MapLabel.translatable("map.neroships.ship.heading." + Compass.point(ship.bearing())))
                .detail(MapLabel.translatable(role.langKey()))
                .card(MapCard.of(CARD_MODULE, CARD_SECTION).withParam(CARD_PARAM_SHIP, handle))
                .build();
    }

    private static MapLine course(FleetView ship, ResourceKey<Level> dimension) {
        int[] end = FleetRules.ahead(ship, FleetRules.COURSE_LENGTH);
        MapFlow flow = flowOf(ship.state());
        return MapLine.builder("course/" + ShipHandles.of(ship.id()), COURSE, dimension)
                .point(ship.x(), ship.z())
                .point(end[0], end[1])
                .directed(true)
                .flow(flow)
                .argb(flow == MapFlow.FLOWING ? COURSE_FLOWING : flow == MapFlow.STALLED ? COURSE_STALLED : COURSE_IDLE)
                .label(MapLabel.translatable("map.neroships.course"))
                .build();
    }

    private static MapLabel berthLabel(String name) {
        return name.isEmpty() ? MapLabel.translatable("neroships.pilot.panel.berth") : MapLabel.literal(name);
    }

    /** The berths of {@code voyage} that lie in {@code dimension}, the line through its stops and the way to the next. */
    private static void route(FleetView ship, Voyage voyage, ResourceKey<Level> dimension, MapBounds bounds,
            MapLayerSink sink) {
        String dim = dimension.identifier().toString();
        String prefix = "route/" + ShipHandles.of(ship.id()) + "/";
        voyage.home().filter(h -> h.dimension().equals(dim)).ifPresent(h -> stop(prefix + "home", h,
                MapLabel.translatable("map.neroships.route.home"), ship, dimension, bounds, sink));
        List<Stop> here = new ArrayList<>();
        for (int i = 0; i < voyage.stops().size(); i++) {
            Stop s = voyage.stops().get(i);
            if (s.dimension().equals(dim)) {
                here.add(s);
                stop(prefix + (i + 1), s, MapLabel.translatable("map.neroships.route.stop", Integer.toString(i + 1)),
                        ship, dimension, bounds, sink);
            }
        }
        // Leg by leg, so one long leg that no map line may span leaves the others drawn.
        for (int i = 0; i + 1 < here.size() + (here.size() > 2 ? 1 : 0); i++) {
            Cell a = here.get(i).marker();
            Cell b = here.get((i + 1) % here.size()).marker();
            leg(prefix + "leg/" + (i + 1), a.x(), a.z(), b.x(), b.z(), MapFlow.IDLE, false, dimension, bounds, sink);
        }
        voyage.target().filter(t -> t.dimension().equals(dim) && ship.dimension().equals(dim)).ifPresent(t ->
                leg(prefix + "next", ship.x(), ship.z(), t.marker().x(), t.marker().z(), flowOf(ship.state()), true,
                        dimension, bounds, sink));
    }

    private static void stop(String id, Stop stop, MapLabel detail, FleetView ship, ResourceKey<Level> dimension,
            MapBounds bounds, MapLayerSink sink) {
        Cell at = stop.marker();
        if (sink.isFull(ROUTE) || !bounds.contains(at.x(), at.z())) {
            return;
        }
        sink.marker(MapMarker.builder(id, ROUTE, dimension, at.x(), at.y(), at.z()).icon(id("berth"))
                .label(berthLabel(stop.name())).argb(ROUTE_ARGB).detail(detail).detail(shipLabel(ship)).build());
    }

    private static void leg(String id, int x0, int z0, int x1, int z1, MapFlow flow, boolean directed,
            ResourceKey<Level> dimension, MapBounds bounds, MapLayerSink sink) {
        if (sink.isFull(ROUTE) || Math.abs(x1 - x0) >= MapBounds.MAX_SPAN || Math.abs(z1 - z0) >= MapBounds.MAX_SPAN) {
            return;
        }
        MapLine line = MapLine.builder(id, ROUTE, dimension).point(x0, z0).point(x1, z1).directed(directed).flow(flow)
                .argb(ROUTE_ARGB).label(MapLabel.translatable("map.neroships.route")).build();
        if (line.bounds().intersects(bounds)) {
            sink.line(line);
        }
    }

    /** The course line's flow for a ship state. */
    static MapFlow flowOf(FleetState state) {
        return switch (state) {
            case SAILING -> MapFlow.FLOWING;
            case ANCHORED -> MapFlow.STALLED;
            default -> MapFlow.IDLE;
        };
    }
}
