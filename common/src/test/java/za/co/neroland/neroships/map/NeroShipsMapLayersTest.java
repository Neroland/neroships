package za.co.neroland.neroships.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

import za.co.neroland.nerolandcore.map.MapBounds;
import za.co.neroland.nerolandcore.map.MapFlow;
import za.co.neroland.nerolandcore.map.MapLayerConformance;
import za.co.neroland.nerolandcore.map.MapLayerRegistry;
import za.co.neroland.nerolandcore.map.MapLine;
import za.co.neroland.nerolandcore.map.MapMarker;
import za.co.neroland.nerolandcore.map.MapQueryResult;
import za.co.neroland.nerolandcore.map.MapViewer;
import za.co.neroland.neroships.fleet.BerthView;
import za.co.neroland.neroships.fleet.FleetState;
import za.co.neroland.neroships.fleet.FleetView;
import za.co.neroland.neroships.fleet.Fleets;
import za.co.neroland.neroships.fleet.ShipHandles;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.voyage.Stop;
import za.co.neroland.neroships.ship.voyage.Voyage;

/** Core's map-layer conformance fixture over NeroShips' layers, with a seeded fleet and a third player. */
class NeroShipsMapLayersTest {

    //? if <1.20.3 {
    /*// Before 1.20.3 creating any registry key initialises the built-in registries, which needs the game bootstrapped.
    static {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }
    *///?}

    static final ResourceKey<Level> OVERWORLD =
            ResourceKey.create(Registries.DIMENSION, Identifier.withDefaultNamespace("overworld"));
    static final ResourceKey<Level> NETHER =
            ResourceKey.create(Registries.DIMENSION, Identifier.withDefaultNamespace("the_nether"));

    static MapViewer at(UUID id, int x, int z) {
        return MapViewer.forTest(id, null, OVERWORLD, new BlockPos(x, 64, z));
    }

    private static Stop stop(String name, int x, int z) {
        return new Stop("minecraft:overworld", new Cell(x, 63, z), name);
    }

    private static List<MapMarker> on(MapQueryResult r, Identifier layer) {
        return r.markers().stream().filter(m -> m.layer().equals(layer)).toList();
    }

    private static List<MapLine> lines(MapQueryResult r, Identifier layer) {
        return r.lines().stream().filter(l -> l.layer().equals(layer)).toList();
    }

    static NeroShipsMapLayers layers() {
        return new NeroShipsMapLayers(new NeroShipsMapSource() {
            @Override
            public Collection<FleetView> ships(MinecraftServer server) {
                return Fleets.seeded();
            }

            @Override
            public Voyage voyage(MinecraftServer server, int ship) {
                return ship == 1 ? Voyage.EMPTY.withHome(Optional.of(stop("Home Pier", 40, 0)))
                        .with(stop("Northport", 0, -90)).with(stop("Eastport", 90, 0)).headingFor(1)
                        : Voyage.EMPTY.with(stop("ketch pier", 20, 20));
            }

            @Override
            public Collection<BerthView> berths(MinecraftServer server, String dimension) {
                return dimension.equals("minecraft:overworld") ? List.of(new BerthView(dimension, 40, 63, 0, "Home Pier"),
                        new BerthView(dimension, 200, 63, 0, "Far Pier")) : List.of();
            }
        });
    }

    @Test
    void passesCoreConformance() {
        MapLayerConformance.create(layers())
                .viewers(at(Fleets.OWNER, 0, 0), at(Fleets.STRANGER, 4, 0))
                .dimensions(OVERWORLD, NETHER)
                .bounds(MapBounds.around(0, 0, 256))
                .farBounds(MapBounds.around(20_000, 20_000, 256))
                .forbiddenText(Fleets.THIRD_NAME, "ketch")
                .forbiddenIds(Fleets.THIRD, Fleets.CREW)
                .expectEntitledSees(NeroShipsMapLayers.SHIPS, 1)
                .expectEntitledSees(NeroShipsMapLayers.COURSE, 1)
                .expectEntitledSees(NeroShipsMapLayers.ROUTE, 3)
                .expectEntitledSees(NeroShipsMapLayers.BERTHS, 1)
                .verify();
    }

