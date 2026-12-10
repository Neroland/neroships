package za.co.neroland.neroships.ship;

import com.mojang.serialization.Codec;

/**
 * A cardinal heading on the block grid, in clockwise order as seen from above (north, east, south, west). Pure, so
 * the rotation rules are unit-tested without Minecraft; {@code ShipBlocks} converts to {@code Direction} and
 * {@code Rotation}.
 *
 * <p>Minecraft's axes: +X is east, +Z is south. A clockwise quarter turn maps north to east.
 */
public enum Heading {
    NORTH(0, -1),
    EAST(1, 0),
    SOUTH(0, 1),
    WEST(-1, 0);

    public static final Codec<Heading> CODEC = Codec.STRING.xmap(Heading::valueOf, Heading::name);

    private final int stepX;
    private final int stepZ;

    Heading(int stepX, int stepZ) {
        this.stepX = stepX;
        this.stepZ = stepZ;
    }

    public int stepX() {
        return stepX;
    }

    public int stepZ() {
        return stepZ;
    }

    /** This heading turned {@code quarterTurns} clockwise (negative turns anticlockwise). */
    public Heading rotate(int quarterTurns) {
        return values()[Math.floorMod(ordinal() + quarterTurns, 4)];
    }

    /** Clockwise quarter turns from {@code this} to {@code to}, in 0..3. */
    public int turnsTo(Heading to) {
        return Math.floorMod(to.ordinal() - ordinal(), 4);
    }

    /** The yaw of this heading in degrees, clockwise from north (north 0, east 90, south 180, west 270). */
    public double yawFromNorth() {
        return ordinal() * 90.0;
    }
}
