package za.co.neroland.neroships.ship.crew;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

class ShipCrewTest {

    private static final UUID OWNER = new UUID(0, 1);
    private static final UUID ANNA = new UUID(0, 2);
    private static final UUID BEN = new UUID(0, 3);

    @Test
    void aNewShipBelongsToItsLauncherWithNobodyListed() {
        ShipCrew c = ShipCrew.ownedBy(OWNER);
        assertTrue(c.owned());
        assertEquals(Role.OWNER, c.roleOf(OWNER));
        assertEquals(Role.NONE, c.roleOf(ANNA));
        assertTrue(c.publicBoarding());
        assertFalse(ShipCrew.NONE.owned());
    }

    @Test
    void addingMovesAPlayerBetweenListsAndReportsWhatHappened() {
        ShipCrew c = ShipCrew.ownedBy(OWNER);
        ShipCrew.Change a = c.with(ANNA, Role.CREW);
        assertEquals(ShipCrew.Outcome.ADDED, a.outcome());
        assertEquals(Role.CREW, a.crew().roleOf(ANNA));
        assertEquals(ShipCrew.Outcome.ALREADY, a.crew().with(ANNA, Role.CREW).outcome());
        ShipCrew promoted = a.crew().with(ANNA, Role.CAPTAIN).crew();
        assertEquals(Role.CAPTAIN, promoted.roleOf(ANNA));
        assertFalse(promoted.crew().contains(ANNA));
        assertEquals(ShipCrew.Outcome.IS_OWNER, promoted.with(OWNER, Role.CAPTAIN).outcome());
        assertEquals(Role.NONE, promoted.without(ANNA).roleOf(ANNA));
    }

    @Test
    void listsAreCappedAndAFullListRefuses() {
        ShipCrew c = ShipCrew.ownedBy(OWNER);
        for (int i = 0; i < ShipCrew.MAX_CAPTAINS; i++) {
            c = c.with(new UUID(1, i), Role.CAPTAIN).crew();
        }
        assertEquals(ShipCrew.MAX_CAPTAINS, c.captains().size());
        assertEquals(ShipCrew.Outcome.FULL, c.with(BEN, Role.CAPTAIN).outcome());
        List<UUID> many = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            many.add(new UUID(2, i));
        }
        ShipCrew damaged = new ShipCrew(Optional.of(OWNER), many, many, true);
        assertEquals(ShipCrew.MAX_CAPTAINS, damaged.captains().size());
        assertTrue(damaged.crew().size() <= ShipCrew.MAX_CREW);
        for (UUID u : damaged.crew()) {
            assertFalse(damaged.captains().contains(u), "nobody on both lists");
        }
    }

    @Test
    void theOwnerIsNeverOnAList() {
        ShipCrew c = new ShipCrew(Optional.of(OWNER), List.of(OWNER, ANNA, ANNA), List.of(OWNER, ANNA, BEN), true);
        assertEquals(List.of(ANNA), c.captains());
        assertEquals(List.of(BEN), c.crew());
    }

    @Test
    void erasingTheOwnerLeavesAnUnownedShipWithEmptyLists() {
        ShipCrew c = ShipCrew.ownedBy(OWNER).with(ANNA, Role.CAPTAIN).crew().with(BEN, Role.CREW).crew()
                .withPublicBoarding(false);
        ShipCrew erased = c.erase(OWNER);
        assertFalse(erased.owned());
        assertTrue(erased.captains().isEmpty());
        assertTrue(erased.crew().isEmpty());
        ShipCrew withoutBen = c.erase(BEN);
        assertTrue(withoutBen.owned());
        assertFalse(withoutBen.mentions(BEN));
        assertTrue(withoutBen.mentions(ANNA));
    }

    @Test
    void claimingStartsFreshLists() {
        ShipCrew claimed = ShipCrew.NONE.claimedBy(ANNA);
        assertEquals(Role.OWNER, claimed.roleOf(ANNA));
        assertTrue(claimed.captains().isEmpty());
    }

    @Test
    void theCrewSurvivesASaveAndAnOldFileReadsAsUnowned() {
        ShipCrew c = ShipCrew.ownedBy(OWNER).with(ANNA, Role.CAPTAIN).crew().with(BEN, Role.CREW).crew()
                .withPublicBoarding(false);
        JsonElement saved = ShipCrew.CODEC.encodeStart(JsonOps.INSTANCE, c).getOrThrow();
        assertEquals(c, ShipCrew.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow());
        assertEquals(ShipCrew.NONE, ShipCrew.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow());
    }
}
