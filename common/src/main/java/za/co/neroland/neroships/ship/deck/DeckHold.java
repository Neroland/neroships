package za.co.neroland.neroships.ship.deck;

import za.co.neroland.neroships.ship.pose.Point3;

/**
 * Keeps one player on a deck their game does not have yet. A player who logs in, comes back or comes through to another
 * world aboard a ship is there before the ship's blocks are, and on a slow connection they fall through her in the
 * meantime. The server notes their place on the ship when it starts sending her to them, and puts them back there when
 * they fall ({@link #tick}), until her blocks have been sent and they have stood for {@value #SETTLED} ticks.
 */
public final class DeckHold {

    /** What to do with the player this tick. */
    public enum Step { KEEP, LIFT, DONE }

    /** How far below their place a player has fallen, in blocks. Less is the client's own to put right. */
    static final double FALLEN = DeckRule.BOARD_LIFT - 0.25;
    /** Ticks without a fall, once the ship's blocks have been sent, after which the hold ends. */
    static final int SETTLED = 60;
    /** The most ticks a hold waits for a ship's blocks. */
    static final int LONGEST = 1200;
    /** How often a player is put back once the ship's blocks have been sent: after that they mean to leave. */
    static final int LIFTS = 6;

    private final Point3 place;
    private int age;
    private int settled;
    private int lifts;

    /** A hold for a player whose feet are at {@code place}, in ship space. */
    public DeckHold(Point3 place) {
        this.place = place;
    }

    /** The player's place, in ship space. */
    public Point3 place() {
        return place;
    }

    /**
     * One tick.
     *
     * @param below    how far the player's feet are below their place now
     * @param onGround whether the player says they stand on something
     * @param aboard   whether the ship still carries them where they are ({@link DeckRule#aboard})
     * @param sent     whether every part of the ship has been sent to them
     */
    public Step tick(double below, boolean onGround, boolean aboard, boolean sent) {
        if (++age > LONGEST) {
            return Step.DONE;
        }
        boolean fallen = below > FALLEN && !onGround && !(sent && aboard);
        if (!sent) {
            return fallen ? Step.LIFT : Step.KEEP;
        }
        if (fallen) {
            settled = 0;
            return ++lifts > LIFTS ? Step.DONE : Step.LIFT;
        }
        return ++settled >= SETTLED ? Step.DONE : Step.KEEP;
    }
}
