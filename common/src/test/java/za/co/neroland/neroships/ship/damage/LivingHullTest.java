package za.co.neroland.neroships.ship.damage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.hull.Cell;

class LivingHullTest {

    private static final Cell PLANK = new Cell(3, 1, 0);

    private static HullDamage row(int holes) {
        HullDamage d = HullDamage.NONE;
        for (int i = 0; i < holes; i++) {
            d = d.hit(new Cell(i, 0, 0), 2, 1).damage();
        }
        return d;
    }

    @Test
    void aShotHoleClosesInTwoStepsAndLeaksUntilThen() {
        HullDamage d = LivingHull.heal(HullDamage.NONE.hit(PLANK, 2, 1).damage(), c -> true);
        assertTrue(d.holed(PLANK));
        assertSame(HullDamage.NONE, LivingHull.heal(d, c -> true));
    }

    @Test
    void ordinaryWoodStaysAsItIs() {
        HullDamage d = HullDamage.NONE.hit(PLANK, 2, 1).damage();
        assertSame(d, LivingHull.heal(d, c -> false));
        assertSame(HullDamage.NONE, LivingHull.heal(HullDamage.NONE, c -> true));
    }

    @Test
    void holesComeBeforeCracksAndOnlyOneBlockAtATime() {
        Cell crack = new Cell(9, 1, 0);
        HullDamage d = HullDamage.NONE.hit(crack, 1, 1).damage().hit(PLANK, 2, 1).damage();
        d = LivingHull.heal(LivingHull.heal(d, c -> true), c -> true);
        assertFalse(d.holed(PLANK));
        assertTrue(d.marks().containsKey(crack));
        assertSame(HullDamage.NONE, LivingHull.heal(d, c -> true));
    }

    @Test
    void aWideHoleWaitsForARepair() {
        HullDamage wide = row(LivingHull.SMALL_HOLE + 1);
        assertSame(wide, LivingHull.heal(wide, c -> true));
        HullDamage small = row(LivingHull.SMALL_HOLE);
        int steps = 0;
        while (small.any()) {
            small = LivingHull.heal(small, c -> true);
            steps++;
        }
        assertEquals(2 * LivingHull.SMALL_HOLE, steps);
    }
}