    private static MapQueryResult query(MapViewer viewer) {
        MapLayerRegistry.register(layers());
        return MapLayerRegistry.query("neroships", viewer, OVERWORLD, MapBounds.around(0, 0, 512));
    }

    @Test
    void ownerAndCrewSeeOnlyTheirShip() {
        for (UUID who : List.of(Fleets.OWNER, Fleets.CREW)) {
            List<MapMarker> ships = on(query(at(who, 0, 0)), NeroShipsMapLayers.SHIPS);
            assertEquals(1, ships.size());
            MapMarker m = ships.get(0);
            assertEquals("ship/" + ShipHandles.of(1), m.id());
            assertEquals("Seabird", m.label().text());
            assertEquals("ships", m.card().section());
            assertEquals(ShipHandles.of(1), m.card().params().get("ship"));
            assertTrue(m.card().actions().isEmpty());
        }
    }

    @Test
    void aStrangerAndTheUnownedShipShowNothing() {
        MapQueryResult r = query(at(Fleets.STRANGER, 10, 10));
        assertTrue(on(r, NeroShipsMapLayers.SHIPS).isEmpty());
        assertTrue(on(r, NeroShipsMapLayers.ROUTE).isEmpty(), "nobody else sees a ship's route");
        assertTrue(r.lines().isEmpty());
    }

    @Test
    void berthsShowOnlyNearTheViewer() {
        List<MapMarker> near = on(query(at(Fleets.STRANGER, 10, 10)), NeroShipsMapLayers.BERTHS);
        assertEquals(List.of("Home Pier"), near.stream().map(m -> m.label().text()).toList());
        assertTrue(on(query(at(Fleets.STRANGER, 400, 0)), NeroShipsMapLayers.BERTHS).isEmpty());
    }

    @Test
    void theRouteShowsItsBerthsItsLegAndTheWayToTheNext() {
        for (UUID who : List.of(Fleets.OWNER, Fleets.CREW)) {
            MapQueryResult r = query(at(who, 0, 0));
            assertEquals(List.of("Home Pier", "Northport", "Eastport"),
                    on(r, NeroShipsMapLayers.ROUTE).stream().map(m -> m.label().text()).toList());
            List<MapLine> lines = lines(r, NeroShipsMapLayers.ROUTE);
            assertEquals(2, lines.size(), "one leg between two stops, and the way to the next");
            assertFalse(lines.get(0).directed());
            assertTrue(lines.get(1).directed());
            assertEquals(90, lines.get(1).x(1), "she is heading for Eastport");
        }
    }

    @Test
    void theCourseIsThePilotsOnly() {
        List<MapLine> mine = lines(query(at(Fleets.OWNER, 0, 0)), NeroShipsMapLayers.COURSE);
        assertEquals(1, mine.size());
        assertTrue(mine.get(0).directed());
        assertEquals(MapFlow.FLOWING, mine.get(0).flow());
        assertTrue(mine.get(0).x(1) > mine.get(0).x(0), "a bearing of 90 runs east");
        assertTrue(lines(query(at(Fleets.CREW, 0, 0)), NeroShipsMapLayers.COURSE).isEmpty(), "crew who are not at the wheel get no course");
        assertTrue(lines(query(MapViewer.forTest(Fleets.OWNER, null, null, null)),
                NeroShipsMapLayers.COURSE).isEmpty(), "offline: none");
    }

    @Test
    void flowFollowsTheState() {
        assertEquals(MapFlow.FLOWING, NeroShipsMapLayers.flowOf(FleetState.SAILING));
        assertEquals(MapFlow.STALLED, NeroShipsMapLayers.flowOf(FleetState.ANCHORED));
        assertEquals(MapFlow.IDLE, NeroShipsMapLayers.flowOf(FleetState.AT_REST));
        assertFalse(ShipHandles.of(1).equals(ShipHandles.of(2)));
    }
}
