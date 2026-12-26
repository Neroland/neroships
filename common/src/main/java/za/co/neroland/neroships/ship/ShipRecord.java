package za.co.neroland.neroships.ship;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import za.co.neroland.neroships.ship.crew.ShipCrew;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;

/**
 * One afloat ship: an opaque id, where its blocks are stored, where it is and which way it faces, whether it lies at
 * anchor, its name, and its crew (game UUIDs of its owner, captains and crew: the only player data NeroShips keeps,
 * erased with Core's player-data erasure and gone when the ship moors).
 *
 * @param id        opaque id, unique per world, never reused while the record exists
 * @param dimension the dimension the ship sails in; its plot is in the same dimension
 * @param plotIndex the plot slot in that dimension's plot region
 * @param plotOrigin world cell of the plot's origin: ship-space {@code (0, 0, 0)}
 * @param size      the stored hull's extent (at most the plot layout's width and height)
 * @param helm      the helm cell in ship space; the ship's pivot is this cell's centre
 * @param pose      where the pivot is in the world and the ship's yaw (relative to its launch heading)
 * @param bow       the heading the bow pointed when the ship was launched (the helm's facing)
 * @param state     lifecycle state
 * @param crew      owner, captains, crew and public boarding ({@link ShipCrew#NONE} for a ship launched before
 *                  0.1.0-beta.1)
 * @param name      the name its owner gave it; empty for none (cleaned by {@code ShipNames}, never logged)
 * @param anchored  whether it lies at anchor (its pose locked, the wheel ignored)
 * @param layout    the plot layout its plot belongs to ({@code PlotLayout.V1} for a ship launched before 0.1.0-beta.1)
 * @param waterline the height of the water's surface it floats on, {@link Double#NaN} when not known (a ship launched
 *                  on land, or before 0.1.0-beta.1, until it is found)
 * @param flood     water aboard through a breach, in cubic blocks (0 for a dry hull; see {@code Flooding})
 * @param sunk      how far below its floating draft it has sunk, in blocks (0 while it floats)
 */
