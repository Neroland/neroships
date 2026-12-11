package za.co.neroland.neroships.progression;

import java.util.ArrayList;
import java.util.List;

/**
 * The rising-edge rule for the {@code neroships:ships_launched} threshold channel: which thresholds a change of the
 * world's launch total crosses. Pure. A total that does not rise crosses nothing; a jump crosses every threshold
 * between.
 */
public final class LaunchThresholds {

    /** The thresholds, ascending. */
    public static final long[] THRESHOLDS = {1, 10, 25, 50, 100, 250, 500, 1000};

    private LaunchThresholds() {
    }

    /** The thresholds crossed going from {@code before} to {@code after}, ascending. */
    public static List<Long> crossed(long before, long after) {
        List<Long> out = new ArrayList<>();
        if (after <= before) {
            return out;
        }
        for (long t : THRESHOLDS) {
            if (before < t && after >= t) {
                out.add(t);
            }
        }
        return out;
    }
}
