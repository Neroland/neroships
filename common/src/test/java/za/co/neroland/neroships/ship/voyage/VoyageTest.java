package za.co.neroland.neroships.ship.voyage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.hull.Cell;

class VoyageTest {

    private static Stop stop(int n) {
        return new Stop("minecraft:overworld", new Cell(n * 100, 63, 0), "Port " + n);
    }

    private static Voyage route(int stops) {
        Voyage v = Voyage.EMPTY;
        for (int i = 0; i < stops; i++) {
            v = v.with(stop(i));
        }
        return v;
    }

    @Test
    void aFerryGoesRoundAndRound() {
        Voyage v = route(3).headingFor(1);
        Voyage.Arrival a = v.arrived(stop(1));
        assertTrue(a.onCourse());
        assertFalse(a.roundDone());
        assertEquals(2, a.voyage().course());
        a = a.voyage().arrived(stop(2));
        assertEquals(0, a.voyage().course(), "after the last stop, the first");
        assertFalse(a.roundDone());
        a = a.voyage().arrived(stop(0));
        assertTrue(a.roundDone(), "three stops called at in turn");
        assertEquals(1, a.voyage().course());
        assertEquals(0, a.voyage().calls());
    }

    @Test
    void anotherBerthDoesNotMoveTheCourse() {
        Voyage v = route(3).headingFor(1);
        Voyage.Arrival a = v.arrived(stop(2));
        assertFalse(a.onCourse());
        assertEquals(v, a.voyage());
    }

    @Test
    void homeAndALoneStopEndTheCourse() {
        Voyage home = route(2).withHome(Optional.of(stop(9))).headingFor(Voyage.HOME);
        assertEquals(stop(9), home.target().orElseThrow());
        Voyage.Arrival a = home.arrived(stop(9));
        assertTrue(a.onCourse());
        assertFalse(a.roundDone());
        assertEquals(Voyage.NONE, a.voyage().course());
        a = route(1).headingFor(0).arrived(stop(0));
        assertTrue(a.onCourse());
        assertFalse(a.roundDone());
        assertTrue(a.voyage().target().isEmpty());
        assertEquals(Voyage.NONE, home.withHome(Optional.empty()).course());
    }

    @Test
    void removingAStopKeepsTheCourseOnItsBerth() {
        Voyage v = route(4).headingFor(2);
        assertEquals(stop(2), v.without(0).target().orElseThrow());
        assertEquals(stop(2), v.without(3).target().orElseThrow());
        assertTrue(v.without(2).target().isEmpty());
        assertSame(v, v.without(-1));
        assertSame(v, v.without(4));
        Voyage home = v.withHome(Optional.of(stop(9))).headingFor(Voyage.HOME);
        assertEquals(Voyage.HOME, home.without(0).course());
    }

    @Test
    void aRouteHoldsEachBerthOnceAndNoMoreThanItsLimit() {
        Voyage v = route(Voyage.MAX_STOPS);
        assertTrue(v.full());
        assertSame(v, v.with(stop(50)));
        Voyage two = route(2);
        assertSame(two, two.with(new Stop("minecraft:overworld", stop(1).marker(), "Renamed")));
        assertEquals(3, two.with(new Stop("minecraft:the_nether", stop(1).marker(), "")).stops().size());
    }

    @Test
    void dockingBringsABerthsNameUpToDate() {
        Stop renamed = new Stop("minecraft:overworld", stop(1).marker(), "Newhaven");
        Voyage v = route(2).withHome(Optional.of(stop(1))).arrived(renamed).voyage();
        assertEquals("Newhaven", v.stops().get(1).name());
        assertEquals("Newhaven", v.home().orElseThrow().name());
        assertEquals("Port 0", v.stops().get(0).name());
    }

    @Test
    void aCourseForNothingIsNone() {
        assertEquals(Voyage.NONE, route(2).headingFor(2).course());
        assertEquals(Voyage.NONE, route(2).headingFor(Voyage.HOME).course());
        assertEquals(Voyage.NONE, new Voyage(Optional.empty(), List.of(), 5, -3).course());
    }

