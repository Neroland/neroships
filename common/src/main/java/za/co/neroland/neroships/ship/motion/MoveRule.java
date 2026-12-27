package za.co.neroland.neroships.ship.motion;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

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
 *   <li>under every block of the hull's lowest layer there is water from the waterline ({@link Water#draft} above
 *       the keel) down to {@link Water#required} blocks below it (a ship floats on water; with no draft this is
 *       {@code minWaterDepth} whole water blocks below the keel);</li>
 *   <li>every block asked about is in a loaded chunk (an unloaded chunk refuses the pose; nothing is loaded).</li>
 * </ul>
 * The hull is tested as vertical runs of blocks per column ({@link Hull}), each a turned box tested exactly
 * (separating axes in the horizontal plane), not by its enclosing box, so a ship can turn beside a quay. Before any
 * block is read, every chunk under the hull's enclosing box at the pose must be loaded (one look per chunk). The rest
 * pose is tested; a ship's bob is not.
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
        CLEAR, BLOCKED, SHALLOW, UNLOADED,
        /** Another ship is in the way. */
        SHIP
    }

    /** What stands in the way besides the world: the other ships. */
    @FunctionalInterface
    public interface Obstacles {
        Obstacles NONE = pose -> false;

        /** Whether the ship may not move to {@code pose}. */
        boolean refuse(ShipPose pose);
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

    /**
     * One vertical run of hull blocks in one column: cells {@code (x, y0..y1, z)} in ship space.
     */
    public record Segment(int x, int z, int y0, int y1) {
    }

    /**
     * What the move test reads of a hull, precomputed once per ship (and again after a block aboard changes): the hull
     * as vertical runs of blocks per column (a world block can only meet the hull inside one of them, so a hull of
     * thousands of blocks costs one test per run, not per block), and the columns of its lowest layer (the keel), which
     * must float.
     *
     * @param segments every column's runs of blocks
     * @param keel     the {@code (x, z)} of every column with a block in the lowest layer, as pairs
     * @param bottomY  the Y of the lowest layer
     * @param blocks   how many blocks the hull has
     */
    public record Hull(List<Segment> segments, int[] keel, int bottomY, int blocks) {

        public Hull {
            segments = List.copyOf(segments);
            keel = keel.clone();
        }

        public static Hull of(List<Cell> cells) {
            if (cells.isEmpty()) {
                return new Hull(List.of(), new int[0], 0, 0);
            }
            int bottom = Integer.MAX_VALUE;
            Map<Long, BitSet> columns = new TreeMap<>();
            int minY = Integer.MAX_VALUE;
            for (Cell c : cells) {
                minY = Math.min(minY, c.y());
            }
            for (Cell c : cells) {
                bottom = Math.min(bottom, c.y());
                long key = ((long) c.x() << 32) ^ (c.z() & 0xffffffffL);
                columns.computeIfAbsent(key, k -> new BitSet()).set(c.y() - minY);
            }
            List<Segment> segments = new ArrayList<>();
            List<Integer> keel = new ArrayList<>();
            for (Map.Entry<Long, BitSet> e : columns.entrySet()) {
                int x = (int) (e.getKey() >> 32);
                int z = (int) (long) e.getKey();
                BitSet bits = e.getValue();
                if (bits.get(bottom - minY)) {
                    keel.add(x);
                    keel.add(z);
                }
                for (int i = bits.nextSetBit(0); i >= 0; ) {
                    int j = bits.nextClearBit(i);
                    segments.add(new Segment(x, z, i + minY, j - 1 + minY));
                    i = bits.nextSetBit(j);
                }
            }
            int[] k = new int[keel.size()];
            for (int i = 0; i < k.length; i++) {
                k[i] = keel.get(i);
            }
            return new Hull(segments, k, bottom, cells.size());
        }
    }

    /**
     * How a ship floats, for the water test: the waterline is {@code draft} blocks above the keel, and every keel column
     * needs water from the waterline down to {@code required} blocks below it.
     */
    public record Water(double draft, double required) {

        /** The rule before weight: the keel on the surface, {@code depth} whole water blocks under it. */
        public static Water ofDepth(int depth) {
            return new Water(0, depth);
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
        return resolve(hull, pivot, from, to, Water.ofDepth(minWaterDepth), probe);
    }

    /** {@link #resolve} with the water test for a ship floating at a draft. */
    public static Outcome resolve(Hull hull, Point3 pivot, ShipPose from, ShipPose to, Water minWaterDepth,
            MoveProbe probe) {
        return resolve(hull, pivot, from, to, minWaterDepth, probe, Obstacles.NONE);
    }

    /** {@link #resolve} that also keeps clear of {@code others}. */
    public static Outcome resolve(Hull hull, Point3 pivot, ShipPose from, ShipPose to, Water minWaterDepth,
            MoveProbe probe, Obstacles others) {
        if (same(from, to)) {
            return new Outcome(from, Kind.NONE, Verdict.CLEAR);
        }
        Verdict steered = others.refuse(to) ? Verdict.SHIP : check(hull, pivot, to, minWaterDepth, probe);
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
            if (!others.refuse(poses.get(i))
                    && check(hull, pivot, poses.get(i), minWaterDepth, probe) == Verdict.CLEAR) {
                return new Outcome(poses.get(i), kinds.get(i), steered);
            }
        }
        return new Outcome(from, Kind.NONE, steered);
    }

    /** Whether the ship may stand at {@code pose} (see the class comment). */
    public static Verdict check(Hull hull, Point3 pivot, ShipPose pose, int minWaterDepth, MoveProbe probe) {
        return check(hull, pivot, pose, Water.ofDepth(minWaterDepth), probe);
    }

    /** {@link #check} with the water test for a ship floating at a draft. */
    public static Verdict check(Hull hull, Point3 pivot, ShipPose pose, Water water, MoveProbe probe) {
        ShipTransform transform = new ShipTransform(pose, pivot);
        Point3 axis = transform.vectorToWorld(new Point3(1, 0, 0));
        double cos = axis.x();
        double sin = axis.z();
        double h = 0.5 - SKIN;
        double reach = h * (Math.abs(cos) + Math.abs(sin));
        if (!boundsLoaded(hull, transform, probe)) {
            return Verdict.UNLOADED;
        }
        for (Segment seg : hull.segments()) {
            Point3 bottom = transform.toWorld(new Point3(seg.x() + 0.5, seg.y0() + 0.5, seg.z() + 0.5));
            double yLow = bottom.y() - h;
            double yHigh = bottom.y() + (seg.y1() - seg.y0()) + h;
            int x0 = (int) Math.floor(bottom.x() - reach);
            int x1 = (int) Math.floor(bottom.x() + reach);
            int z0 = (int) Math.floor(bottom.z() - reach);
            int z1 = (int) Math.floor(bottom.z() + reach);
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
                            if (overlaps(bottom.x(), bottom.z(), cos, sin, h, bx + box.minX(), bz + box.minZ(),
                                    bx + box.maxX(), bz + box.maxZ())) {
                                return Verdict.BLOCKED;
                            }
                        }
                    }
                }
            }
        }
        int[] keel = hull.keel();
        for (int i = 0; i + 1 < keel.length; i += 2) {
            Point3 c = transform.toWorld(new Point3(keel[i] + 0.5, hull.bottomY() + 0.5, keel[i + 1] + 0.5));
            int x = (int) Math.floor(c.x());
            int z = (int) Math.floor(c.z());
            if (!probe.loaded(x, z)) {
                return Verdict.UNLOADED;
            }
            double surface = c.y() - 0.5 + water.draft();
            int low = (int) Math.floor(surface - water.required() + 1.0e-6);
            int high = (int) Math.floor(surface - 1.0e-6);
            if (high < low || water.required() <= 0) {
                continue;
            }
            for (int y = high; y >= low; y--) {
                if (!probe.water(x, y, z)) {
                    return Verdict.SHALLOW;
                }
            }
        }
        return Verdict.CLEAR;
    }

    /** Broad phase: whether every chunk under the hull's enclosing box at {@code transform} is loaded. */
    private static boolean boundsLoaded(Hull hull, ShipTransform transform, MoveProbe probe) {
        if (hull.segments().isEmpty()) {
            return true;
        }
        int minX = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (Segment seg : hull.segments()) {
            minX = Math.min(minX, seg.x());
            minZ = Math.min(minZ, seg.z());
            maxX = Math.max(maxX, seg.x());
            maxZ = Math.max(maxZ, seg.z());
        }
        Box3 world = transform.boxToWorld(new Box3(minX, hull.bottomY(), minZ, maxX + 1, hull.bottomY() + 1, maxZ + 1));
        int x0 = (int) Math.floor(world.minX()) - 1;
        int x1 = (int) Math.floor(world.maxX()) + 1;
        int z0 = (int) Math.floor(world.minZ()) - 1;
        int z1 = (int) Math.floor(world.maxZ()) + 1;
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) {
            for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                int bx = Math.max(x0, Math.min(x1, cx << 4));
                int bz = Math.max(z0, Math.min(z1, cz << 4));
                if (!probe.loaded(bx, bz)) {
                    return false;
                }
            }
        }
        return true;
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
