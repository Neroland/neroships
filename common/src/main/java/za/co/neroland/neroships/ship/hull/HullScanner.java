package za.co.neroland.neroships.ship.hull;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Finds a hull: every cell connected by faces to the start cell (the helm) that the probe calls {@link HullProbe.Kind#HULL}.
 * Breadth first; stops as soon as the hull is too large in any axis or has too many blocks, so the work is bounded by
 * the limits, never by the world. Pure.
 */
public final class HullScanner {

    /** The proof's limits: a hull fits in 16 by 16 by 16 and has at most 512 blocks. */
    public static final Limits PROOF_LIMITS = new Limits(16, 512);

    private static final int[][] FACES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    /** Hull limits: the largest extent along each horizontal axis, the tallest, and the most blocks. */
    public record Limits(int maxSpan, int maxHeight, int maxBlocks) {
        public Limits {
            if (maxSpan < 1 || maxHeight < 1 || maxBlocks < 1) {
                throw new IllegalArgumentException("limits must be positive");
            }
        }

        /** The same extent along every axis. */
        public Limits(int maxSpan, int maxBlocks) {
            this(maxSpan, maxSpan, maxBlocks);
        }
    }

    public enum Status {
        OK,
        /** The start cell is not a hull block. */
        NOT_HULL,
        TOO_MANY_BLOCKS,
        TOO_LARGE,
        /** Taller than the height limit. */
        TOO_TALL,
        UNLOADED
    }

    /**
     * The scan's outcome. On {@link Status#OK}, {@code cells} is every hull cell (start first) and {@code min}/{@code max}
     * are its inclusive bounds; otherwise {@code cells} is empty. A failed scan still tells how far it came:
     * {@code reached} is every cell it had taken (all of them on success) and {@code stoppedAt} the cell it stopped at,
     * or null, so the launch preview can show where the trouble is.
     */
    public record Result(Status status, List<Cell> cells, Cell min, Cell max, List<Cell> reached, Cell stoppedAt) {

        public boolean ok() {
            return status == Status.OK;
        }

        /** Size along each axis (inclusive bounds), or zero when the scan failed. */
        public Cell size() {
            return ok() ? new Cell(max.x() - min.x() + 1, max.y() - min.y() + 1, max.z() - min.z() + 1) : Cell.ZERO;
        }

        static Result failed(Status status, List<Cell> reached, Cell stoppedAt) {
            return new Result(status, List.of(), Cell.ZERO, Cell.ZERO, List.copyOf(reached), stoppedAt);
        }
    }

    private HullScanner() {
    }

    public static Result scan(Cell start, HullProbe probe, Limits limits) {
        HullProbe.Kind first = probe.at(start.x(), start.y(), start.z());
        if (first == HullProbe.Kind.UNLOADED) {
            return Result.failed(Status.UNLOADED, List.of(), start);
        }
        if (first != HullProbe.Kind.HULL) {
            return Result.failed(Status.NOT_HULL, List.of(), start);
        }
        List<Cell> cells = new ArrayList<>();
        Set<Cell> seen = new HashSet<>(Math.min(1 << 16, limits.maxBlocks() * 2));
        ArrayDeque<Cell> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        int minX = start.x();
        int minY = start.y();
        int minZ = start.z();
        int maxX = minX;
        int maxY = minY;
        int maxZ = minZ;
        while (!queue.isEmpty()) {
            Cell c = queue.poll();
            cells.add(c);
            if (cells.size() > limits.maxBlocks()) {
                return Result.failed(Status.TOO_MANY_BLOCKS, cells, c);
            }
            minX = Math.min(minX, c.x());
            minY = Math.min(minY, c.y());
            minZ = Math.min(minZ, c.z());
            maxX = Math.max(maxX, c.x());
            maxY = Math.max(maxY, c.y());
            maxZ = Math.max(maxZ, c.z());
            if (maxX - minX + 1 > limits.maxSpan() || maxZ - minZ + 1 > limits.maxSpan()) {
                return Result.failed(Status.TOO_LARGE, cells, c);
            }
            if (maxY - minY + 1 > limits.maxHeight()) {
                return Result.failed(Status.TOO_TALL, cells, c);
            }
            for (int[] f : FACES) {
                Cell n = c.offset(f[0], f[1], f[2]);
                if (seen.contains(n)) {
                    continue;
                }
                HullProbe.Kind kind = probe.at(n.x(), n.y(), n.z());
                if (kind == HullProbe.Kind.UNLOADED) {
                    return Result.failed(Status.UNLOADED, cells, n);
                }
                seen.add(n);
                if (kind == HullProbe.Kind.HULL) {
                    queue.add(n);
                }
            }
        }
        List<Cell> hull = List.copyOf(cells);
        return new Result(Status.OK, hull, new Cell(minX, minY, minZ), new Cell(maxX, maxY, maxZ), hull, null);
    }
}
