package za.co.neroland.neroships.ship.buoyancy;

import java.util.ArrayList;
import java.util.List;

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
