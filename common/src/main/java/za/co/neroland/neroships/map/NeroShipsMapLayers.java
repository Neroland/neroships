package za.co.neroland.neroships.map;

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
import za.co.neroland.neroships.fleet.FleetRules;
import za.co.neroland.neroships.fleet.FleetState;
import za.co.neroland.neroships.fleet.FleetView;
import za.co.neroland.neroships.fleet.ShipHandles;
import za.co.neroland.neroships.ship.crew.Role;
import za.co.neroland.neroships.ship.motion.Compass;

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
 * </ul>
 *
 * <p>Markers and lines carry an opaque per-session handle, never the ship id, an owner, a crew member or a pilot.
 * Nothing is stored; every answer is built from the ship store at query time.
 */
public final class NeroShipsMapLayers implements MapLayerProvider {

    public static final Identifier SHIPS = id("ships");
    public static final Identifier COURSE = id("course");

    /** The link module and section a ship marker's card opens, and its one parameter. */
    public static final String CARD_MODULE = NeroShipsCommon.MOD_ID;
    public static final String CARD_SECTION = "ships";
    public static final String CARD_PARAM_SHIP = "ship";

    private static final int SHIP_ARGB = 0xFFD9A441;
    private static final int COURSE_FLOWING = 0xFF56B4E9;
    private static final int COURSE_IDLE = 0xFF8899AA;
    private static final int COURSE_STALLED = 0xFFE69F00;

    private static final List<MapLayerInfo> LAYERS = List.of(
            MapLayerInfo.of(SHIPS, "map.layer.neroships.ships", id("ship"), MapScope.MEMBERS),
            MapLayerInfo.of(COURSE, "map.layer.neroships.course", id("course"), MapScope.OWNER));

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
        for (FleetView ship : source.ships(viewer.server())) {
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

    private static MapMarker marker(FleetView ship, Role role, ResourceKey<Level> dimension) {
        String handle = ShipHandles.of(ship.id());
        MapLabel label = ship.name().isEmpty() ? MapLabel.translatable("map.neroships.ship.unnamed")
                : MapLabel.literal(ship.name());
        return MapMarker.builder("ship/" + handle, SHIPS, dimension, ship.x(), ship.y(), ship.z())
                .icon(id("ship"))
                .label(label)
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

    /** The course line's flow for a ship state. */
    static MapFlow flowOf(FleetState state) {
        return switch (state) {
            case SAILING -> MapFlow.FLOWING;
            case ANCHORED -> MapFlow.STALLED;
            default -> MapFlow.IDLE;
        };
    }
}
