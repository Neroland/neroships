package za.co.neroland.neroships.client;

import java.util.Arrays;

/**
 * A growable list of recorded block vertices in two flat arrays: per vertex {@value #FLOATS} floats (position x, y, z,
 * texture u, v, normal x, y, z) and {@value #INTS} ints (colour as ARGB, packed light). A vertex is begun with its
 * position and filled in by the setters, which write to the last vertex begun (and do nothing before the first), the
 * way a vertex consumer receives it. Used by {@code ShipMeshCache} to replay a ship's blocks each frame without
 * tessellating them again; plain Java, so it is tested without a game.
 */
public final class VertexStore {

    /** Floats per vertex: x, y, z, u, v, nx, ny, nz. */
    public static final int FLOATS = 8;
    /** Ints per vertex: colour (ARGB), packed light. */
    public static final int INTS = 2;

    private float[] floats;
    private int[] ints;
    private int count;

    /** A store with room for {@code capacity} vertices before it grows. */
    public VertexStore(int capacity) {
        int c = Math.max(1, capacity);
        floats = new float[c * FLOATS];
        ints = new int[c * INTS];
    }

    /** Begins a vertex at a position: white, no texture coordinates, no light, normal up. */
    public void begin(float x, float y, float z) {
        if ((count + 1) * FLOATS > floats.length) {
            int capacity = Math.max(count + 1, count + (count >> 1) + 16);
            floats = Arrays.copyOf(floats, capacity * FLOATS);
            ints = Arrays.copyOf(ints, capacity * INTS);
        }
        int f = count * FLOATS;
        floats[f] = x;
        floats[f + 1] = y;
        floats[f + 2] = z;
        floats[f + 3] = 0;
        floats[f + 4] = 0;
        floats[f + 5] = 0;
        floats[f + 6] = 1;
        floats[f + 7] = 0;
        int i = count * INTS;
        ints[i] = -1;
        ints[i + 1] = 0;
        count++;
    }

    /** The last vertex's colour, as ARGB. */
    public void colour(int argb) {
        if (count > 0) {
            ints[(count - 1) * INTS] = argb;
        }
    }

    /** The last vertex's colour from 0 to 255 components. */
    public void colour(int r, int g, int b, int a) {
        colour((a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | (b & 0xFF));
    }

    /** The last vertex's texture coordinates. */
    public void uv(float u, float v) {
        if (count > 0) {
            int f = (count - 1) * FLOATS;
            floats[f + 3] = u;
            floats[f + 4] = v;
        }
    }

    /** The last vertex's light, packed as block light in the low 16 bits and sky light in the high 16. */
    public void light(int packed) {
        if (count > 0) {
            ints[(count - 1) * INTS + 1] = packed;
        }
    }

    /** The last vertex's light from its two halves (what a vertex consumer's second texture coordinate carries). */
    public void light(int blockHalf, int skyHalf) {
        light((blockHalf & 0xFFFF) | skyHalf << 16);
    }

    /** The last vertex's normal. */
    public void normal(float x, float y, float z) {
        if (count > 0) {
            int f = (count - 1) * FLOATS;
            floats[f + 5] = x;
            floats[f + 6] = y;
            floats[f + 7] = z;
        }
    }

    /** The number of vertices recorded. */
    public int count() {
        return count;
    }

    /** Shrinks the arrays to the vertices recorded (once recording is done). */
    public void trim() {
        int c = Math.max(1, count);
        if (floats.length != c * FLOATS) {
            floats = Arrays.copyOf(floats, c * FLOATS);
            ints = Arrays.copyOf(ints, c * INTS);
        }
    }

    /** The float array, {@value #FLOATS} per vertex; read only, valid until the next {@link #begin}. */
    public float[] floats() {
        return floats;
    }

    /** The int array, {@value #INTS} per vertex; read only, valid until the next {@link #begin}. */
    public int[] ints() {
        return ints;
    }

    /** Bytes held by the arrays (approximate memory of the store). */
    public long bytes() {
        return 4L * floats.length + 4L * ints.length;
    }
}
