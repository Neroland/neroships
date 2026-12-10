package za.co.neroland.neroships.ship.motion;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Box3;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;

/**
 * Whether a ship may stand at a pose, and which move to make when the steered one is refused. Pure, over a
 * {@link MoveProbe}.
 *
 * <p>A pose is clear when:
 * <ul>
 *   <li>every hull block, as a unit box turned to the pose's yaw (shrunk by {@link #SKIN} so touching faces do not
 *       count), overlaps no world block's collision box (fluids have none);</li>
 *   <li>under every block of the hull's lowest layer there are at least {@code minWaterDepth} water blocks, straight
 *       down from the block below it (a ship floats on water);</li>
 *   <li>every block asked about is in a loaded chunk (an unloaded chunk refuses the pose; nothing is loaded).</li>
 * </ul>
 * The turned box is tested exactly (separating axes in the horizontal plane), not by its enclosing box, so a ship can
 * turn beside a quay.
 *
 * <p>{@link #resolve} tries the steered pose first; when it is refused it tries the translation alone, the turn alone,
 * then each horizontal axis of the translation alone, so a ship that meets a wall at an angle slides along it. The first
 * clear candidate is taken; when none is, the ship stays where it is.
 */
public final class MoveRule {

    /** How far each hull box is shrunk on every side, in blocks. */
    public static final double SKIN = 1.0e-3;

    /** Why a pose is or is not clear. */
    public enum Verdict {
        CLEAR, BLOCKED, SHALLOW, UNLOADED
    }

    /** Which candidate {@link #resolve} took. */
    public enum Kind {
        /** The steered pose. */
        FULL,
        /** The steered translation, without the turn. */
        TRANSLATE,
        /** The steered turn, without the translation. */
        ROTATE,
        /** Only the X part of the translation. */
        SLIDE_X,
        /** Only the Z part of the translation. */
        SLIDE_Z,
        /** Nothing: the ship stays. */
        NONE
    }

    /** The hull's blocks in ship space, and the Y of its lowest layer. */
    public record Hull(List<Cell> cells, int bottomY) {

        public Hull {
            cells = List.copyOf(cells);
        }

        public static Hull of(List<Cell> cells) {
            int bottom = Integer.MAX_VALUE;
            for (Cell c : cells) {
                bottom = Math.min(bottom, c.y());
            }
            return new Hull(cells, cells.isEmpty() ? 0 : bottom);
        }
    }

    /**
     * The move made.
     *
     * @param pose    where the ship is after it
     * @param kind    which candidate was taken
     * @param steered the verdict on the steered pose itself
     */
    public record Outcome(ShipPose pose, Kind kind, Verdict steered) {

        /** Whether the ship's position changed. */
        public boolean translated() {
            return kind == Kind.FULL || kind == Kind.TRANSLATE || kind == Kind.SLIDE_X || kind == Kind.SLIDE_Z;
        }

        /** Whether the ship's yaw changed. */
        public boolean rotated() {
            return kind == Kind.FULL || kind == Kind.ROTATE;
        }
    }

    private MoveRule() {
    }

    /** Moves from {@code from} towards {@code to} as far as the rules allow (see the class comment). */
    public static Outcome resolve(Hull hull, Point3 pivot, ShipPose from, ShipPose to, int minWaterDepth,
            MoveProbe probe) {
        if (same(from, to)) {
            return new Outcome(from, Kind.NONE, Verdict.CLEAR);
        }
        Verdict steered = check(hull, pivot, to, minWaterDepth, probe);
        if (steered == Verdict.CLEAR) {
            return new Outcome(to, Kind.FULL, steered);
        }
        boolean moves = from.x() != to.x() || from.y() != to.y() || from.z() != to.z();
        boolean turns = from.yaw() != to.yaw();
        List<ShipPose> poses = new ArrayList<>(4);
        List<Kind> kinds = new ArrayList<>(4);
        if (moves && turns) {
            poses.add(new ShipPose(to.x(), to.y(), to.z(), from.yaw()));
            kinds.add(Kind.TRANSLATE);
            poses.add(new ShipPose(from.x(), from.y(), from.z(), to.yaw()));
            kinds.add(Kind.ROTATE);
        }
        if (from.x() != to.x() && from.z() != to.z()) {
            poses.add(new ShipPose(to.x(), from.y(), from.z(), from.yaw()));
            kinds.add(Kind.SLIDE_X);
            poses.add(new ShipPose(from.x(), from.y(), to.z(), from.yaw()));
            kinds.add(Kind.SLIDE_Z);
        }
        for (int i = 0; i < poses.size(); i++) {
            if (check(hull, pivot, poses.get(i), minWaterDepth, probe) == Verdict.CLEAR) {
                return new Outcome(poses.get(i), kinds.get(i), steered);
            }
        }
        return new Outcome(from, Kind.NONE, steered);
    }

