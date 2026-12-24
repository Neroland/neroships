package za.co.neroland.neroships.ship.buoyancy;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import za.co.neroland.neroships.ship.hull.Cell;

/**
 * Where the water's surface is around a ship: the height its waterline sits at. Pure, over a {@link Probe}.
 *
 * <p>Each sample column is read from {@value #ABOVE} blocks above the keel down to {@value #BELOW} below it; the first
 * water block met from above gives that column's surface (the block's Y plus its fluid height). The waterline is the
 * median of the surfaces found; with none found it is {@link Double#NaN} (a ship launched on land), and the ship's
 * height is then never eased.
 */
public final class Waterline {

    /** Blocks above the keel a sample column is read from (a ship launched deep in a basin). */
    public static final int ABOVE = 24;
    /** Blocks below the keel a sample column is read to (a ship launched above the water). */
    public static final int BELOW = 8;

    /** The world's water. */
    public interface Probe {
        /**
         * The height of the water's surface in block {@code (x, y, z)}: its Y plus its fluid height, or
         * {@link Double#NaN} when the block holds no water (or is not loaded).
         */
        double surface(int x, int y, int z);
    }

    private Waterline() {
    }

    /**
     * The open columns around a hull (pairs: x, z): those beside its outline that hold none of its blocks. The water
     * under an overhanging side is never read, because its surface there is the side's underside, not the sea's.
     */
    public static List<Integer> around(List<Cell> hull) {
        Set<Cell> outline = new HashSet<>();
        for (Cell c : hull) {
            outline.add(new Cell(c.x(), 0, c.z()));
        }
        int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        Set<Cell> open = new LinkedHashSet<>();
        for (Cell c : hull) {
            for (int[] d : sides) {
                Cell n = new Cell(c.x() + d[0], 0, c.z() + d[1]);
                if (!outline.contains(n)) {
                    open.add(n);
                }
            }
        }
        List<Integer> xz = new ArrayList<>(open.size() * 2);
        for (Cell c : open) {
            xz.add(c.x());
            xz.add(c.z());
        }
        return xz;
    }

    /** The waterline over the columns {@code xz} (pairs: x, z), with the keel at {@code keelY}. */
    public static double find(int[] xz, int keelY, Probe probe) {
        List<Double> found = new ArrayList<>();
        for (int i = 0; i + 1 < xz.length; i += 2) {
            for (int y = keelY + ABOVE; y >= keelY - BELOW; y--) {
                double s = probe.surface(xz[i], y, xz[i + 1]);
                if (!Double.isNaN(s)) {
                    found.add(s);
                    break;
                }
            }
        }
        if (found.isEmpty()) {
            return Double.NaN;
        }
        found.sort(Double::compare);
        int n = found.size();
        return n % 2 == 1 ? found.get(n / 2) : (found.get(n / 2 - 1) + found.get(n / 2)) / 2;
    }
}
