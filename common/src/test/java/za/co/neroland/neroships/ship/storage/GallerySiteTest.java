package za.co.neroland.neroships.ship.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import za.co.neroland.neroships.ship.hull.Cell;

class GallerySiteTest {

    @Test
    void aSiteSavedBeforeTheFleetReadsWithNoFleetShips() {
        ShipStore.GallerySite site = new ShipStore.GallerySite("minecraft:overworld", new Cell(1, 2, 3), 7);
        JsonObject saved = ShipStore.GallerySite.CODEC.encodeStart(JsonOps.INSTANCE, site).getOrThrow()
                .getAsJsonObject();
        saved.remove("fleet");
        ShipStore.GallerySite back = ShipStore.GallerySite.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertEquals(List.of(), back.fleet());
        assertEquals(site, back);
    }

    @Test
    void fleetShipsSurviveASave() {
        ShipStore.GallerySite site = new ShipStore.GallerySite("minecraft:overworld", new Cell(1, 2, 3), 7)
                .withFleetShip(8).withFleetShip(9);
        JsonElement saved = ShipStore.GallerySite.CODEC.encodeStart(JsonOps.INSTANCE, site).getOrThrow();
        ShipStore.GallerySite back = ShipStore.GallerySite.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertEquals(List.of(8, 9), back.fleet());
        assertEquals(site, back);
    }
}
