package za.co.neroland.neroships.ship.fitting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.crew.Role;

class LogLinesTest {

    private static LogLines.Ship ship(String name, Role role, boolean anchored, boolean moving, boolean flooding,
            boolean transfer, double tonnes) {
        return new LogLines.Ship(name, role, anchored, moving, flooding, transfer, tonnes);
    }

    @Test
    void statusFollowsItsPriority() {
        assertEquals(LogLines.Status.IN_TRANSFER, LogLines.status(ship("a", Role.OWNER, true, true, true, true, 1)));
        assertEquals(LogLines.Status.TAKING_ON_WATER,
                LogLines.status(ship("a", Role.OWNER, true, true, true, false, 1)));
        assertEquals(LogLines.Status.ANCHORED, LogLines.status(ship("a", Role.OWNER, true, true, false, false, 1)));
        assertEquals(LogLines.Status.UNDER_WAY, LogLines.status(ship("a", Role.OWNER, false, true, false, false, 1)));
        assertEquals(LogLines.Status.AT_REST, LogLines.status(ship("a", Role.OWNER, false, false, false, false, 1)));
        for (LogLines.Status s : LogLines.Status.values()) {
            assertTrue(s.langKey().startsWith("neroships.log.status."));
        }
    }

    @Test
    void onlyTheReadersOwnShipsAreListed() {
        LogLines.Page page = LogLines.page(List.of(
                ship("Sea Wren", Role.OWNER, true, false, false, false, 12.4),
                ship("Stranger", Role.NONE, false, false, false, false, 3),
                ship(null, Role.CREW, false, true, false, false, Double.NaN),
                ship("Odd", null, false, false, false, false, 1)));
        assertEquals(2, page.lines().size());
        assertEquals(0, page.more());
        LogLines.Line first = page.lines().get(0);
        assertEquals("Sea Wren", first.name());
        assertEquals("neroships.role.owner", first.roleKey());
        assertEquals(LogLines.Status.ANCHORED, first.status());
        assertEquals(12, first.tonnes());
        LogLines.Line second = page.lines().get(1);
        assertEquals("", second.name());
        assertEquals(-1, second.tonnes());
        assertEquals(LogLines.Status.UNDER_WAY, second.status());
    }

    @Test
    void aLongFleetIsCutWithACount() {
        List<LogLines.Ship> ships = new ArrayList<>();
        for (int i = 0; i < LogLines.MAX_LINES + 3; i++) {
            ships.add(ship("s" + i, Role.CAPTAIN, false, false, false, false, i));
        }
        LogLines.Page page = LogLines.page(ships);
        assertEquals(LogLines.MAX_LINES, page.lines().size());
        assertEquals(3, page.more());
        assertTrue(LogLines.page(List.of()).empty());
    }
}
