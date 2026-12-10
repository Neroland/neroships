package za.co.neroland.neroships.ship.deck;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import za.co.neroland.neroships.ship.pose.Box3;

/** A ship made of full blocks set by hand, in ship cells. */
final class FakeDeck implements DeckShapes {

    static final Box3 FULL = new Box3(0, 0, 0, 1, 1, 1);

    private final Set<Long> solid = new HashSet<>();
    int asked;

    private static long key(int x, int y, int z) {
        return ((long) (x & 0xFFFFF) << 40) | ((long) (y & 0xFFFFF) << 20) | (z & 0xFFFFF);
    }

    FakeDeck solid(int x, int y, int z) {
        solid.add(key(x, y, z));
        return this;
    }

    /** A one-block-thick deck at ship y 0, {@code length} by {@code width}. */
    FakeDeck deck(int length, int width) {
        for (int x = 0; x < length; x++) {
            for (int z = 0; z < width; z++) {
                solid(x, 0, z);
            }
        }
        return this;
    }

    @Override
    public List<Box3> collision(int x, int y, int z) {
        asked++;
        return solid.contains(key(x, y, z)) ? List.of(FULL) : List.of();
    }
}
