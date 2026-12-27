package za.co.neroland.neroships.server;

import za.co.neroland.neroships.ship.motion.Throttle;

/** Pirate ships under way. */
public final class Pirates {

    /** What a pirate helmsman does with the ship this tick. */
    record Order(Throttle throttle, int turn) {
    }

    private Pirates() {
    }

    static Order steer(int shipId) {
        return null;
    }

    static void clear() {
    }
}
