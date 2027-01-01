package za.co.neroland.neroships.ship.voyage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.UUID;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.crew.ShipCrew;
import za.co.neroland.neroships.ship.hull.Cell;

class FerryTest {

    private static final ShipCrew OWNED = ShipCrew.ownedBy(new UUID(1, 1));

    private static Voyage route(int stops) {
        Voyage v = Voyage.EMPTY;
        for (int i = 0; i < stops; i++) {
            v = v.with(new Stop("minecraft:overworld", new Cell(i * 100, 63, 0), "Port " + i));
        }
        return v;
    }

    @Test
    void aFerryNeedsAnOwnerVisitorsAndTwoStops() {
        assertEquals(Ferry.Need.OWNER, Ferry.need(ShipCrew.NONE, route(2)));
        assertEquals(Ferry.Need.VISITORS, Ferry.need(OWNED.withPublicBoarding(false), route(2)));
        assertEquals(Ferry.Need.ROUTE, Ferry.need(OWNED, route(1)));
        assertEquals(Ferry.Need.NOTHING, Ferry.need(OWNED, route(2)));
        assertTrue(new Ferry(true, 5).runs(OWNED, route(2)));
        assertFalse(new Ferry(true, 5).runs(OWNED, route(1)), "an open ferry stops when its route is taken away");
        assertFalse(new Ferry(false, 5).runs(OWNED, route(2)));
    }

    @Test
    void theFareStaysWithinTheServersLimit() {
        assertEquals(50, Ferry.CLOSED.withFare(500, 50).fare());
        assertEquals(0, Ferry.CLOSED.withFare(-3, 50).fare());
        assertEquals(Ferry.FARE_CAP, new Ferry(true, Integer.MAX_VALUE).fare());
        Ferry f = new Ferry(true, 25);
        assertEquals(25, f.price(1000, true));
        assertEquals(10, f.price(10, true), "a lowered limit holds at once");
        assertEquals(0, f.price(1000, false), "no credits, no fare");
    }

    @Test
    void theCodecRoundTripsAndReadsAnEmptyEntryAsClosed() {
        Ferry f = new Ferry(true, 25).withCompany(Optional.of(new UUID(3, 4)));
        assertEquals(f.company(), f.withOpen(false).withFare(5, 50).company(), "the payee outlasts other changes");
        JsonElement json = Ferry.CODEC.encodeStart(JsonOps.INSTANCE, f).result().orElseThrow();
        assertEquals(f, Ferry.CODEC.parse(JsonOps.INSTANCE, json).result().orElseThrow());
        assertEquals(Ferry.CLOSED,
                Ferry.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).result().orElseThrow());
    }
}
