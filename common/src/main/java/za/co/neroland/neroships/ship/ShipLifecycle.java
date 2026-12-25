package za.co.neroland.neroships.ship;

import com.mojang.serialization.Codec;

/**
 * Where a ship is in its life. A moored ship has no record at all: its blocks are ordinary world blocks again.
 * {@link #LAUNCHING}, {@link #MOORING} and {@link #TRAVELLING} exist only while a transfer's journal entry is open.
 */
public enum ShipLifecycle {
    /** Blocks are moving from the world into the ship's plot. */
    LAUNCHING,
    /** The blocks live in the plot; the plot's chunk is held loaded. */
    AFLOAT,
    /** Blocks are moving from the plot back into the world. */
    MOORING,
    /** Blocks are moving from the plot into a plot of another world. */
    TRAVELLING;

    public static final Codec<ShipLifecycle> CODEC = Codec.STRING.xmap(ShipLifecycle::valueOf, ShipLifecycle::name);
}
