package za.co.neroland.neroships.client;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.hull.CellRuns;
import za.co.neroland.neroships.ship.hull.HullEdges;

/**
 * The lines a launch preview draws in the world, relative to the hull's lowest corner. Every kind of mark has a pattern
 * of its own as well as a colour: the hull a plain outline, the waterline dashes, the bow an arrow, what stays behind
 * hatched, a cut block crossed, what stops the launch a double crossed box, a warning only its corners. Plain Java.
 */
public final class PreviewLines {

    public static final int HULL = 0xFF52D9F2;
    public static final int BOW = 0xFFFFFFFF;
    public static final int WATER = 0xFF4F8DFF;
    public static final int LEFT = 0xFF93A4BF;
    public static final int CUT = 0xFFE07BFF;
    public static final int BLOCKER = 0xFFFF5A5A;
    public static final int WARNING = 0xFFFFC24A;

    /** Most outline edges drawn; a hull with more loses the rest of its outline, never its marks. */
    private static final int MAX_EDGES = 8_000;
    /** How far a mark stands off its block, so that it is not lost in the block's faces. */
    private static final float OFF = 0.015f;

    /** One line; {@code bold} draws it thicker where the game can. */
    public record Line(float x1, float y1, float z1, float x2, float y2, float z2, int colour, boolean bold) {
    }

    private final List<Line> lines = new ArrayList<>();
    private int colour;
    private boolean bold;

    private PreviewLines() {
    }

    public static List<Line> of(ShipPayloads.LaunchView v) {
        PreviewLines out = new PreviewLines();
        BitSet cells = CellRuns.decode(v.runs(), v.size());
        out.colour = HULL;
        for (HullEdges.Edge e : HullEdges.of(cells, v.size(), MAX_EDGES)) {
            out.add(e.x1(), e.y1(), e.z1(), e.x2(), e.y2(), e.z2());
        }
        out.waterline(v, cells);
        out.bow(v);
        for (ShipPayloads.MarkedCell m : v.marks()) {
            Cell c = m.cell().minus(v.min());
            switch (m.mark()) {
                case 0 -> out.hatched(c);
                case 1 -> out.crossed(c, CUT, OFF);
                case 2 -> {
                    out.bold = true;
                    out.crossed(c, BLOCKER, OFF);
                    out.crossed(c, BLOCKER, 0.12f);
                    out.bold = false;
                }
                default -> out.corners(c);
            }
        }
        return List.copyOf(out.lines);
    }

    private void add(float x1, float y1, float z1, float x2, float y2, float z2) {
        lines.add(new Line(x1, y1, z1, x2, y2, z2, colour, bold));
    }

    /** Dashes round the hull at the height of its draft, where the water would stand. */
    private void waterline(ShipPayloads.LaunchView v, BitSet cells) {
        if (v.tonnes() <= 0) {
            return;
        }
        colour = WATER;
        bold = true;
        Cell s = v.size();
        float y = (float) v.draft();
        int layer = Math.min(s.y() - 1, (int) y);
        for (int x = 0; x < s.x(); x++) {
            for (int z = 0; z < s.z(); z++) {
                if (!at(cells, s, x, layer, z)) {
                    continue;
                }
                float lx = x - 0.03f;
                float hx = x + 1.03f;
                float lz = z - 0.03f;
                float hz = z + 1.03f;
                if (!at(cells, s, x - 1, layer, z)) {
                    add(lx, y, z + 0.2f, lx, y, z + 0.8f);
                }
                if (!at(cells, s, x + 1, layer, z)) {
                    add(hx, y, z + 0.2f, hx, y, z + 0.8f);
                }
                if (!at(cells, s, x, layer, z - 1)) {
                    add(x + 0.2f, y, lz, x + 0.8f, y, lz);
                }
                if (!at(cells, s, x, layer, z + 1)) {
                    add(x + 0.2f, y, hz, x + 0.8f, y, hz);
                }
            }
        }
        bold = false;
    }

    private static boolean at(BitSet cells, Cell s, int x, int y, int z) {
        return x >= 0 && z >= 0 && x < s.x() && z < s.z() && cells.get((y * s.x() + x) * s.z() + z);
    }

