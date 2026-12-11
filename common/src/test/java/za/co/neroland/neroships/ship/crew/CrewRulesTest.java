package za.co.neroland.neroships.ship.crew;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class CrewRulesTest {

    private static final UUID OWNER = new UUID(0, 1);
    private static final UUID CAPTAIN = new UUID(0, 2);
    private static final UUID HAND = new UUID(0, 3);
    private static final UUID STRANGER = new UUID(0, 4);
    private static final ShipCrew SHIP = ShipCrew.ownedBy(OWNER).with(CAPTAIN, Role.CAPTAIN).crew()
            .with(HAND, Role.CREW).crew();

    @Test
    void ownerAndCaptainsCommandTheShip() {
        for (UUID p : new UUID[] {OWNER, CAPTAIN}) {
            assertTrue(CrewRules.mayPilot(SHIP, p, false));
            assertTrue(CrewRules.mayAnchor(SHIP, p, false));
            assertTrue(CrewRules.mayMoor(SHIP, p, false));
            assertTrue(CrewRules.mayEdit(SHIP, p, false));
            assertTrue(CrewRules.mayOpenContainers(SHIP, p, false));
        }
        for (UUID p : new UUID[] {HAND, STRANGER}) {
            assertFalse(CrewRules.mayPilot(SHIP, p, false));
            assertFalse(CrewRules.mayAnchor(SHIP, p, false));
            assertFalse(CrewRules.mayMoor(SHIP, p, false));
            assertFalse(CrewRules.mayEdit(SHIP, p, false));
        }
    }

    @Test
    void crewOpenContainersAndStrangersDoNot() {
        assertTrue(CrewRules.mayOpenContainers(SHIP, HAND, false));
        assertTrue(CrewRules.mayUseBlocks(SHIP, HAND, false));
        assertFalse(CrewRules.mayOpenContainers(SHIP, STRANGER, false));
    }

    @Test
    void publicBoardingDecidesWhetherStrangersUseOtherBlocks() {
        assertTrue(CrewRules.mayUseBlocks(SHIP, STRANGER, false));
        ShipCrew closed = SHIP.withPublicBoarding(false);
        assertFalse(CrewRules.mayUseBlocks(closed, STRANGER, false));
        assertTrue(CrewRules.mayUseBlocks(closed, HAND, false));
        assertFalse(CrewRules.mayOpenContainers(closed, STRANGER, false));
    }

    @Test
    void onlyTheOwnerManagesAndOnlyAnUnownedShipIsClaimed() {
        assertTrue(CrewRules.mayManageRoles(SHIP, OWNER, false));
        assertFalse(CrewRules.mayManageRoles(SHIP, CAPTAIN, false));
        assertFalse(CrewRules.mayManageRoles(ShipCrew.NONE, STRANGER, false));
        assertFalse(CrewRules.mayClaim(SHIP));
        assertTrue(CrewRules.mayClaim(ShipCrew.NONE));
    }

    @Test
    void anUnownedShipIsOpenToEveryone() {
        assertTrue(CrewRules.mayPilot(ShipCrew.NONE, STRANGER, false));
        assertTrue(CrewRules.mayOpenContainers(ShipCrew.NONE, STRANGER, false));
        assertTrue(CrewRules.mayEdit(ShipCrew.NONE, STRANGER, false));
    }

    @Test
    void operatorsPassEverything() {
        ShipCrew closed = SHIP.withPublicBoarding(false);
        assertTrue(CrewRules.mayPilot(closed, STRANGER, true));
        assertTrue(CrewRules.mayEdit(closed, STRANGER, true));
        assertTrue(CrewRules.mayOpenContainers(closed, STRANGER, true));
        assertTrue(CrewRules.mayManageRoles(closed, STRANGER, true));
    }
}
