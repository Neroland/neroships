package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.server.level.ServerLevel;

import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.combat.Grapple;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipTransform;

/** The grapple lines between ships: session memory, two ship numbers and a time. */
public final class Grapples {

    private static final List<Grapple> LINES = new ArrayList<>();

    private Grapples() {
    }

    static void clear() {
        LINES.clear();
    }

    /** A grapple shot from ship {@code from} has caught ship {@code to}. */
    public static void attach(ServerLevel level, int from, int to) {
        if (from == 0 || from == to) {
            return;
        }
        long now = level.getServer().getTickCount();
        boolean fresh = !joined(from, to);
        LINES.removeIf(l -> l.holds(from) && l.holds(to));
        LINES.add(new Grapple(from, to, now + Grapple.TICKS));
        if (fresh) {
            ShipBuoyancy.tellAboard(level, from, "neroships.notice.grapple_caught");
            ShipBuoyancy.tellAboard(level, to, "neroships.notice.grappled");
        }
    }

    public static boolean joined(int a, int b) {
        for (Grapple l : LINES) {
            if (l.holds(a) && l.holds(b)) {
                return true;
            }
        }
        return false;
    }

    /** The ships that {@code shipId} is tied to. */
    public static List<Integer> tied(int shipId) {
        List<Integer> found = new ArrayList<>(1);
        for (Grapple l : LINES) {
            if (l.holds(shipId)) {
                found.add(l.other(shipId));
            }
        }
        return found;
    }

    static void forget(int shipId) {
        LINES.removeIf(l -> l.holds(shipId));
    }

    /** What the lines on {@code ship} move her this tick, or null; a line that parts goes. */
    static Point3 pull(ServerLevel level, ShipRecord ship, long now) {
        if (LINES.isEmpty()) {
            return null;
        }
        double x = 0;
        double z = 0;
        for (Iterator<Grapple> it = LINES.iterator(); it.hasNext();) {
            Grapple line = it.next();
            if (!line.holds(ship.id())) {
                continue;
            }
            ShipBodies.Body mine = Guns.body(level, ship.id());
            ShipBodies.Body theirs = Guns.body(level, line.other(ship.id()));
            double gap = mine == null || theirs == null ? Double.MAX_VALUE : gap(mine, theirs);
            if (line.parted(gap, now)) {
                it.remove();
                ShipBuoyancy.tellAboard(level, ship.id(), "neroships.notice.grapple_parted");
                continue;
            }
            Point3 a = middle(mine);
            Point3 b = middle(theirs);
            double away = Math.hypot(b.x() - a.x(), b.z() - a.z());
            double pull = Grapple.pull(gap);
            if (away > 0.1 && pull > 0) {
                x += (b.x() - a.x()) / away * pull;
                z += (b.z() - a.z()) / away * pull;
            }
        }
        return x == 0 && z == 0 ? null : new Point3(x, 0, z);
    }

    static Point3 middle(ShipBodies.Body body) {
        Cell size = body.size();
        return body.transform().toWorld(new Point3(size.x() / 2.0, size.y() / 2.0, size.z() / 2.0));
    }

    /** Level distance between the two ships' size boxes, 0 where they overlap. */
    static double gap(ShipBodies.Body a, ShipBodies.Body b) {
        return Math.min(reach(a, b), reach(b, a));
    }

    private static double reach(ShipBodies.Body corners, ShipBodies.Body box) {
        double best = Double.MAX_VALUE;
        ShipTransform to = box.transform();
        for (int i = 0; i < 4; i++) {
            Point3 w = corners.transform().toWorld(new Point3((i & 1) * corners.size().x(), 0,
                    (i >> 1) * corners.size().z()));
            Point3 p = to.toShip(w);
            double dx = Math.max(0, Math.max(-p.x(), p.x() - box.size().x()));
            double dz = Math.max(0, Math.max(-p.z(), p.z() - box.size().z()));
            best = Math.min(best, Math.hypot(dx, dz));
        }
        return best;
    }
}
