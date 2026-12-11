package za.co.neroland.neroships.ship.buoyancy;

/**
 * A ship's mass in tonnes: its blocks ({@code structure}) and what its containers hold ({@code cargo}). Pure.
 *
 * <p>Cargo is counted by filled slots, {@value #TONNES_PER_FILLED_SLOT} tonnes each, whatever the stack: a full hold
 * of 27 slots weighs about half a tonne more than an empty one. Counted when the ship launches and again, at most once
 * a second, after a block or a container aboard changes; never every tick.
 *
 * @param structure the blocks' mass, before the multiplier
 * @param cargo     the filled slots' mass, before the multiplier
 * @param blocks    how many blocks the ship has
 */
public record ShipMass(double structure, double cargo, int blocks) {

    /** Tonnes added by one filled container slot. */
    public static final double TONNES_PER_FILLED_SLOT = 0.02;

    public static final ShipMass NONE = new ShipMass(0, 0, 0);

    public ShipMass {
        if (structure < 0 || cargo < 0 || blocks < 0) {
            throw new IllegalArgumentException("mass must not be negative");
        }
    }

    /** The mass of {@code filledSlots} filled container slots. */
    public static double cargoOf(int filledSlots) {
        return Math.max(0, filledSlots) * TONNES_PER_FILLED_SLOT;
    }

    /** The whole mass with the server's multiplier applied. */
    public double total(double multiplier) {
        return (structure + cargo) * Math.max(0, multiplier);
    }

    public ShipMass withCargo(double next) {
        return new ShipMass(structure, Math.max(0, next), blocks);
    }

    /** Sums block classes into a structure mass. */
    public static final class Builder {
        private double structure;
        private int blocks;

        public Builder add(MassClass block) {
            if (block != MassClass.NONE) {
                structure += block.tonnes();
                blocks++;
            }
            return this;
        }

        public ShipMass build(double cargo) {
            return new ShipMass(structure, Math.max(0, cargo), blocks);
        }
    }
}
