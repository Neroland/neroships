package za.co.neroland.neroships.ship.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.pose.Point3;

/** Where shots, leaps and lines go. */
class ShotsTest {

    private static final Point3 GUN = new Point3(0, 65, 0);

    /** Flies a shot the way the entity does and gives its height when it has come {@code flat} blocks. */
    private static double heightAfter(Point3 aim, double flat) {
        double vx = aim.x() * Aim.SPEED;
        double vy = aim.y() * Aim.SPEED;
        double vz = aim.z() * Aim.SPEED;
        double x = 0;
        double y = GUN.y();
        double z = 0;
        for (int i = 0; i < 400; i++) {
            double before = Math.hypot(x, z);
            double wasY = y;
            x += vx;
            y += vy;
            z += vz;
            double now = Math.hypot(x, z);
            if (now >= flat) {
                return wasY + (y - wasY) * (flat - before) / (now - before);
            }
            vx *= Aim.DRAG;
            vy = vy * Aim.DRAG - Aim.GRAVITY;
            vz *= Aim.DRAG;
        }
        return Double.NaN;
    }

    @Test
    void aLobbedShotComesDownOnItsMark() {
        for (double d : new double[] {8, 20, 28, 40}) {
            Point3 aim = Aim.lob(GUN, new Point3(d * 0.6, 64, d * 0.8));
            assertEquals(64, heightAfter(aim, d), 1.0, "at " + d);
        }
    }

    @Test
    void aGunTurnsOnlyAsFarAsItsCarriage() {
        assertTrue(Aim.toward(new Point3(0.2, 0, 1), 0, 1));
        assertFalse(Aim.toward(new Point3(0, 0, -1), 0, 1));
        Point3 c = Aim.clamp(new Point3(1, 0, 0.01), 0, 1);
        assertEquals(Aim.YAW, Math.abs(Math.toDegrees(Math.atan2(c.x(), c.z()))), 1e-6);
        Point3 up = Aim.clamp(new Point3(0, 1, 0.01), 0, 1);
        assertEquals(Math.sin(Math.toRadians(Aim.UP)), up.y(), 1e-6);
    }

    @Test
    void aLinePartsWithDistanceAndTime() {
        Grapple g = new Grapple(1, 2, 1000);
        assertFalse(g.parted(Grapple.LENGTH - 1, 500));
        assertTrue(g.parted(Grapple.LENGTH + 1, 500));
        assertTrue(g.parted(5, 1000));
        assertEquals(0, Grapple.pull(1));
        assertTrue(Grapple.pull(20) > 0);
        assertTrue(g.holds(2));
        assertEquals(1, g.other(2));
    }

    @Test
    void aLeapLandsWhereItAims() {
        Point3 to = new Point3(12, 66, 5);
        Point3 v = Leap.speed(GUN, to);
        double x = 0;
        double y = GUN.y();
        double z = 0;
        double vx = v.x();
        double vy = v.y();
        double vz = v.z();
        double best = Double.MAX_VALUE;
        for (int i = 0; i < 80; i++) {
            x += vx;
            y += vy;
            z += vz;
            best = Math.min(best, Math.sqrt((x - to.x()) * (x - to.x()) + (y - to.y()) * (y - to.y())
                    + (z - to.z()) * (z - to.z())));
            vx *= 0.91;
            vz *= 0.91;
            vy = (vy - 0.08) * 0.98;
        }
        assertTrue(best < 1.5, "missed by " + best);
    }
}
