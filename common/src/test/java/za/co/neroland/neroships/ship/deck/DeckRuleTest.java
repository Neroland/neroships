package za.co.neroland.neroships.ship.deck;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Box3;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;

class DeckRuleTest {

    private static final Point3 PIVOT = new Point3(1.5, 1.5, 1.5);
    private static final Cell SIZE = new Cell(5, 3, 3);
    /** Pivot at (100.5, 64.5, 200.5): the deck (ship y 0) is world y 63..64. */
    private static final ShipTransform AT_REST = new ShipTransform(new ShipPose(100.5, 64.5, 200.5, 0), PIVOT);

    /** A player-sized box with its feet at {@code (x, y, z)}. */
    private static Box3 player(double x, double y, double z) {
        return new Box3(x - 0.3, y, z - 0.3, x + 0.3, y + 1.8, z + 0.3);
    }

    @Test
    void standingOnTheDeckIsSupported() {
        FakeDeck deck = new FakeDeck().deck(5, 3);
        assertTrue(DeckRule.supported(AT_REST, SIZE, player(100.5, 64.0, 200.5), deck));
        assertTrue(DeckRule.aboard(true, AT_REST, SIZE, player(100.5, 64.0, 200.5), deck));
    }

    @Test
    void aJumpStillRidesButAHighFallDoesNot() {
        FakeDeck deck = new FakeDeck().deck(5, 3);
        Box3 midJump = player(100.5, 65.2, 200.5);
        assertFalse(DeckRule.supported(AT_REST, SIZE, midJump, deck));
        assertTrue(DeckRule.aboard(false, AT_REST, SIZE, midJump, deck));
        assertFalse(DeckRule.aboard(false, AT_REST, SIZE, player(100.5, 67.5, 200.5), deck));
    }

    @Test
    void aPassengerIsOnBoardThoughTheirClientDrawsTheDeckALittleHigher() {
        FakeDeck deck = new FakeDeck().deck(5, 3);
        Box3 onASwell = player(100.5, 64.4, 200.5);
        assertFalse(DeckRule.aboard(true, AT_REST, SIZE, onASwell, deck));
        assertTrue(DeckRule.onBoard(true, AT_REST, SIZE, onASwell, deck));
        assertTrue(DeckRule.onBoard(true, AT_REST, SIZE, player(100.5, 63.7, 200.5), deck));
        assertFalse(DeckRule.onBoard(true, AT_REST, SIZE, player(100.5, 66.0, 200.5), deck), "on a bridge above");
        assertFalse(DeckRule.onBoard(true, AT_REST, SIZE, player(110.5, 64.0, 200.5), deck), "on the quay");
    }

    @Test
    void standingOnSomethingElseAboveTheDeckDoesNotRide() {
        FakeDeck deck = new FakeDeck().deck(5, 3);
        // On a bridge two blocks above the deck: on the ground, but not on the ship.
        assertFalse(DeckRule.aboard(true, AT_REST, SIZE, player(100.5, 66.0, 200.5), deck));
    }

    @Test
    void aFittingBesideTheFeetIsNotSupport() {
        // Only a fitting, no deck: ship cell (0, 1, 1) is world (99..100, 64..65, 200..201).
        FakeDeck fitting = new FakeDeck().solid(0, 1, 1);
        Box3 beside = new Box3(100.0, 64.0, 200.2, 100.6, 65.8, 200.8);
        assertFalse(DeckRule.supported(AT_REST, SIZE, beside, fitting));
        assertFalse(DeckGeometry.touches(AT_REST, SIZE, beside, fitting));
        // Standing on it is.
        assertTrue(DeckRule.supported(AT_REST, SIZE, player(99.5, 65.0, 200.5), fitting));
    }

    @Test
    void offTheEdgeIsNotSupported() {
        FakeDeck deck = new FakeDeck().deck(5, 3);
        // The deck spans world x 99..104; a player whose box ends at 98.9 is off it.
        assertFalse(DeckRule.supported(AT_REST, SIZE, player(98.6, 64.0, 200.5), deck));
    }

    @Test
    void aTurnedDeckStillHoldsAPlayerOnItsCentreLine() {
        FakeDeck deck = new FakeDeck().deck(5, 3);
        for (double yaw : new double[] {10, 45, 77.5, 180, 300}) {
            ShipTransform t = new ShipTransform(new ShipPose(100.5, 64.5, 200.5, yaw), PIVOT);
            Point3 onDeck = t.toWorld(new Point3(3.5, 1.0, 1.5));
            assertTrue(DeckRule.supported(t, SIZE, player(onDeck.x(), onDeck.y(), onDeck.z()), deck),
                    "yaw " + yaw);
        }
    }

    /** The ship's world boxes that overlap {@code entity}. */
    private static List<Box3> boxesAt(FakeDeck deck, Box3 entity) {
        List<Box3> out = new ArrayList<>();
        DeckGeometry.forEachWorldBox(AT_REST, SIZE, entity, deck, out::add);
        return out;
    }

    @Test
    void feetSunkIntoTheDeckBelongOnItsTop() {
        FakeDeck deck = new FakeDeck().deck(5, 3);
        // Fell for a few ticks before the deck arrived: the feet are 0.6 into the deck (top at 64).
        Box3 sunk = player(100.5, 63.4, 200.5);
        assertEquals(64.0, DeckRule.sunkFeetTop(sunk, boxesAt(deck, sunk), DeckRule.BOARD_LIFT), 1.0e-9);
    }

    @Test
    void standingOnTheDeckOrBesideAFittingIsNotSunk() {
        FakeDeck deck = new FakeDeck().deck(5, 3).solid(0, 1, 1);
        Box3 standing = player(100.5, 64.0, 200.5);
        assertTrue(Double.isNaN(DeckRule.sunkFeetTop(standing, boxesAt(deck, standing), DeckRule.BOARD_LIFT)));
        // Beside the fitting at (0, 1, 1), which starts at the feet: not a floor the feet sank into.
        Box3 beside = new Box3(100.0, 64.0, 200.2, 100.6, 65.8, 200.8);
        assertTrue(Double.isNaN(DeckRule.sunkFeetTop(beside, boxesAt(deck, beside), DeckRule.BOARD_LIFT)));
    }

    @Test
    void feetFarBelowTheDeckAreNotLifted() {
        FakeDeck deck = new FakeDeck().deck(5, 3);
        // Already 1.5 under the deck top: fallen through, too far to lift.
        Box3 below = player(100.5, 62.5, 200.5);
        assertTrue(Double.isNaN(DeckRule.sunkFeetTop(below, boxesAt(deck, below), DeckRule.BOARD_LIFT)));
    }
}
