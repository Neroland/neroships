package za.co.neroland.neroships.ship.motion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;

class MoveRuleTest {

    /** A 5 x 3 deck one block high (x 0..4, z 0..2), helm in the middle; it floats with its deck at y = 1. */
    private static final MoveRule.Hull DECK;
    private static final Point3 PIVOT = new Point3(2.5, 0.5, 1.5);

    static {
        List<Cell> cells = new ArrayList<>();
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 3; z++) {
                cells.add(new Cell(x, 0, z));
            }
        }
        DECK = MoveRule.Hull.of(cells);
    }

    /** The deck's pivot at world (px + 0.5, 1.5, pz + 0.5), so the deck spans x px-2..px+2, z pz-1..pz+1. */
    private static ShipPose at(double px, double pz, double yaw) {
        return new ShipPose(px + 0.5, 1.5, pz + 0.5, yaw);
    }

    @Test
    void openWaterIsClear() {
        FakeProbe sea = new FakeProbe(3);
        assertEquals(MoveRule.Verdict.CLEAR, MoveRule.check(DECK, PIVOT, at(0, 0, 0), 1, sea));
        assertEquals(MoveRule.Verdict.CLEAR, MoveRule.check(DECK, PIVOT, at(0, 0, 37.5), 3, sea));
    }

    @Test
    void touchingAWallIsNotACollision() {
        // The deck's east face at x = 3.0 touches a wall whose west face is at x = 3.0.
        FakeProbe sea = new FakeProbe(3).wallX(3, -5, 5, 1, 3);
        assertEquals(MoveRule.Verdict.CLEAR, MoveRule.check(DECK, PIVOT, at(0, 0, 0), 1, sea));
    }

    @Test
    void blockedByWall() {
        FakeProbe sea = new FakeProbe(3).wallX(4, -5, 5, 1, 3);
        ShipPose from = at(0, 0, 0);
        ShipPose to = at(1.2, 0, 0);
        assertEquals(MoveRule.Verdict.BLOCKED, MoveRule.check(DECK, PIVOT, to, 1, sea));
        MoveRule.Outcome out = MoveRule.resolve(DECK, PIVOT, from, to, 1, sea);
        assertEquals(MoveRule.Kind.NONE, out.kind());
        assertEquals(from, out.pose());
        assertEquals(MoveRule.Verdict.BLOCKED, out.steered());
        assertFalse(out.translated());
    }

    @Test
    void wallBelowTheHullBottomDoesNotBlock() {
        // A solid block in the water under the hull's footprint, one below the deck: it does not reach the deck.
        FakeProbe sea = new FakeProbe(3).solid(0, -1, 0);
        assertEquals(MoveRule.Verdict.CLEAR, MoveRule.check(DECK, PIVOT, at(0, 0, 0), 1, sea));
    }

    @Test
    void blockedByShallowWater() {
        FakeProbe sea = new FakeProbe(3).shallow(3, 0, 1);
        // Needs two blocks of water: the column at x = 3 has one.
        assertEquals(MoveRule.Verdict.CLEAR, MoveRule.check(DECK, PIVOT, at(0, 0, 0), 2, sea));
        assertEquals(MoveRule.Verdict.SHALLOW, MoveRule.check(DECK, PIVOT, at(1, 0, 0), 2, sea));
        assertEquals(MoveRule.Verdict.CLEAR, MoveRule.check(DECK, PIVOT, at(1, 0, 0), 1, sea));
        MoveRule.Outcome out = MoveRule.resolve(DECK, PIVOT, at(0, 0, 0), at(1, 0, 0), 2, sea);
        assertEquals(MoveRule.Kind.NONE, out.kind());
    }

    @Test
    void dryLandIsShallow() {
        FakeProbe land = new FakeProbe(0);
        assertEquals(MoveRule.Verdict.SHALLOW, MoveRule.check(DECK, PIVOT, at(0, 0, 0), 1, land));
        assertEquals(MoveRule.Verdict.CLEAR, MoveRule.check(DECK, PIVOT, at(0, 0, 0), 0, land));
    }

    @Test
    void unloadedBlocks() {
        FakeProbe sea = new FakeProbe(3).unloaded(4, 0);
        assertEquals(MoveRule.Verdict.CLEAR, MoveRule.check(DECK, PIVOT, at(0, 0, 0), 1, sea));
        assertEquals(MoveRule.Verdict.UNLOADED, MoveRule.check(DECK, PIVOT, at(2, 0, 0), 1, sea));
        MoveRule.Outcome out = MoveRule.resolve(DECK, PIVOT, at(1, 0, 0), at(2, 0, 0), 1, sea);
        assertEquals(MoveRule.Kind.NONE, out.kind());
        assertEquals(MoveRule.Verdict.UNLOADED, out.steered());
    }

    @Test
    void slidesAlongAWallItMeetsAtAnAngle() {
        // Wall east of the deck; the steered move goes east and south: the X part is refused, the Z part is made.
        FakeProbe sea = new FakeProbe(3).wallX(3, -10, 10, 1, 3);
        ShipPose from = at(0, 0, 0);
        ShipPose to = at(0.3, 0.3, 0);
        MoveRule.Outcome out = MoveRule.resolve(DECK, PIVOT, from, to, 1, sea);
        assertEquals(MoveRule.Kind.SLIDE_Z, out.kind());
        assertEquals(from.x(), out.pose().x());
        assertEquals(to.z(), out.pose().z());
        assertTrue(out.translated());
        assertFalse(out.rotated());
    }

    @Test
    void turnRefusedButTranslationMade() {
        // A block just beyond the deck's north-east corner: turning swings the corner into it, moving west does not.
        FakeProbe sea = new FakeProbe(3).solid(2, 1, -2);
        ShipPose from = at(0, 0, 0);
        ShipPose turned = at(0, 0, -20);
        assertEquals(MoveRule.Verdict.BLOCKED, MoveRule.check(DECK, PIVOT, turned, 1, sea));
        ShipPose to = at(-0.2, 0, -20);
        MoveRule.Outcome out = MoveRule.resolve(DECK, PIVOT, from, to, 1, sea);
        assertEquals(MoveRule.Kind.TRANSLATE, out.kind());
        assertEquals(from.yaw(), out.pose().yaw());
        assertEquals(to.x(), out.pose().x());
    }

    @Test
    void turnedBoxIsTestedExactlyNotByItsEnclosingBox() {
        // At 45 degrees the enclosing box of each deck block reaches 0.707 from its centre, the block itself only
        // along its diagonal. A block diagonal to the deck's corner overlaps the enclosing box but not the deck.
        assertTrue(MoveRule.overlaps(0, 0, 1, 0, 0.5, 0.4, -0.2, 1.4, 0.8));
        double c = Math.sqrt(0.5);
        assertFalse(MoveRule.overlaps(0, 0, c, c, 0.5, 0.55, 0.55, 1.55, 1.55));
        assertTrue(MoveRule.overlaps(0, 0, c, c, 0.5, 0.3, -0.2, 1.3, 0.8));
    }

    @Test
    void standingStillIsAlwaysAllowed() {
        FakeProbe land = new FakeProbe(0);
        MoveRule.Outcome out = MoveRule.resolve(DECK, PIVOT, at(0, 0, 0), at(0, 0, 0), 1, land);
        assertEquals(MoveRule.Kind.NONE, out.kind());
        assertEquals(MoveRule.Verdict.CLEAR, out.steered());
    }
    // ---- tall hulls and drafts (0.1.0-alpha.2) ----------------------------------------------------------------

    @Test
    void aHullIsReadAsOneRunPerColumnStretch() {
        List<Cell> cells = new ArrayList<>();
        for (int y = 0; y < 4; y++) {
            cells.add(new Cell(0, y, 0));
        }
        cells.add(new Cell(0, 6, 0));
        cells.add(new Cell(1, 2, 0));
        MoveRule.Hull hull = MoveRule.Hull.of(cells);
        assertEquals(6, hull.blocks());
        assertEquals(0, hull.bottomY());
        assertEquals(3, hull.segments().size(), "a stretch of four, a lone block above a gap, and one column more");
        assertTrue(hull.segments().contains(new MoveRule.Segment(0, 0, 0, 3)));
        assertTrue(hull.segments().contains(new MoveRule.Segment(0, 0, 6, 6)));
        assertTrue(hull.segments().contains(new MoveRule.Segment(1, 0, 2, 2)));
        assertEquals(2, hull.keel().length, "only the column with a block in the lowest layer is keel");
    }

    @Test
    void aWallMeetsTheUpperDeckOfATallHull() {
        // Three decks of the 5 x 3 hull, floating with its keel at y = 1.
        List<Cell> cells = new ArrayList<>();
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 3; z++) {
                for (int y = 0; y < 3; y++) {
                    cells.add(new Cell(x, y, z));
                }
            }
        }
        MoveRule.Hull tall = MoveRule.Hull.of(cells);
        // A ledge at y = 3 (the third deck) east of the hull: the one-deck hull passes under it, the tall one does not.
        FakeProbe sea = new FakeProbe(3).wallX(3, -5, 5, 3, 3);
        assertEquals(MoveRule.Verdict.CLEAR, MoveRule.check(DECK, PIVOT, at(1, 0, 0), 1, sea));
        assertEquals(MoveRule.Verdict.BLOCKED, MoveRule.check(tall, PIVOT, at(1, 0, 0), 1, sea));
    }

    @Test
    void aShipAtADraftNeedsWaterUnderItsWaterline() {
        // The deck's keel one block into the sea (pose y 0.5): the waterline, a block above the keel, is the surface.
        ShipPose sunk = new ShipPose(0.5, 0.5, 0.5, 0);
        FakeProbe sea = new FakeProbe(3);
        assertEquals(MoveRule.Verdict.CLEAR, MoveRule.check(DECK, PIVOT, sunk, new MoveRule.Water(1, 3), sea));
        assertEquals(MoveRule.Verdict.SHALLOW, MoveRule.check(DECK, PIVOT, sunk, new MoveRule.Water(1, 4), sea),
                "four blocks of water are asked for where there are three");
        FakeProbe shoal = new FakeProbe(3).shallow(2, 0, 2);
        assertEquals(MoveRule.Verdict.SHALLOW, MoveRule.check(DECK, PIVOT, sunk, new MoveRule.Water(1, 3), shoal));
        assertEquals(MoveRule.Verdict.CLEAR, MoveRule.check(DECK, PIVOT, sunk, new MoveRule.Water(1, 2), shoal));
    }

    @Test
    void noWaterAskedForLetsADraftedShipCrossLand() {
        FakeProbe land = new FakeProbe(0);
        assertEquals(MoveRule.Verdict.SHALLOW,
                MoveRule.check(DECK, PIVOT, at(0, 0, 0), new MoveRule.Water(0.75, 1), land));
        assertEquals(MoveRule.Verdict.CLEAR,
                MoveRule.check(DECK, PIVOT, at(0, 0, 0), new MoveRule.Water(0.75, 0), land));
    }

    @Test
    void theOldRuleIsTheKeelOnTheSurface() {
        assertEquals(new MoveRule.Water(0, 2), MoveRule.Water.ofDepth(2));
    }

    @Test
    void anUnloadedChunkAnywhereUnderALongHullStopsIt() {
        List<Cell> cells = new ArrayList<>();
        for (int x = 0; x < 40; x++) {
            cells.add(new Cell(x, 0, 0));
        }
        MoveRule.Hull longHull = MoveRule.Hull.of(cells);
        Point3 pivot = new Point3(0.5, 0.5, 0.5);
        FakeProbe sea = new FakeProbe(3).unloaded(20, 0);
        assertEquals(MoveRule.Verdict.UNLOADED, MoveRule.check(longHull, pivot, new ShipPose(0.5, 1.5, 0.5, 0), 1,
                sea));
        assertEquals(MoveRule.Verdict.CLEAR, MoveRule.check(longHull, pivot, new ShipPose(0.5, 1.5, 30.5, 0), 1,
                sea));
    }
}
