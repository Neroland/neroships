package za.co.neroland.neroships.ship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import com.google.gson.JsonObject;
import za.co.neroland.neroships.ship.crew.ShipCrew;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.ShipPose;

class ShipRecordTest {

    private static final ShipRecord RECORD = new ShipRecord(7, "minecraft:overworld", 3,
            new Cell(20_000_016, 200, 20_000_016), new Cell(11, 2, 5), new Cell(2, 1, 2),
            ShipPose.atCellCentre(100, 64, -40, 0), Heading.EAST, ShipLifecycle.AFLOAT);

    @Test
    void theRecordSurvivesASaveAndLoad() {
        JsonElement saved = ShipRecord.CODEC.encodeStart(JsonOps.INSTANCE, RECORD).getOrThrow();
        assertEquals(RECORD, ShipRecord.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
    }

    @Test
    void theBowTurnsWithThePose() {
        assertEquals(Heading.EAST, RECORD.currentBow());
        assertEquals(Heading.SOUTH, RECORD.withPose(new ShipPose(0, 0, 0, 90)).currentBow());
        assertEquals(Heading.NORTH, RECORD.withPose(new ShipPose(0, 0, 0, 270)).currentBow());
    }

    @Test
    void thePivotIsTheHelmCellCentre() {
        assertEquals(2.5, RECORD.pivot().x());
        assertEquals(1.5, RECORD.pivot().y());
        assertEquals(2.5, RECORD.pivot().z());
    }

    @Test
    void crewNameAndAnchorSurviveASave() {
        ShipRecord r = RECORD.withCrew(ShipCrew.ownedBy(new UUID(3, 4))).withName("Sea Wren").withAnchored(true);
        JsonElement saved = ShipRecord.CODEC.encodeStart(JsonOps.INSTANCE, r).getOrThrow();
        assertEquals(r, ShipRecord.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
        assertTrue(r.withPose(new ShipPose(1, 2, 3, 4)).crew().owned(), "a pose change keeps the crew");
    }

    @Test
    void aRecordSavedBeforeOwnershipReadsAsUnownedAndNotAnchored() {
        JsonObject old = ShipRecord.CODEC.encodeStart(JsonOps.INSTANCE, RECORD).getOrThrow().getAsJsonObject();
        old.remove("crew");
        old.remove("name");
        old.remove("anchored");
        ShipRecord back = ShipRecord.CODEC.parse(JsonOps.INSTANCE, old).getOrThrow();
        assertEquals(ShipCrew.NONE, back.crew());
        assertEquals("", back.name());
        assertFalse(back.anchored());
        assertEquals(RECORD, back);
    }
    @Test
    void anOlderRecordReadsAsTheFirstLayoutWithNoWaterline() {
        assertEquals(1, RECORD.layout(), "the old constructor is the first layout");
        assertTrue(Double.isNaN(RECORD.waterline()));
        JsonObject saved = ShipRecord.CODEC.encodeStart(JsonOps.INSTANCE, RECORD).getOrThrow().getAsJsonObject();
        assertFalse(saved.has("waterline"), "an unknown waterline is not written");
        saved.remove("layout");
        ShipRecord back = ShipRecord.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertEquals(1, back.layout());
        assertTrue(Double.isNaN(back.waterline()));
    }

    @Test
    void theLayoutAndWaterlineSurviveASave() {
        ShipRecord r = new ShipRecord(9, "minecraft:overworld", 4, new Cell(16, 120, 65_552), new Cell(57, 30, 13),
                new Cell(10, 12, 6), ShipPose.atCellCentre(5, 70, 5, 0), Heading.EAST, ShipLifecycle.AFLOAT,
                ShipCrew.NONE, "", true, 2, 62.888);
        JsonElement saved = ShipRecord.CODEC.encodeStart(JsonOps.INSTANCE, r).getOrThrow();
        ShipRecord back = ShipRecord.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertEquals(r, back);
        assertEquals(2, back.layout());
        assertEquals(62.888, back.waterline());
        assertEquals(r.withPose(new ShipPose(1, 2, 3, 4)).waterline(), 62.888, "a pose change keeps the waterline");
        assertEquals(61.0, r.withWaterline(61.0).waterline());
    }

    @Test
    void floodWaterAndSinkingSurviveASaveAndOlderRecordsAreDry() {
        ShipRecord r = RECORD.withFlooding(12.5, 0.75);
        JsonElement saved = ShipRecord.CODEC.encodeStart(JsonOps.INSTANCE, r).getOrThrow();
        ShipRecord back = ShipRecord.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertEquals(12.5, back.flood());
        assertEquals(0.75, back.sunk());
        assertEquals(12.5, back.withPose(new ShipPose(1, 2, 3, 4)).flood(), "a pose change keeps the water");
        JsonObject old = ShipRecord.CODEC.encodeStart(JsonOps.INSTANCE, RECORD).getOrThrow().getAsJsonObject();
        old.remove("flood");
        old.remove("sunk");
        ShipRecord dry = ShipRecord.CODEC.parse(JsonOps.INSTANCE, old).getOrThrow();
        assertEquals(0.0, dry.flood());
        assertEquals(0.0, dry.sunk());
    }
}
