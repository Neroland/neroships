package za.co.neroland.neroships.ship.berth;

import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.GridRotation;

/**
 * A berth in the world: the marker's cell, the way it faces (out over the water) and its plan. The berth is a
 * rectangle of block columns in front of the marker, centred on it along the pier, with its near edge
 * {@code offset} blocks off the marker's front. At a tower berth an airship lies in the air, the deck her helm stands on
 * level with the floor the marker stands on. Pure.
 */
public record Berth(Cell marker, Heading facing, BerthPlan plan) {

    /** A rectangle of block columns, from {@code (minX, minZ)} to {@code (maxX, maxZ)}, both included. */
    public record Rect(int minX, int minZ, int maxX, int maxZ) {

        /** Whether this rectangle and the box from {@code (x0, z0)} to {@code (x1, z1)} share any water. */
        public boolean overlaps(double x0, double z0, double x1, double z1) {
            return x0 < maxX + 1 && x1 > minX && z0 < maxZ + 1 && z1 > minZ;
        }
    }

    /**
     * Where one ship lies in this berth.
     *
     * @param x     world X of the centre of its helm
     * @param y     world Y of the centre of its helm at a tower; NaN on the water, where a ship floats at its draft
     * @param z     world Z of the centre of its helm
     * @param turns clockwise quarter turns from the heading it was launched with
     * @param reach blocks from its helm to the farthest side of its hull, which swings widest as it turns
     * @param out   the way out over the water from the pier
     */
    public record Place(double x, double y, double z, int turns, int reach, Heading out, Rect hull) {

        /** Whether the ship lies here in the air. */
        public boolean tower() {
            return !Double.isNaN(y);
        }
    }

    /** The world heading of the bow of a ship lying here. */
    public Heading bow() {
        return plan.lie().bow(facing);
    }

    /** The berth's width along the pier. */
    private int along() {
        return plan.lie().alongside() ? plan.length() : plan.beam();
    }

    /** How far the berth runs out from its near edge. */
    private int outward() {
        return plan.lie().alongside() ? plan.beam() : plan.length();
    }

    /** The berth's water. */
    public Rect rect() {
        return rect(along(), along(), outward());
    }

    /** {@code width} columns along the pier, centred in a berth {@code along} wide, running {@code depth} out. */
    private Rect rect(int along, int width, int depth) {
        Heading right = facing.rotate(1);
        int s0 = -(along / 2) + (along - width) / 2;
        int s1 = s0 + width - 1;
        int t0 = 1 + plan.offset();
        int t1 = t0 + depth - 1;
        int ax = marker.x() + right.stepX() * s0 + facing.stepX() * t0;
        int az = marker.z() + right.stepZ() * s0 + facing.stepZ() * t0;
        int bx = marker.x() + right.stepX() * s1 + facing.stepX() * t1;
        int bz = marker.z() + right.stepZ() * s1 + facing.stepZ() * t1;
        return new Rect(Math.min(ax, bx), Math.min(az, bz), Math.max(ax, bx), Math.max(az, bz));
    }

    /**
     * Where a ship lies here: its bow the way the berth says, centred along the pier, its near side against the
     * berth's near edge. Null when it is too long or too wide for the berth.
     *
     * @param size the ship's size box in blocks
     * @param helm the helm's cell in it
     * @param launched the heading of its bow at yaw 0
     */
    public Place place(Cell size, Cell helm, Heading launched) {
        int turns = launched.turnsTo(bow());
        Cell a = GridRotation.rotateOffset(new Cell(-helm.x(), 0, -helm.z()), turns);
        Cell b = GridRotation.rotateOffset(new Cell(size.x() - 1 - helm.x(), 0, size.z() - 1 - helm.z()), turns);
        int minX = Math.min(a.x(), b.x());
        int minZ = Math.min(a.z(), b.z());
        int maxX = Math.max(a.x(), b.x());
        int maxZ = Math.max(a.z(), b.z());
        boolean pierAlongX = facing.stepX() == 0;
        int width = pierAlongX ? maxX - minX + 1 : maxZ - minZ + 1;
        int depth = pierAlongX ? maxZ - minZ + 1 : maxX - minX + 1;
        if (width > along() || depth > outward()) {
            return null;
        }
        Rect hull = rect(along(), width, depth);
        int reach = Math.max(Math.max(-minX, maxX), Math.max(-minZ, maxZ)) + 1;
        return new Place(hull.minX() - minX + 0.5, plan.tower() ? marker.y() + 0.5 : Double.NaN,
                hull.minZ() - minZ + 0.5, turns, reach, facing, hull);
    }
}
