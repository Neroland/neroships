package za.co.neroland.neroships.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerolandcore.data.ErasureConformance;
import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.crew.Role;
import za.co.neroland.neroships.ship.crew.ShipCrew;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.JournalMachine;
import za.co.neroland.neroships.ship.transfer.ShipJournal;
import za.co.neroland.neroships.ship.voyage.Ferry;
import za.co.neroland.neroships.ship.voyage.Stop;
import za.co.neroland.neroships.ship.voyage.Voyage;

class ShipDataErasureTest {

    private static final UUID OWNER = new UUID(7, 1);
    private static final UUID HAND = new UUID(7, 2);
    private static final UUID OTHER_OWNER = new UUID(7, 3);

    private static ShipRecord ship(int id, ShipCrew crew) {
        return new ShipRecord(id, "minecraft:overworld", id, new Cell(id * 64, 0, 0), new Cell(11, 5, 5),
                new Cell(2, 1, 2), ShipPose.atCellCentre(0, 64, 0, 0), Heading.EAST, ShipLifecycle.AFLOAT, crew, "",
                true);
    }

    private static final Voyage VOYAGE = Voyage.EMPTY.with(new Stop("minecraft:overworld", new Cell(1, 2, 3), "Pier"));
    private static final Ferry FERRY = new Ferry(true, 25);

    private static ShipStore seeded() {
        ShipStore store = new ShipStore();
        store.put(ship(1, ShipCrew.ownedBy(OWNER).with(HAND, Role.CAPTAIN).crew()).withName("First"));
        store.put(ship(2, ShipCrew.ownedBy(OTHER_OWNER).with(OWNER, Role.CREW).crew().with(HAND, Role.CREW).crew())
                .withName("Second"));
        store.setVoyage(1, VOYAGE);
        store.setVoyage(2, VOYAGE);
        store.setFerry(1, FERRY);
        store.setFerry(2, FERRY);
        return store;
    }

    @Test
    void coreErasureConformancePasses() {
        ShipStore store = seeded();
        ShipData.init();
        ShipData.useDetachedForTest(store);
        try {
            ErasureConformance.create().probe("neroships:ships", store::mentions).verify(null, OWNER);
            assertFalse(store.mentions(OWNER));
            ShipCrew first = store.ship(1).orElseThrow().crew();
            assertFalse(first.owned(), "the erased owner's ship is unowned and claimable");
            assertFalse(first.mentions(HAND), "the erased owner's choices about others are gone too");
            assertEquals("", store.ship(1).orElseThrow().name(), "the erased owner's ship name is gone");
            assertEquals("Second", store.ship(2).orElseThrow().name(), "another owner's ship keeps its name");
            assertTrue(store.voyage(1).isEmpty(), "the erased owner's route is gone");
            assertEquals(VOYAGE, store.voyage(2), "another owner's ship keeps its route");
            assertEquals(Ferry.CLOSED, store.ferry(1), "the erased owner's ferry service is gone");
            assertEquals(FERRY, store.ferry(2), "another owner's ship keeps its ferry service");
            ShipCrew second = store.ship(2).orElseThrow().crew();
            assertEquals(Role.OWNER, second.roleOf(OTHER_OWNER));
            assertEquals(Role.CREW, second.roleOf(HAND), "bystanders keep their roles");
        } finally {
            ShipData.useDetachedForTest(null);
        }
    }

    /** A journey cut short holds the ship twice, here and there: both copies are scrubbed, and neither plot is given. */
    @Test
    void aJourneyUnderWayIsErasedAtBothEnds() {
        ShipStore store = seeded();
        ShipRecord here = store.ship(1).orElseThrow();
        ShipRecord there = here.moved("minecraft:the_end", 5, new Cell(320, 0, 0), here.layout(),
                ShipPose.atCellCentre(0, 290, 0, 0));
        ShipJournal open = new ShipJournal(JournalMachine.Kind.JOURNEY, JournalMachine.Phase.PREPARED, here,
                Optional.of(there), List.of());
        assertEquals(open, ShipJournal.CODEC.parse(NbtOps.INSTANCE,
                ShipJournal.CODEC.encodeStart(NbtOps.INSTANCE, open).result().orElseThrow()).result().orElseThrow());
        store.setJournal(open);
        for (int i = 0; i < 5; i++) {
            store.put(ship(10 + i, ShipCrew.NONE));
        }
        ShipData.useDetachedForTest(store);
        try {
            store.erase(OWNER);
            assertFalse(store.mentions(OWNER), "both ends of the journey forget the owner");
        } finally {
            ShipData.useDetachedForTest(null);
        }
    }

    @Test
    void exportListsOnlyTheRequestersShips() {
        ShipStore store = seeded();
        ShipData.useDetachedForTest(store);
        try {
            assertNotNull(ShipData.export(null, HAND));
            assertTrue(ShipData.export(null, HAND).toString().contains("captain"));
            assertFalse(ShipData.export(null, HAND).toString().contains(OWNER.toString()));
            assertNull(ShipData.export(null, new UUID(99, 99)));
        } finally {
            ShipData.useDetachedForTest(null);
        }
    }

    @Test
    void erasingTheJournalsCopyToo() {
        ShipStore store = new ShipStore();
        assertEquals(0, store.erase(OWNER));
        store.put(ship(3, ShipCrew.ownedBy(OWNER)));
        assertEquals(1, store.erase(OWNER));
        assertEquals(0, store.erase(OWNER));
        assertTrue(store.shipsOf(OWNER).isEmpty());
    }
}
