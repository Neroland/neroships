package za.co.neroland.neroships.ship.buoyancy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShipMassTest {

    @Test
    void theClassesRiseFromAirToMetal() {
        double last = -1;
        for (MassClass c : MassClass.values()) {
            assertTrue(c.tonnes() > last, c + " should weigh more than the class before it");
            last = c.tonnes();
        }
        assertEquals(0.0, MassClass.NONE.tonnes());
        assertTrue(MassClass.LIGHT.tonnes() < 1.0 && MassClass.MEDIUM.tonnes() < 1.0, "wool and wood float");
        assertTrue(MassClass.HEAVY.tonnes() > 1.0, "stone sinks");
    }

    @Test
    void blocksAndCargoAddUp() {
        ShipMass m = new ShipMass.Builder().add(MassClass.MEDIUM).add(MassClass.MEDIUM).add(MassClass.HEAVY)
                .add(MassClass.NONE).build(ShipMass.cargoOf(10));
        assertEquals(3.0, m.structure(), 1.0e-9);
        assertEquals(0.2, m.cargo(), 1.0e-9);
        assertEquals(3, m.blocks(), "air is not a block");
        assertEquals(3.2, m.total(1.0), 1.0e-9);
        assertEquals(6.4, m.total(2.0), 1.0e-9);
        assertEquals(3.5, m.withCargo(0.5).total(1.0), 1.0e-9);
    }

    @Test
    void cargoIsTwentyKilogramsAFilledSlot() {
        assertEquals(0.0, ShipMass.cargoOf(0));
        assertEquals(ShipMass.TONNES_PER_FILLED_SLOT * 27, ShipMass.cargoOf(27), 1.0e-12);
        assertEquals(0.0, ShipMass.cargoOf(-4), "a negative count is no cargo");
    }

    @Test
    void aNegativeMassIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new ShipMass(-1, 0, 0));
    }
}
