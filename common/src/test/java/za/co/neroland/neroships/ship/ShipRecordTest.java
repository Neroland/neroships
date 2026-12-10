package za.co.neroland.neroships.ship;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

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
}
