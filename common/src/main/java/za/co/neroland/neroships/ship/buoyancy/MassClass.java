package za.co.neroland.neroships.ship.buoyancy;

/**
 * How heavy one block of a ship is, in tonnes (a made-up unit: one block of water weighs one tonne). A block's class
 * comes from the block tags {@code neroships:mass/light}, {@code neroships:mass/medium}, {@code neroships:mass/heavy}
 * and {@code neroships:mass/very_heavy}; a block in none of them is {@link #DEFAULT}, and air weighs nothing. Pure.
 */
public enum MassClass {
    /** Air and other empty cells. */
    NONE(0.0),
    /** Wool, carpet, leaves, ladders, torches, and NeroShips' own wood, canvas and rope: lighter than water. */
    LIGHT(0.15),
    /** Anything not tagged. */
    DEFAULT(0.4),
    /** Wood: planks, logs, wooden stairs, slabs, fences, doors, chests and barrels. */
    MEDIUM(0.5),
    /** Stone, bricks, furnaces, and NeroShips' brass and steel. */
    HEAVY(2.0),
    /** Metal and mineral blocks, anvils, obsidian. */
    VERY_HEAVY(6.0);

    private final double tonnes;

    MassClass(double tonnes) {
        this.tonnes = tonnes;
    }

    /** The block's mass in tonnes, before the server's mass multiplier. */
    public double tonnes() {
        return tonnes;
    }
}
