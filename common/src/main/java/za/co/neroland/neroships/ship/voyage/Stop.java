package za.co.neroland.neroships.ship.voyage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import za.co.neroland.neroships.ship.hull.Cell;

/**
 * A berth a ship knows: the dimension and block of its Berth Marker, and the berth's name when the ship last lay there
 * (possibly empty), and what the Cargo Hoists there do for her. Two stops are the same berth when their markers are. Pure.
 */
public record Stop(String dimension, Cell marker, String name, CargoOrder cargo) {

    public static final Codec<Stop> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("dimension").forGetter(Stop::dimension),
            Cell.CODEC.fieldOf("marker").forGetter(Stop::marker),
            Codec.STRING.optionalFieldOf("name", "").forGetter(Stop::name),
            CargoOrder.CODEC.optionalFieldOf("cargo", CargoOrder.NONE).forGetter(Stop::cargo))
            .apply(i, Stop::new));

    /** A berth with no orders for the hoists there. */
    public Stop(String dimension, Cell marker, String name) {
        this(dimension, marker, name, CargoOrder.NONE);
    }

    /** The same stop under the name its berth has now. */
    public Stop named(String now) {
        return new Stop(dimension, marker, now, cargo);
    }

    public Stop withCargo(CargoOrder order) {
        return new Stop(dimension, marker, name, order);
    }

    /** Whether {@code other} is the same berth, whatever it was called. */
    public boolean sameBerth(Stop other) {
        return other != null && marker.equals(other.marker) && dimension.equals(other.dimension);
    }

    /** Blocks over the water from {@code (x, z)} to the marker. */
    public double distance(double x, double z) {
        return Math.hypot(marker.x() + 0.5 - x, marker.z() + 0.5 - z);
    }

    /** The marker's bearing from {@code (x, z)}, clockwise degrees from north in [0, 360). */
    public double bearing(double x, double z) {
        double b = Math.toDegrees(Math.atan2(marker.x() + 0.5 - x, z - marker.z() - 0.5));
        return b < 0 ? b + 360.0 : b;
    }
}
