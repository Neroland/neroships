package za.co.neroland.neroships.ship.hull;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/**
 * The outline of a set of cells: every edge of the block grid where the set's surface bends, with edges in a line joined
 * into one. A flat deck therefore draws as its rim and not as a grid of blocks. Pure.
 */
public final class HullEdges {

    /** One straight edge between two grid corners, relative to the box. */
    public record Edge(int x1, int y1, int z1, int x2, int y2, int z2) {
    }

    private HullEdges() {
    }

    /**
     * The outline of {@code cells} (as {@link CellRuns} orders them) in a box of size {@code size}: at most {@code limit}
     * edges.
     */
    public static List<Edge> of(BitSet cells, Cell size, int limit) {
        List<Edge> out = new ArrayList<>();
        int[] n = {size.x(), size.y(), size.z()};
        for (int axis = 0; axis < 3; axis++) {
            int u = (axis + 1) % 3;
            int v = (axis + 2) % 3;
            int[] c = new int[3];
            for (c[u] = 0; c[u] <= n[u]; c[u]++) {
                for (c[v] = 0; c[v] <= n[v]; c[v]++) {
                    int from = -1;
                    for (int a = 0; a <= n[axis]; a++) {
                        c[axis] = a;
                        boolean edge = a < n[axis] && bends(cells, size, c, u, v);
                        if (edge && from < 0) {
                            from = a;
                        } else if (!edge && from >= 0) {
                            if (out.size() >= limit) {
                                return out;
                            }
                            out.add(edge(c, axis, from, a));
                            from = -1;
                        }
                    }
                }
            }
        }
        return out;
    }

    private static Edge edge(int[] c, int axis, int from, int to) {
        int[] p = c.clone();
        int[] q = c.clone();
        p[axis] = from;
        q[axis] = to;
        return new Edge(p[0], p[1], p[2], q[0], q[1], q[2]);
    }

    /** Whether the surface bends at the edge starting at corner {@code c}: the four cells around it are not flat. */
    private static boolean bends(BitSet cells, Cell size, int[] c, int u, int v) {
        boolean a = at(cells, size, c, u, v, -1, -1);
        boolean b = at(cells, size, c, u, v, 0, -1);
        boolean d = at(cells, size, c, u, v, -1, 0);
        boolean e = at(cells, size, c, u, v, 0, 0);
        int count = (a ? 1 : 0) + (b ? 1 : 0) + (d ? 1 : 0) + (e ? 1 : 0);
        // One or three: a corner. Two: flat when side by side, two touching corners when diagonal.
        return count == 1 || count == 3 || count == 2 && a == e;
    }

    private static boolean at(BitSet cells, Cell size, int[] c, int u, int v, int du, int dv) {
        int x = c[0] + (u == 0 ? du : v == 0 ? dv : 0);
        int y = c[1] + (u == 1 ? du : v == 1 ? dv : 0);
        int z = c[2] + (u == 2 ? du : v == 2 ? dv : 0);
        if (x < 0 || y < 0 || z < 0 || x >= size.x() || y >= size.y() || z >= size.z()) {
            return false;
        }
        return cells.get((y * size.x() + x) * size.z() + z);
    }
}
