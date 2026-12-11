package za.co.neroland.neroships.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import za.co.neroland.nerolandcore.map.MapBounds;
import za.co.neroland.nerolandcore.map.MapFlow;
import za.co.neroland.nerolandcore.map.MapLayerConformance;
import za.co.neroland.nerolandcore.map.MapLayerRegistry;
import za.co.neroland.nerolandcore.map.MapLine;
import za.co.neroland.nerolandcore.map.MapMarker;
import za.co.neroland.nerolandcore.map.MapQueryResult;
import za.co.neroland.nerolandcore.map.MapViewer;
import za.co.neroland.neroships.fleet.FleetState;
import za.co.neroland.neroships.fleet.Fleets;
import za.co.neroland.neroships.fleet.ShipHandles;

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

    static NeroShipsMapLayers layers() {
        return new NeroShipsMapLayers(server -> Fleets.seeded());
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
                .verify();
    }

    private static MapQueryResult query(MapViewer viewer) {
        MapLayerRegistry.register(layers());
        return MapLayerRegistry.query("neroships", viewer, OVERWORLD, MapBounds.around(0, 0, 512));
    }

    @Test
    void ownerAndCrewSeeOnlyTheirShip() {
        for (UUID who : List.of(Fleets.OWNER, Fleets.CREW)) {
            List<MapMarker> ships = query(at(who, 0, 0)).markers();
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
        assertTrue(r.markers().isEmpty());
        assertTrue(r.lines().isEmpty());
    }

    @Test
    void theCourseIsThePilotsOnly() {
        List<MapLine> mine = query(at(Fleets.OWNER, 0, 0)).lines();
        assertEquals(1, mine.size());
        assertTrue(mine.get(0).directed());
        assertEquals(MapFlow.FLOWING, mine.get(0).flow());
        assertTrue(mine.get(0).x(1) > mine.get(0).x(0), "a bearing of 90 runs east");
        assertTrue(query(at(Fleets.CREW, 0, 0)).lines().isEmpty(), "crew who are not at the wheel get no course");
        assertTrue(query(MapViewer.forTest(Fleets.OWNER, null, null, null)).lines().isEmpty(), "offline: none");
    }

    @Test
    void flowFollowsTheState() {
        assertEquals(MapFlow.FLOWING, NeroShipsMapLayers.flowOf(FleetState.SAILING));
        assertEquals(MapFlow.STALLED, NeroShipsMapLayers.flowOf(FleetState.ANCHORED));
        assertEquals(MapFlow.IDLE, NeroShipsMapLayers.flowOf(FleetState.AT_REST));
        assertFalse(ShipHandles.of(1).equals(ShipHandles.of(2)));
    }
}
