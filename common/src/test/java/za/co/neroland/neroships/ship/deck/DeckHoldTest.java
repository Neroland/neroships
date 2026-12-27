package za.co.neroland.neroships.ship.deck;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.deck.DeckHold.Step;
import za.co.neroland.neroships.ship.pose.Point3;

class DeckHoldTest {

    private static DeckHold hold() {
        return new DeckHold(new Point3(2, 1, 3));
    }

    @Test
    void aPlayerWithoutTheShipIsPutBackAsOftenAsTheyFall() {
        DeckHold hold = hold();
        for (int i = 0; i < 100; i++) {
            assertEquals(Step.KEEP, hold.tick(0.5, false, false, false));
            assertEquals(Step.LIFT, hold.tick(1.5, false, true, false));
        }
    }

    @Test
    void standingAndSmallStepsAreLeftAlone() {
        DeckHold hold = hold();
        assertEquals(Step.KEEP, hold.tick(0, true, true, false));
        assertEquals(Step.KEEP, hold.tick(3, true, false, false), "walked down onto a quay");
        assertEquals(Step.KEEP, hold.tick(2, false, true, true), "a jump down to the deck below");
        assertEquals(Step.KEEP, hold.tick(-1, false, true, true), "a jump");
    }

    @Test
    void itEndsOnceThePlayerHasStoodForAWhile() {
        DeckHold hold = hold();
        for (int i = 1; i < DeckHold.SETTLED; i++) {
            assertEquals(Step.KEEP, hold.tick(0, true, true, true));
        }
        assertEquals(Step.LIFT, hold.tick(4, false, false, true));
        for (int i = 1; i < DeckHold.SETTLED; i++) {
            assertEquals(Step.KEEP, hold.tick(0, true, true, true));
        }
        assertEquals(Step.DONE, hold.tick(0, true, true, true));
    }

    @Test
    void somebodyWhoMeansToLeaveMayGo() {
        DeckHold hold = hold();
        for (int i = 0; i < DeckHold.LIFTS; i++) {
            assertEquals(Step.LIFT, hold.tick(2, false, false, true));
        }
        assertEquals(Step.DONE, hold.tick(2, false, false, true));
    }

    @Test
    void itDoesNotWaitForever() {
        DeckHold hold = hold();
        for (int i = 0; i < DeckHold.LONGEST; i++) {
            assertEquals(Step.KEEP, hold.tick(0, true, true, false));
        }
        assertEquals(Step.DONE, hold.tick(0, true, true, false));
    }
}
