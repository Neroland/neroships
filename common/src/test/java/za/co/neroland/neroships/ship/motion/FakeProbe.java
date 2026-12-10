package za.co.neroland.neroships.ship.motion;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import za.co.neroland.neroships.ship.pose.Box3;

/**
 * A small world for {@link MoveRule}: a flat sea with its surface at {@code y = 0} (water from {@code -depth} to 0),
 * a solid floor below it, solid blocks set by hand and columns that read as unloaded.
 */
final class FakeProbe implements MoveProbe {

    static final Box3 FULL = new Box3(0, 0, 0, 1, 1, 1);

    private final int depth;
    private final Set<Long> solid = new HashSet<>();
    private final Map<Long, Integer> shallow = new HashMap<>();
    private final Set<Long> unloaded = new HashSet<>();

    FakeProbe(int depth) {
        this.depth = depth;
    }

    private static long key(int x, int y, int z) {
        return ((long) (x & 0xFFFFF) << 40) | ((long) (y & 0xFFFFF) << 20) | (z & 0xFFFFF);
    }

    FakeProbe solid(int x, int y, int z) {
        solid.add(key(x, y, z));
        return this;
    }

    /** A wall of solid blocks at {@code x}, for z in {@code [z0, z1]} and y in {@code [y0, y1]}. */
    FakeProbe wallX(int x, int z0, int z1, int y0, int y1) {
        for (int z = z0; z <= z1; z++) {
            for (int y = y0; y <= y1; y++) {
                solid(x, y, z);
            }
        }
        return this;
    }

    /** Column {@code (x, z)} holds only {@code water} blocks of water, the rest is floor. */
    FakeProbe shallow(int x, int z, int water) {
        shallow.put(key(x, 0, z), water);
        return this;
    }

    FakeProbe unloaded(int x, int z) {
        unloaded.add(key(x, 0, z));
        return this;
    }

    private int depthAt(int x, int z) {
        return shallow.getOrDefault(key(x, 0, z), depth);
    }

    @Override
    public boolean loaded(int x, int z) {
        return !unloaded.contains(key(x, 0, z));
    }

    @Override
    public List<Box3> collision(int x, int y, int z) {
        if (solid.contains(key(x, y, z))) {
            return List.of(FULL);
        }
        // The sea floor: everything below the water column is solid.
        return y < 1 - depthAt(x, z) ? List.of(FULL) : List.of();
    }

    @Override
    public boolean water(int x, int y, int z) {
        return y <= 0 && y >= 1 - depthAt(x, z) && !solid.contains(key(x, y, z));
    }
}
