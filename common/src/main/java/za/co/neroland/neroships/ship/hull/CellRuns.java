package za.co.neroland.neroships.ship.hull;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.List;

/**
 * A set of cells in a box, as alternating run lengths (outside, inside, outside, ...) over the box's cells in y, x, z
 * order. A hull of tens of thousands of blocks becomes a few thousand small numbers, so a preview fits one packet. Pure.
 */
public final class CellRuns {

    private CellRuns() {
    }

    /** The runs of {@code cells}, all of which lie in the box at {@code min} of size {@code size}. */
    public static int[] encode(Collection<Cell> cells, Cell min, Cell size) {
        BitSet in = new BitSet();
        for (Cell c : cells) {
            in.set(((c.y() - min.y()) * size.x() + c.x() - min.x()) * size.z() + c.z() - min.z());
        }
        List<Integer> runs = new ArrayList<>();
        int at = 0;
        while (true) {
            int start = in.nextSetBit(at);
            if (start < 0) {
                break;
            }
            int end = in.nextClearBit(start);
            runs.add(start - at);
            runs.add(end - start);
            at = end;
        }
        return runs.stream().mapToInt(Integer::intValue).toArray();
    }

    /** The cells of {@code runs}; runs past the end of the box are dropped, so a bad packet cannot ask for more. */
    public static BitSet decode(int[] runs, Cell size) {
        BitSet in = new BitSet();
        long volume = (long) Math.max(0, size.x()) * Math.max(0, size.y()) * Math.max(0, size.z());
        long at = 0;
        for (int i = 0; i + 1 < runs.length; i += 2) {
            long start = at + Math.max(0, runs[i]);
            long end = Math.min(volume, start + Math.max(0, runs[i + 1]));
            if (start >= volume) {
                break;
            }
            in.set((int) start, (int) end);
            at = end;
        }
        return in;
    }
}
