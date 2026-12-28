package za.co.neroland.neroships.ship.buoyancy;

import java.util.ArrayDeque;

/**
 * Water in a hull: which cells of a ship stay dry, where a breach lets water in, how fast it comes in, how high it
 * stands aboard, and when the ship sinks. Pure rules over a grid of the ship's cells in ship space; the world side is
 * {@code ShipBuoyancy} (server) and {@code ClientShips} (client).
 * <p>
 * Each cell is {@link #EMPTY} (air), {@link #OPEN} (a block water passes through: a fence, a slab, an open hatch),
 * {@link #TIGHT} (a full block, or a closed watertight fitting) or a {@link #HOLE} (a tight block shot through: water
 * passes it, and it is still part of the hull). The <em>hull</em> of a column is every cell at or above its lowest
 * tight or holed block; a cell below that, in a column with no tight block (a rope ladder hanging over the side), or
 * beyond the ship's box is outside. The waterline {@code wl} is in ship space: the height of the water's surface over
 * the ship's lowest layer. A cell below it is submerged.
 * <p>
 * Water reaches a hull cell only from outside, through submerged cells that are not tight: it never climbs. Hull cells
 * it reaches are <em>breached</em>; every other hull cell is dry, however deep it lies, so an intact hull holds no water.
 * Each face between a breached hull cell and the outside is an opening; water comes in at {@code rate} cubic blocks a
 * tick for each opening (at most {@link #MAX_OPENINGS}), up to the breached volume below the waterline, and stands
 * aboard from the lowest breached cell up. Flood water weighs a tonne a cubic block, so the ship floats deeper, more of
 * the hull goes under, and more water comes in. Once the water aboard stands as high as the water outside (the hull is
 * {@linkplain #swamped swamped}), or the hull can no longer hold up its weight with the water aboard, the ship
 * founders: it sinks {@link #SINK_PER_TICK} a tick, taking in more water as it goes, until its keel rests on the
 * bottom. How fast it goes down is set by the size of the hole. A hull with no breach pumps its water out at
 * {@link #DRAIN_PER_TICK}, and a sunk ship rises as it empties.
 */
public final class Flooding {

    /** Grid codes. */
    public static final byte EMPTY = 0;
    public static final byte OPEN = 1;
    public static final byte TIGHT = 2;
    public static final byte HOLE = 3;

    /** Cell classes. */
    public static final byte OUTSIDE = 0;
    public static final byte SOLID = 1;
    public static final byte DRY = 2;
    public static final byte WET = 3;

    /** The default inflow per opening, cubic blocks a tick: a block of water a second through a one-block hole. */
    public static final double DEFAULT_RATE = 0.05;
    /** The most openings that count towards the inflow. */
    public static final int MAX_OPENINGS = 16;
    /** Water a hull with no breach pumps out a tick, in cubic blocks. */
    public static final double DRAIN_PER_TICK = 0.01;
    /** How far a sinking ship goes down a tick, and how fast a sunk ship rises as it empties, in blocks. */
    public static final double SINK_PER_TICK = 0.01;
    /** How close to full, in blocks of water, a breached hull counts as swamped. */
    public static final double SWAMP_MARGIN = 0.05;

    /** The least water that takes a swamped ship down, as a share of her own weight: a pocket in a solid hull doesn't. */
    public static final double FOUNDER_SHARE = 0.06;

    private Flooding() {
    }

    /** Whether a ship of {@code tonnes} (without the water) founders: swamped, and by enough water to matter. */
    public static boolean founders(double volume, Breach breach, double wl, double tonnes) {
        return swamped(volume, breach, wl) && volume >= FOUNDER_SHARE * tonnes;
    }

    /** A ship's cells by code, in ship space; index {@code (y * sx + x) * sz + z}. */
    public static final class Grid {
        private final int sx;
        private final int sy;
        private final int sz;
        private final byte[] codes;

        public Grid(int sx, int sy, int sz) {
            this.sx = Math.max(1, sx);
            this.sy = Math.max(1, sy);
            this.sz = Math.max(1, sz);
            this.codes = new byte[this.sx * this.sy * this.sz];
        }

        public int sx() {
            return sx;
        }

        public int sy() {
            return sy;
        }

        public int sz() {
            return sz;
        }

