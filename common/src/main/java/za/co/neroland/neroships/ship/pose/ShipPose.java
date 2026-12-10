package za.co.neroland.neroships.ship.pose;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Where a ship is: the world position of its pivot (three doubles, so a later drive can climb) and its yaw. Yaw only:
 * a ship never pitches or rolls.
 *
 * <p>Yaw is in degrees, clockwise as seen from above, relative to the heading the ship had when it was launched (a
 * freshly launched ship has yaw 0). Positive yaw turns +X towards +Z, the same sense as Minecraft's
 * {@code Rotation.CLOCKWISE_90}. Pure.
 */
public record ShipPose(double x, double y, double z, double yaw) {

    public static final Codec<ShipPose> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.fieldOf("x").forGetter(ShipPose::x),
            Codec.DOUBLE.fieldOf("y").forGetter(ShipPose::y),
            Codec.DOUBLE.fieldOf("z").forGetter(ShipPose::z),
            Codec.DOUBLE.fieldOf("yaw").forGetter(ShipPose::yaw)).apply(i, ShipPose::new));

    public ShipPose {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z) || !Double.isFinite(yaw)) {
            throw new IllegalArgumentException("pose must be finite");
        }
    }

    public Point3 position() {
        return new Point3(x, y, z);
    }

    /** Yaw normalised into [0, 360). */
    public double normalisedYaw() {
        double y = yaw % 360.0;
        return y < 0 ? y + 360.0 : y;
    }

    /** The nearest whole number of clockwise quarter turns, in 0..3 (ties round up). */
    public int nearestQuarterTurns() {
        return Math.floorMod((int) Math.floor(normalisedYaw() / 90.0 + 0.5), 4);
    }

    /** The same pose at another position. */
    public ShipPose at(double nx, double ny, double nz) {
        return new ShipPose(nx, ny, nz, yaw);
    }

    /** A pose with its pivot on the centre of block cell {@code (cx, cy, cz)}, turned {@code quarterTurns}. */
    public static ShipPose atCellCentre(int cx, int cy, int cz, int quarterTurns) {
        return new ShipPose(cx + 0.5, cy + 0.5, cz + 0.5, GridRotation.normalise(quarterTurns) * 90.0);
    }
}
