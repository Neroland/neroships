package za.co.neroland.neroships.ship.damage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.hull.Cell;

class HullDamageTest {

    private static final Cell PLANK = new Cell(3, 1, 0);

    @Test
    void aBlockCracksBeforeItGivesWay() {
        HullDamage.Hit first = HullDamage.NONE.hit(PLANK, 2, 2);
        assertEquals(HullDamage.Outcome.CRACKED, first.outcome());
        assertFalse(first.damage().holed(PLANK));
        HullDamage.Hit second = first.damage().hit(PLANK, 2, 2);
        assertEquals(HullDamage.Outcome.HOLED, second.outcome());
        assertTrue(second.damage().holed(PLANK));
        assertEquals(1, second.damage().holes());
        assertEquals(HullDamage.Outcome.NONE, second.damage().hit(PLANK, 2, 2).outcome());
    }

    @Test
    void mendingTakesTheMarksNearbyAndNothingElse() {
        HullDamage d = HullDamage.NONE.hit(PLANK, 4, 2).damage().hit(new Cell(9, 1, 0), 2, 2).damage();
        HullDamage left = d.mend(new Cell(4, 1, 0), 1);
        assertFalse(left.holed(PLANK));
        assertTrue(left.any());
        assertSame(left, left.mend(new Cell(4, 1, 0), 1));
        assertSame(HullDamage.NONE, left.without(new Cell(9, 1, 0)));
    }

    @Test
    void damageSurvivesTheSaveAndIsCapped() {
        HullDamage d = HullDamage.NONE;
        for (int i = 0; i < HullDamage.MAX_MARKS + 20; i++) {
            d = d.hit(new Cell(i, 0, 0), 2, 1).damage();
        }
        assertEquals(HullDamage.MAX_MARKS, d.marks().size());
        JsonElement json = HullDamage.CODEC.encodeStart(JsonOps.INSTANCE, d).result().orElseThrow();
        assertEquals(d, HullDamage.CODEC.parse(JsonOps.INSTANCE, json).result().orElseThrow());
    }
}