    /** Whether the ship may stand at {@code pose} (see the class comment). */
    public static Verdict check(Hull hull, Point3 pivot, ShipPose pose, int minWaterDepth, MoveProbe probe) {
        ShipTransform transform = new ShipTransform(pose, pivot);
        Point3 axis = transform.vectorToWorld(new Point3(1, 0, 0));
        double cos = axis.x();
        double sin = axis.z();
        double h = 0.5 - SKIN;
        double reach = h * (Math.abs(cos) + Math.abs(sin));
        for (Cell cell : hull.cells()) {
            Point3 c = transform.toWorld(new Point3(cell.x() + 0.5, cell.y() + 0.5, cell.z() + 0.5));
            double yLow = c.y() - h;
            double yHigh = c.y() + h;
            int x0 = (int) Math.floor(c.x() - reach);
            int x1 = (int) Math.floor(c.x() + reach);
            int z0 = (int) Math.floor(c.z() - reach);
            int z1 = (int) Math.floor(c.z() + reach);
            // One block lower too: a fence or wall below reaches up into the cell above it.
            int y0 = (int) Math.floor(yLow) - 1;
            int y1 = (int) Math.floor(yHigh);
            for (int bx = x0; bx <= x1; bx++) {
                for (int bz = z0; bz <= z1; bz++) {
                    if (!probe.loaded(bx, bz)) {
                        return Verdict.UNLOADED;
                    }
                    for (int by = y0; by <= y1; by++) {
                        for (Box3 box : probe.collision(bx, by, bz)) {
                            double minY = by + box.minY();
                            double maxY = by + box.maxY();
                            if (maxY <= yLow || minY >= yHigh) {
                                continue;
                            }
                            if (overlaps(c.x(), c.z(), cos, sin, h, bx + box.minX(), bz + box.minZ(),
                                    bx + box.maxX(), bz + box.maxZ())) {
                                return Verdict.BLOCKED;
                            }
                        }
                    }
                }
            }
        }
        for (Cell cell : hull.cells()) {
            if (cell.y() != hull.bottomY()) {
                continue;
            }
            Point3 c = transform.toWorld(new Point3(cell.x() + 0.5, cell.y() + 0.5, cell.z() + 0.5));
            int x = (int) Math.floor(c.x());
            int z = (int) Math.floor(c.z());
            int below = (int) Math.floor(c.y() - h) - 1;
            if (!probe.loaded(x, z)) {
                return Verdict.UNLOADED;
            }
            for (int d = 0; d < minWaterDepth; d++) {
                if (!probe.water(x, below - d, z)) {
                    return Verdict.SHALLOW;
                }
            }
        }
        return Verdict.CLEAR;
    }

    /**
     * Whether a square of half-size {@code h} centred on {@code (cx, cz)}, its sides along {@code (cos, sin)} and
     * {@code (-sin, cos)}, overlaps the axis-aligned rectangle {@code [minX, maxX] x [minZ, maxZ]} by more than a
     * touch. Separating axes: the two world axes and the square's two sides.
     */
    static boolean overlaps(double cx, double cz, double cos, double sin, double h, double minX, double minZ,
            double maxX, double maxZ) {
        double r = h * (Math.abs(cos) + Math.abs(sin));
        if (cx + r <= minX || cx - r >= maxX || cz + r <= minZ || cz - r >= maxZ) {
            return false;
        }
        double bx = (minX + maxX) / 2 - cx;
        double bz = (minZ + maxZ) / 2 - cz;
        double ex = (maxX - minX) / 2;
        double ez = (maxZ - minZ) / 2;
        double onU = Math.abs(bx * cos + bz * sin);
        if (onU >= h + ex * Math.abs(cos) + ez * Math.abs(sin)) {
            return false;
        }
        double onV = Math.abs(-bx * sin + bz * cos);
        return onV < h + ex * Math.abs(sin) + ez * Math.abs(cos);
    }

    private static boolean same(ShipPose a, ShipPose b) {
        return a.x() == b.x() && a.y() == b.y() && a.z() == b.z() && a.yaw() == b.yaw();
    }
}
