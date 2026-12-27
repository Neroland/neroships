package za.co.neroland.neroships.ship.freight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.voyage.Stop;
import za.co.neroland.neroships.ship.voyage.Voyage;

/** What needs no place on the map; {@code LegacyFreightLedgerTest} has the rest. */
class FreightRulesTest {

    @Test
    void theHomeBerthIsOneOfHerBerths() {
        Stop home = new Stop("minecraft:overworld", new Cell(1, 64, 1), "Home");
        Stop pier = new Stop("space:mars", new Cell(5, 64, 5), "Pier");
        assertEquals(List.of(pier, home), Voyage.EMPTY.withHome(Optional.of(home)).with(pier).berths());
        assertTrue(Voyage.EMPTY.berths().isEmpty());
    }

    @Test
    void theCarrierNoteIsTheShipsNumber() {
        assertEquals(17, FreightRules.ship(FreightRules.carrier(17)));
        assertEquals(0, FreightRules.ship(""));
        assertEquals(0, FreightRules.ship("ship/x"));
    }
}