        public boolean inside(int x, int y, int z) {
            return x >= 0 && y >= 0 && z >= 0 && x < sx && y < sy && z < sz;
        }

        public int index(int x, int y, int z) {
            return (y * sx + x) * sz + z;
        }

        public void set(int x, int y, int z, byte code) {
            if (inside(x, y, z)) {
                codes[index(x, y, z)] = code;
            }
        }

        /** Whether {@code other} holds the same cells. */
        public boolean sameCells(Grid other) {
            return other != null && other.sx == sx && other.sy == sy && other.sz == sz
                    && java.util.Arrays.equals(other.codes, codes);
        }

        /** The code at a cell; {@link #EMPTY} beyond the box. */
        public byte code(int x, int y, int z) {
            return inside(x, y, z) ? codes[index(x, y, z)] : EMPTY;
        }

        /** The lowest tight (or holed) block's y in column {@code (x, z)}, or -1 for a column without one. */
        int lowest(int x, int z) {
            for (int y = 0; y < sy; y++) {
                byte code = codes[index(x, y, z)];
                if (code == TIGHT || code == HOLE) {
                    return y;
                }
            }
            return -1;
        }
    }

    /** Submerged layers for waterline {@code wl}: cells with {@code y < layers} lie below it. */
    public static int layers(Grid grid, double wl) {
        if (!(wl > 0)) {
            return 0;
        }
        return (int) Math.min(grid.sy(), Math.ceil(wl));
    }

    /**
     * Where water stands in a ship with {@code layers} submerged layers.
     *
     * @param breached hull cells water reaches from outside (flags by grid index)
     * @param hull     non-tight hull cells (flags by grid index)
     * @param openings faces between a breached hull cell and the outside
     * @param count    breached cells by layer
     */
    public record Breach(int layers, boolean[] breached, boolean[] hull, int openings, int[] count) {

        public boolean any() {
            return openings > 0;
        }

        /** The volume the breached cells hold below waterline {@code wl}. */
        public double capacity(double wl) {
            double v = 0;
            for (int y = 0; y < count.length; y++) {
                v += count[y] * clamp01(wl - y);
            }
            return v;
        }

        /** The height of {@code volume} of flood water standing in the breached cells, from their lowest layer up. */
        public double level(double volume) {
            if (!(volume > 0)) {
                return 0;
            }
            double left = volume;
            int top = 0;
            for (int y = 0; y < count.length; y++) {
                if (count[y] == 0) {
                    continue;
                }
                if (left <= count[y]) {
                    return y + left / count[y];
                }
                left -= count[y];
                top = y + 1;
            }
            return top;
        }
    }

