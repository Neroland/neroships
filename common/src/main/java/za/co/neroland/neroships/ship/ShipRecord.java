package za.co.neroland.neroships.ship;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;

/**
 * One ship. Holds no owner and nothing about any player: an opaque id, where its blocks are stored, where it is and
 * which way it faces.
 *
 * @param id        opaque id, unique per world, never reused while the record exists
 * @param dimension the dimension the ship sails in; its plot is in the same dimension
 * @param plotIndex the plot slot in that dimension's plot region
 * @param plotOrigin world cell of the plot's origin: ship-space {@code (0, 0, 0)}
 * @param size      the stored hull's extent (each axis at most 16)
 * @param helm      the helm cell in ship space; the ship's pivot is this cell's centre
 * @param pose      where the pivot is in the world and the ship's yaw (relative to its launch heading)
 * @param bow       the heading the bow pointed when the ship was launched (the helm's facing)
 * @param state     lifecycle state
 */
public record ShipRecord(int id, String dimension, int plotIndex, Cell plotOrigin, Cell size, Cell helm,
        ShipPose pose, Heading bow, ShipLifecycle state) {

    public static final Codec<ShipRecord> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("id").forGetter(ShipRecord::id),
            Codec.STRING.fieldOf("dimension").forGetter(ShipRecord::dimension),
            Codec.INT.fieldOf("plot_index").forGetter(ShipRecord::plotIndex),
            Cell.CODEC.fieldOf("plot_origin").forGetter(ShipRecord::plotOrigin),
            Cell.CODEC.fieldOf("size").forGetter(ShipRecord::size),
            Cell.CODEC.fieldOf("helm").forGetter(ShipRecord::helm),
            ShipPose.CODEC.fieldOf("pose").forGetter(ShipRecord::pose),
            Heading.CODEC.fieldOf("bow").forGetter(ShipRecord::bow),
            ShipLifecycle.CODEC.fieldOf("state").forGetter(ShipRecord::state)).apply(i, ShipRecord::new));

    public ShipRecord withState(ShipLifecycle next) {
        return new ShipRecord(id, dimension, plotIndex, plotOrigin, size, helm, pose, bow, next);
    }

    public ShipRecord withPose(ShipPose next) {
        return new ShipRecord(id, dimension, plotIndex, plotOrigin, size, helm, next, bow, state);
    }

    /** The pivot in ship space: the centre of the helm cell. */
    public Point3 pivot() {
        return new Point3(helm.x() + 0.5, helm.y() + 0.5, helm.z() + 0.5);
    }

    /** The transform for the current pose. */
    public ShipTransform transform() {
        return new ShipTransform(pose, pivot());
    }

    /** Which way the bow points now: the launch heading turned by the pose's nearest quarter turns. */
    public Heading currentBow() {
        return bow.rotate(pose.nearestQuarterTurns());
    }
}