public record ShipRecord(int id, String dimension, int plotIndex, Cell plotOrigin, Cell size, Cell helm,
        ShipPose pose, Heading bow, ShipLifecycle state, ShipCrew crew, String name, boolean anchored, int layout,
        double waterline, double flood, double sunk) {

    /** A record without flood water or sinking (older saves, new launches). */
    public ShipRecord(int id, String dimension, int plotIndex, Cell plotOrigin, Cell size, Cell helm,
            ShipPose pose, Heading bow, ShipLifecycle state, ShipCrew crew, String name, boolean anchored, int layout,
            double waterline) {
        this(id, dimension, plotIndex, plotOrigin, size, helm, pose, bow, state, crew, name, anchored, layout,
                waterline, 0, 0);
    }

    /** A first-layout record with no known waterline (as every ship read before 0.1.0-beta.1). */
    public ShipRecord(int id, String dimension, int plotIndex, Cell plotOrigin, Cell size, Cell helm,
            ShipPose pose, Heading bow, ShipLifecycle state, ShipCrew crew, String name, boolean anchored) {
        this(id, dimension, plotIndex, plotOrigin, size, helm, pose, bow, state, crew, name, anchored, 1, Double.NaN);
    }

    /** A record with no crew, no name and no anchor down (as every ship read before 0.1.0-beta.1). */
    public ShipRecord(int id, String dimension, int plotIndex, Cell plotOrigin, Cell size, Cell helm,
            ShipPose pose, Heading bow, ShipLifecycle state) {
        this(id, dimension, plotIndex, plotOrigin, size, helm, pose, bow, state, ShipCrew.NONE, "", false);
    }

    public ShipRecord {
        crew = crew == null ? ShipCrew.NONE : crew;
        name = name == null ? "" : name;
        flood = Double.isFinite(flood) ? Math.max(0, flood) : 0;
        sunk = Double.isFinite(sunk) ? Math.max(0, sunk) : 0;
    }

    public static final Codec<ShipRecord> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("id").forGetter(ShipRecord::id),
            Codec.STRING.fieldOf("dimension").forGetter(ShipRecord::dimension),
            Codec.INT.fieldOf("plot_index").forGetter(ShipRecord::plotIndex),
            Cell.CODEC.fieldOf("plot_origin").forGetter(ShipRecord::plotOrigin),
            Cell.CODEC.fieldOf("size").forGetter(ShipRecord::size),
            Cell.CODEC.fieldOf("helm").forGetter(ShipRecord::helm),
            ShipPose.CODEC.fieldOf("pose").forGetter(ShipRecord::pose),
            Heading.CODEC.fieldOf("bow").forGetter(ShipRecord::bow),
            ShipLifecycle.CODEC.fieldOf("state").forGetter(ShipRecord::state),
            ShipCrew.CODEC.optionalFieldOf("crew", ShipCrew.NONE).forGetter(ShipRecord::crew),
            Codec.STRING.optionalFieldOf("name", "").forGetter(ShipRecord::name),
            Codec.BOOL.optionalFieldOf("anchored", false).forGetter(ShipRecord::anchored),
            Codec.INT.optionalFieldOf("layout", 1).forGetter(ShipRecord::layout),
            Codec.DOUBLE.optionalFieldOf("waterline").forGetter(r -> Double.isNaN(r.waterline())
                    ? Optional.empty() : Optional.of(r.waterline())),
            Codec.DOUBLE.optionalFieldOf("flood", 0.0).forGetter(ShipRecord::flood),
            Codec.DOUBLE.optionalFieldOf("sunk", 0.0).forGetter(ShipRecord::sunk))
            .apply(i, (id, dimension, plotIndex, plotOrigin, size, helm, pose, bow, state, crew, name, anchored,
                    layout, waterline, flood, sunk) -> new ShipRecord(id, dimension, plotIndex, plotOrigin, size,
                            helm, pose, bow, state, crew, name, anchored, layout, waterline.orElse(Double.NaN), flood,
                            sunk)));

    public ShipRecord withState(ShipLifecycle next) {
        return new ShipRecord(id, dimension, plotIndex, plotOrigin, size, helm, pose, bow, next, crew, name, anchored,
                layout, waterline, flood, sunk);
    }

    public ShipRecord withPose(ShipPose next) {
        return new ShipRecord(id, dimension, plotIndex, plotOrigin, size, helm, next, bow, state, crew, name, anchored,
                layout, waterline, flood, sunk);
    }

    public ShipRecord withCrew(ShipCrew next) {
        return new ShipRecord(id, dimension, plotIndex, plotOrigin, size, helm, pose, bow, state, next, name, anchored,
                layout, waterline, flood, sunk);
    }

    public ShipRecord withName(String next) {
        return new ShipRecord(id, dimension, plotIndex, plotOrigin, size, helm, pose, bow, state, crew, next, anchored,
                layout, waterline, flood, sunk);
    }

    public ShipRecord withAnchored(boolean next) {
        return new ShipRecord(id, dimension, plotIndex, plotOrigin, size, helm, pose, bow, state, crew, name, next,
                layout, waterline, flood, sunk);
    }

    public ShipRecord withWaterline(double next) {
        return new ShipRecord(id, dimension, plotIndex, plotOrigin, size, helm, pose, bow, state, crew, name, anchored,
                layout, next, flood, sunk);
    }

    /**
     * This ship in another plot, at the end of a journey: in {@code nextDimension} at {@code nextPose}, in the air,
     * so with no waterline and not sunk.
     */
    public ShipRecord moved(String nextDimension, int nextPlotIndex, Cell nextPlotOrigin, int nextLayout,
            ShipPose nextPose) {
        return new ShipRecord(id, nextDimension, nextPlotIndex, nextPlotOrigin, size, helm, nextPose, bow, state,
                crew, name, anchored, nextLayout, Double.NaN, flood, 0);
    }

    /**
     * This record with flood water {@code nextFlood} (cubic blocks aboard) and sunk depth {@code nextSunk} (blocks
     * below the draft it would float at).
     */
    public ShipRecord withFlooding(double nextFlood, double nextSunk) {
        return new ShipRecord(id, dimension, plotIndex, plotOrigin, size, helm, pose, bow, state, crew, name, anchored,
                layout, waterline, nextFlood, nextSunk);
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