    /** Finds the breach of {@code grid} with {@code layers} submerged layers. */
    public static Breach breach(Grid grid, int layers) {
        int sx = grid.sx(), sy = grid.sy(), sz = grid.sz();
        int[] lowest = new int[sx * sz];
        for (int x = 0; x < sx; x++) {
            for (int z = 0; z < sz; z++) {
                lowest[x * sz + z] = grid.lowest(x, z);
            }
        }
        boolean[] hull = new boolean[sx * sy * sz];
        for (int y = 0; y < sy; y++) {
            for (int x = 0; x < sx; x++) {
                for (int z = 0; z < sz; z++) {
                    int low = lowest[x * sz + z];
                    hull[grid.index(x, y, z)] = low >= 0 && y >= low && grid.code(x, y, z) != TIGHT;
                }
            }
        }
        boolean[] reached = new boolean[sx * sy * sz];
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        for (int y = 0; y < layers; y++) {
            for (int x = 0; x < sx; x++) {
                for (int z = 0; z < sz; z++) {
                    int i = grid.index(x, y, z);
                    if (grid.code(x, y, z) == TIGHT) {
                        continue;
                    }
                    boolean seed = !hull[i] || x == 0 || z == 0 || x == sx - 1 || z == sz - 1 || y == 0
                            || y == sy - 1;
                    if (seed) {
                        reached[i] = true;
                        queue.add(new int[] { x, y, z });
                    }
                }
            }
        }
        int[][] steps = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 }, { 0, 0, 1 }, { 0, 0, -1 } };
        while (!queue.isEmpty()) {
            int[] c = queue.poll();
            for (int[] d : steps) {
                int x = c[0] + d[0], y = c[1] + d[1], z = c[2] + d[2];
                if (!grid.inside(x, y, z) || y >= layers) {
                    continue;
                }
                int i = grid.index(x, y, z);
                if (reached[i] || grid.code(x, y, z) == TIGHT) {
                    continue;
                }
                reached[i] = true;
                queue.add(new int[] { x, y, z });
            }
        }
        boolean[] breached = new boolean[sx * sy * sz];
        int[] count = new int[sy];
        int openings = 0;
        for (int y = 0; y < layers; y++) {
            for (int x = 0; x < sx; x++) {
                for (int z = 0; z < sz; z++) {
                    int i = grid.index(x, y, z);
                    if (!reached[i] || !hull[i]) {
                        continue;
                    }
                    breached[i] = true;
                    count[y]++;
                    for (int[] d : steps) {
                        int nx = x + d[0], ny = y + d[1], nz = z + d[2];
                        if (!grid.inside(nx, ny, nz)) {
                            openings++;
                            continue;
                        }
                        int n = grid.index(nx, ny, nz);
                        if (reached[n] && !hull[n]) {
                            openings++;
                        }
                    }
                }
            }
        }
        return new Breach(layers, breached, hull, openings, count);
    }

    /**
     * The flood water a tick later: in through the openings while below the breached volume, out again when the ship
     * rose and holds more than that, pumped out when nothing is breached or flooding is off.
     */
    public static double next(double volume, Breach breach, double wl, double rate, boolean enabled) {
        double v = Math.max(0, volume);
        if (!enabled || breach == null || !breach.any()) {
            return Math.max(0, v - DRAIN_PER_TICK);
        }
        double flow = Math.max(0, rate) * Math.min(breach.openings(), MAX_OPENINGS);
        double cap = breach.capacity(wl);
        if (v < cap) {
            return Math.min(cap, v + flow);
        }
        return Math.max(cap, v - Math.max(flow, DRAIN_PER_TICK));
    }

    /**
     * Whether a breached ship is swamped: the water aboard stands as high as the water outside (within
     * {@link #SWAMP_MARGIN} of what the breached cells hold below waterline {@code wl}). A swamped ship founders once the
     * water weighs enough ({@link #founders}).
     */
    public static boolean swamped(double volume, Breach breach, double wl) {
        return volume > 0 && breach != null && breach.any() && volume >= breach.capacity(wl) - SWAMP_MARGIN;
    }

    /**
     * How far below its floating draft a ship lies a tick later: deeper while it is going down ({@code sinking}: it
     * carries flood water and is swamped, or its hull can no longer hold it up) and {@code canSink} (the keel is clear
     * of the bottom); where it is while it still {@code holds} water through an open breach; shallower once the breach
     * is closed and the water pumped out.
     */
    public static double sink(double sunk, double volume, boolean sinking, boolean holds, boolean canSink) {
        double s = Math.max(0, sunk);
        if (volume > 0 && sinking) {
            return canSink ? s + SINK_PER_TICK : s;
        }
        if (volume > 0 && holds) {
            return s;
        }
        return Math.max(0, s - SINK_PER_TICK);
    }

    /**
     * Every cell's class ({@link #OUTSIDE}, {@link #SOLID}, {@link #DRY}, {@link #WET}) with flood water standing at
     * {@code level} in the breached cells; by grid index. A hull cell is wet when at least half of it is under the flood
     * water; every other hull cell is dry.
     */
    public static byte[] classes(Grid grid, Breach breach, double level) {
        byte[] out = new byte[grid.sx() * grid.sy() * grid.sz()];
        for (int y = 0; y < grid.sy(); y++) {
            for (int x = 0; x < grid.sx(); x++) {
                for (int z = 0; z < grid.sz(); z++) {
                    int i = grid.index(x, y, z);
                    byte code = grid.code(x, y, z);
                    if (code == TIGHT || code == HOLE) {
                        out[i] = SOLID;
                    } else if (!breach.hull()[i]) {
                        out[i] = OUTSIDE;
                    } else if (breach.breached()[i] && y + 0.5 < level) {
                        out[i] = WET;
                    } else {
                        out[i] = DRY;
                    }
                }
            }
        }
        return out;
    }

    private static double clamp01(double v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }
}
