package za.co.neroland.neroships.ship.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.motion.Steering;
import za.co.neroland.neroships.ship.motion.Throttle;

class HelmsmanTest {

    /** Sails her for {@code ticks} round a ship that lies still; returns {least gap, most gap, share of ticks broadside}. */
    private static double[] sail(double x, double z, double heading, int ticks, int settle) {
        double least = 999;
        double most = 0;
        int broadside = 0;
        for (int t = 0; t < ticks; t++) {
            double gap = Math.max(0, Math.hypot(x, z) - 12);
            Helmsman.Order o = Helmsman.steer(heading, -x, -z, gap, false, false);
            heading += (o.turn() & Steering.RIGHT) != 0 ? 1.2 : (o.turn() & Steering.LEFT) != 0 ? -1.2 : 0;
            double speed = 0.3 * o.throttle().fraction();
            x += Math.cos(Math.toRadians(heading)) * speed;
            z += Math.sin(Math.toRadians(heading)) * speed;
            if (t > settle) {
                least = Math.min(least, gap);
                most = Math.max(most, gap);
                double off = Math.abs(Helmsman.wrap(Math.toDegrees(Math.atan2(-z, -x)) - heading));
                broadside += off > 55 && off < 125 ? 1 : 0;
            }
        }
        return new double[] {least, most, broadside / (double) (ticks - settle)};
    }

    @Test
    void sheClosesInAndCirclesWithHerGunsOnYou() {
        for (int from = 0; from < 360; from += 45) {
            double[] r = sail(90, 10, from, 6000, 2000);
            assertTrue(r[0] > 6, from + ": she comes too close: " + r[0]);
            assertTrue(r[1] < 40, from + ": she strays: " + r[1]);
            assertTrue(r[2] > 0.7, from + ": her guns point elsewhere: " + r[2]);
        }
    }

    @Test
    void tiedSheStopsAndStuckSheBacksOff() {
        assertEquals(Throttle.STOP, Helmsman.steer(0, 10, 0, 3, true, false).throttle());
        assertEquals(Throttle.SLOW_ASTERN, Helmsman.steer(0, 60, 0, 50, false, true).throttle());
        assertEquals(Throttle.FULL_AHEAD, Helmsman.leave(0, -10, 0, false).throttle());
        assertEquals(0, Helmsman.leave(0, -10, 0, false).turn());
    }

    @Test
    void theShipThatComesFitsTheShipSheComesFor() {
        assertEquals(PirateKind.CUTTER, PirateKind.against(300, 0, 0.2));
        assertEquals(PirateKind.CUTTER, PirateKind.against(700, 2, 0.5));
        assertEquals(PirateKind.BRIG, PirateKind.against(1200, 4, 0.5));
        assertEquals(PirateKind.GALLEON, PirateKind.against(3000, 8, 0.1));
        for (PirateKind k : PirateKind.values()) {
            assertEquals(k, PirateKind.byId(k.id()));
        }
    }
}
