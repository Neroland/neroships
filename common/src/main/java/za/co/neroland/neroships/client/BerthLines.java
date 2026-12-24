package za.co.neroland.neroships.client;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.neroships.client.PreviewLines.Line;
import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.berth.BerthState;

/**
 * A berth drawn on the water as lines: its edge, a post on each corner so it shows over the swell and from a deck, and
 * an arrow the way the bow lies. In blocks from the berth's north-west corner at the water's surface. Pure.
 */
public final class BerthLines {

    static final int FREE = 0xFF52D9F2;
    static final int GOOD = 0xFF6FE3A1;
    static final int WARN = 0xFFF2C94C;
    private static final float LIFT = 0.08F;
    private static final float POST = 1.5F;

    private BerthLines() {
    }

    /** The colour a berth in {@code state} is drawn in. */
    public static int colour(BerthState state) {
        return switch (state) {
            case PLAN, OPEN -> FREE;
            case READY, DOCKING, DOCKED -> GOOD;
            default -> WARN;
        };
    }

    /** The lines of a berth {@code width} (east-west) by {@code depth} blocks whose ship lies with its bow {@code bow}. */
    public static List<Line> of(int width, int depth, Heading bow, int colour) {
        List<Line> out = new ArrayList<>();
        rect(out, width, depth, LIFT, colour);
        for (int i = 0; i < 4; i++) {
            float x = i % 2 == 0 ? 0 : width;
            float z = i < 2 ? 0 : depth;
            out.add(new Line(x, LIFT, z, x, POST, z, colour, true));
        }
        // The arrow: a shaft along the middle, 60% of the berth long, and a head as wide as fits.
        float cx = width / 2.0F;
        float cz = depth / 2.0F;
        float fx = bow.stepX();
        float fz = bow.stepZ();
        float along = fx != 0 ? width : depth;
        float across = fx != 0 ? depth : width;
        float half = along * 0.3F;
        float head = Math.min(2.0F, Math.min(across * 0.35F, half));
        float tipX = cx + fx * half;
        float tipZ = cz + fz * half;
        out.add(new Line(cx - fx * half, LIFT, cz - fz * half, tipX, LIFT, tipZ, colour, true));
        for (int side = -1; side <= 1; side += 2) {
            out.add(new Line(tipX, LIFT, tipZ, tipX - fx * head - fz * head * side, LIFT,
                    tipZ - fz * head + fx * head * side, colour, true));
        }
        return out;
    }

    private static void rect(List<Line> out, float w, float d, float y, int colour) {
        out.add(new Line(0, y, 0, w, y, 0, colour, true));
        out.add(new Line(w, y, 0, w, y, d, colour, true));
        out.add(new Line(w, y, d, 0, y, d, colour, true));
        out.add(new Line(0, y, d, 0, y, 0, colour, true));
    }
}