    @Test
    void itIsSavedWhole() {
        Voyage v = route(3).withHome(Optional.of(stop(9))).headingFor(1).arrived(stop(1)).voyage();
        JsonElement json = Voyage.CODEC.encodeStart(JsonOps.INSTANCE, v).result().orElseThrow();
        assertEquals(v, Voyage.CODEC.parse(JsonOps.INSTANCE, json).result().orElseThrow());
        assertEquals(Voyage.EMPTY, Voyage.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).result()
                .orElseThrow());
    }

    @Test
    void distanceAndBearingPointAtTheMarker() {
        Stop s = new Stop("minecraft:overworld", new Cell(100, 63, 0), "");
        assertEquals(100.5, s.distance(0, 0.5), 1.0e-9);
        assertEquals(90.0, s.bearing(0, 0.5), 1.0e-9);
        assertEquals(270.0, s.bearing(200, 0.5), 1.0e-9);
        assertEquals(0.0, s.bearing(100.5, 50), 1.0e-9);
        assertEquals(180.0, s.bearing(100.5, -50), 1.0e-9);
    }

    @Test
    void aStopKeepsItsCargoOrderWhenItsBerthIsRenamed() {
        Voyage v = route(2).withHome(Optional.of(stop(9))).withCargo(1, CargoOrder.LOAD)
                .withCargo(Voyage.HOME, CargoOrder.UNLOAD);
        Stop renamed = new Stop("minecraft:overworld", stop(1).marker(), "New Port");
        Voyage after = v.arrived(renamed).voyage();
        assertEquals(renamed.withCargo(CargoOrder.LOAD), after.stops().get(1));
        assertEquals(CargoOrder.LOAD, after.cargoAt(renamed));
        assertEquals(CargoOrder.UNLOAD, after.cargoAt(stop(9)));
        assertEquals(CargoOrder.NONE, after.cargoAt(stop(0)));
        assertSame(v, v.withCargo(2, CargoOrder.LOAD));
    }

    @Test
    void theRoutesOrderComesBeforeTheHomeBerths() {
        Voyage v = route(2).withHome(Optional.of(stop(1))).withCargo(Voyage.HOME, CargoOrder.UNLOAD);
        assertEquals(CargoOrder.UNLOAD, v.cargoAt(stop(1)));
        assertEquals(CargoOrder.LOAD, v.withCargo(1, CargoOrder.LOAD).cargoAt(stop(1)));
    }

    @Test
    void cargoOrdersAreSavedAndOldRoutesHaveNone() {
        Voyage v = route(2).withCargo(0, CargoOrder.UNLOAD);
        JsonElement saved = Voyage.CODEC.encodeStart(JsonOps.INSTANCE, v).result().orElseThrow();
        assertEquals(v, Voyage.CODEC.parse(JsonOps.INSTANCE, saved).result().orElseThrow());
        saved.getAsJsonObject().getAsJsonArray("stops").forEach(s -> s.getAsJsonObject().remove("cargo"));
        assertEquals(route(2), Voyage.CODEC.parse(JsonOps.INSTANCE, saved).result().orElseThrow());
        saved.getAsJsonObject().getAsJsonArray("stops").forEach(s -> s.getAsJsonObject().addProperty("cargo", "swap"));
        assertEquals(route(2), Voyage.CODEC.parse(JsonOps.INSTANCE, saved).result().orElseThrow());
    }

    @Test
    void theButtonStepsThroughEveryOrder() {
        assertEquals(CargoOrder.LOAD, CargoOrder.NONE.next());
        assertEquals(CargoOrder.UNLOAD, CargoOrder.LOAD.next());
        assertEquals(CargoOrder.NONE, CargoOrder.UNLOAD.next());
        assertEquals(CargoOrder.NONE, CargoOrder.byIndex(-1));
        assertEquals(CargoOrder.NONE, CargoOrder.byIndex(3));
    }
}
