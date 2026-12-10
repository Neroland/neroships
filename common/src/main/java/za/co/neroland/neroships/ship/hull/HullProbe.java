package za.co.neroland.neroships.ship.hull;

/** What {@link HullScanner} sees at one cell. The world adapter answers from block states; tests answer from a set. */
@FunctionalInterface
public interface HullProbe {

    enum Kind {
        /** Part of a hull: any block that is not air, a liquid or unbreakable. */
        HULL,
        /** Outside every hull: air, water and other liquids, unbreakable blocks. */
        OUTSIDE,
        /** Not loaded: a hull that reaches here cannot be launched. */
        UNLOADED
    }

    Kind at(int x, int y, int z);
}