    /** An arrow over the helm that points out past the bow. */
    private void bow(ShipPayloads.LaunchView v) {
        Heading bow = Heading.values()[Math.floorMod(v.bow(), 4)];
        Cell helm = v.helm().minus(v.min());
        int fx = bow.stepX();
        int fz = bow.stepZ();
        float x = helm.x() + 0.5f;
        float z = helm.z() + 0.5f;
        float y = helm.y() + 1.35f;
        float ahead = fx > 0 ? v.size().x() - x : fx < 0 ? x : fz > 0 ? v.size().z() - z : z;
        float tip = ahead + 2.5f;
        float tx = x + fx * tip;
        float tz = z + fz * tip;
        colour = BOW;
        bold = true;
        add(x, y, z, tx, y, tz);
        for (int side = -1; side <= 1; side += 2) {
            float bx = tx - fx * 1.2f - fz * side * 0.8f;
            float bz = tz - fz * 1.2f + fx * side * 0.8f;
            add(tx, y, tz, bx, y, bz);
            add(bx, y, bz, tx - fx * 0.8f, y, tz - fz * 0.8f);
        }
        bold = false;
    }

    private void box(Cell c, float o) {
        float x = c.x() - o;
        float y = c.y() - o;
        float z = c.z() - o;
        float s = 1 + 2 * o;
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                add(x, y + i * s, z + j * s, x + s, y + i * s, z + j * s);
                add(x + i * s, y, z + j * s, x + i * s, y + s, z + j * s);
                add(x + i * s, y + j * s, z, x + i * s, y + j * s, z + s);
            }
        }
    }

    /** A box with both diagonals on its four sides and its top. */
    private void crossed(Cell c, int colour, float o) {
        this.colour = colour;
        box(c, o);
        float x = c.x() - o;
        float y = c.y() - o;
        float z = c.z() - o;
        float s = 1 + 2 * o;
        for (int i = 0; i < 2; i++) {
            float f = i * s;
            add(x + f, y, z, x + f, y + s, z + s);
            add(x + f, y + s, z, x + f, y, z + s);
            add(x, y, z + f, x + s, y + s, z + f);
            add(x + s, y, z + f, x, y + s, z + f);
        }
        add(x, y + s, z, x + s, y + s, z + s);
        add(x + s, y + s, z, x, y + s, z + s);
    }

    /** Slanted hatching on the four sides and the top. */
    private void hatched(Cell c) {
        colour = LEFT;
        float x = c.x() - OFF;
        float y = c.y() - OFF;
        float z = c.z() - OFF;
        float s = 1 + 2 * OFF;
        float h = s / 2;
        for (int i = 0; i < 2; i++) {
            float f = i * s;
            add(x + f, y, z + h, x + f, y + h, z);
            add(x + f, y, z + s, x + f, y + s, z);
            add(x + f, y + h, z + s, x + f, y + s, z + h);
            add(x + h, y, z + f, x, y + h, z + f);
            add(x + s, y, z + f, x, y + s, z + f);
            add(x + s, y + h, z + f, x + h, y + s, z + f);
        }
        add(x, y + s, z + h, x + h, y + s, z);
        add(x, y + s, z + s, x + s, y + s, z);
        add(x + h, y + s, z + s, x + s, y + s, z + h);
    }

    /** Only the corners of a box, bold. */
    private void corners(Cell c) {
        colour = WARNING;
        bold = true;
        float o = 0.06f;
        float s = 1 + 2 * o;
        for (int i = 0; i < 8; i++) {
            float dx = (i & 1) == 0 ? 0.3f : -0.3f;
            float dy = (i & 2) == 0 ? 0.3f : -0.3f;
            float dz = (i & 4) == 0 ? 0.3f : -0.3f;
            float x = c.x() - o + (dx > 0 ? 0 : s);
            float y = c.y() - o + (dy > 0 ? 0 : s);
            float z = c.z() - o + (dz > 0 ? 0 : s);
            add(x, y, z, x + dx, y, z);
            add(x, y, z, x, y + dy, z);
            add(x, y, z, x, y, z + dz);
        }
        bold = false;
    }
}
