package za.co.neroland.neroships.ship.transfer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.transfer.JournalMachine.Kind;
import za.co.neroland.neroships.ship.transfer.JournalMachine.Phase;
import za.co.neroland.neroships.ship.transfer.JournalMachine.RecordOutcome;
import za.co.neroland.neroships.ship.transfer.JournalMachine.Recovery;

class JournalMachineTest {

    @Test
    void phasesOnlyMoveForwardOneStepAtATime() {
        assertEquals(Phase.COPIED, JournalMachine.next(Phase.PREPARED));
        assertEquals(Phase.CLEARED, JournalMachine.next(Phase.COPIED));
        assertNull(JournalMachine.next(Phase.CLEARED));
        for (Phase from : Phase.values()) {
            for (Phase to : Phase.values()) {
                assertEquals(JournalMachine.next(from) == to, JournalMachine.canAdvance(from, to),
                        from + " -> " + to);
            }
            assertFalse(JournalMachine.canAdvance(from, null));
        }
    }

    @Test
    void onlyAClearedEntryIsCompletedEverythingEarlierRollsBack() {
        for (Kind k : new Kind[] {Kind.LAUNCH, Kind.MOOR}) {
            assertEquals(Recovery.ROLL_BACK, JournalMachine.recoveryFor(k, Phase.PREPARED));
            assertEquals(Recovery.ROLL_BACK, JournalMachine.recoveryFor(k, Phase.COPIED));
            assertEquals(Recovery.COMPLETE, JournalMachine.recoveryFor(k, Phase.CLEARED));
        }
    }

    @Test
    void aJourneyIsCompletedOnceThePeopleAreAcross() {
        assertEquals(Recovery.ROLL_BACK, JournalMachine.recoveryFor(Kind.JOURNEY, Phase.PREPARED));
        assertEquals(Recovery.COMPLETE, JournalMachine.recoveryFor(Kind.JOURNEY, Phase.COPIED));
        assertEquals(Recovery.COMPLETE, JournalMachine.recoveryFor(Kind.JOURNEY, Phase.CLEARED));
        // Whichever way it ends she is afloat, in one of the two plots.
        assertEquals(RecordOutcome.AFLOAT, JournalMachine.outcome(Kind.JOURNEY, Recovery.COMPLETE));
        assertEquals(RecordOutcome.AFLOAT, JournalMachine.outcome(Kind.JOURNEY, Recovery.ROLL_BACK));
    }

    @Test
    void exactlyOneCopySurvivesEveryEnding() {
        // Launch completed or mooring rolled back: the ship is afloat in its plot.
        assertEquals(RecordOutcome.AFLOAT, JournalMachine.outcome(Kind.LAUNCH, Recovery.COMPLETE));
        assertEquals(RecordOutcome.AFLOAT, JournalMachine.outcome(Kind.MOOR, Recovery.ROLL_BACK));
        // Launch rolled back or mooring completed: the blocks are in the world and the record goes.
        assertEquals(RecordOutcome.REMOVED, JournalMachine.outcome(Kind.LAUNCH, Recovery.ROLL_BACK));
        assertEquals(RecordOutcome.REMOVED, JournalMachine.outcome(Kind.MOOR, Recovery.COMPLETE));
        for (Kind k : Kind.values()) {
            for (Recovery r : Recovery.values()) {
                assertEquals(JournalMachine.outcome(k, r) == RecordOutcome.REMOVED,
                        JournalMachine.releasesPlot(k, r));
            }
        }
    }

    @Test
    void openTransfersMarkTheRecord() {
        assertEquals(ShipLifecycle.LAUNCHING, JournalMachine.openState(Kind.LAUNCH));
        assertEquals(ShipLifecycle.MOORING, JournalMachine.openState(Kind.MOOR));
        assertEquals(ShipLifecycle.TRAVELLING, JournalMachine.openState(Kind.JOURNEY));
        assertTrue(JournalMachine.canAdvance(Phase.PREPARED, Phase.COPIED));
    }
}
