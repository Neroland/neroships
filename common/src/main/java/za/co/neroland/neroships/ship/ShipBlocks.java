package za.co.neroland.neroships.ship;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.GridRotation;

/** Converts the pure ship values to Minecraft's: cells to positions, headings to directions, quarter turns to rotations. */
public final class ShipBlocks {

    private ShipBlocks() {
    }

    public static BlockPos pos(Cell c) {
        return new BlockPos(c.x(), c.y(), c.z());
    }

    public static Cell cell(BlockPos p) {
        return new Cell(p.getX(), p.getY(), p.getZ());
    }

    /** The heading of a horizontal direction (anything else counts as north). */
    public static Heading heading(Direction d) {
        return switch (d) {
            case EAST -> Heading.EAST;
            case SOUTH -> Heading.SOUTH;
            case WEST -> Heading.WEST;
            default -> Heading.NORTH;
        };
    }

    public static Direction direction(Heading h) {
        return switch (h) {
            case NORTH -> Direction.NORTH;
            case EAST -> Direction.EAST;
            case SOUTH -> Direction.SOUTH;
            case WEST -> Direction.WEST;
        };
    }

    /** Clockwise quarter turns as Minecraft's rotation (one quarter turn = {@link Rotation#CLOCKWISE_90}). */
    public static Rotation rotation(int quarterTurns) {
        return switch (GridRotation.normalise(quarterTurns)) {
            case 1 -> Rotation.CLOCKWISE_90;
            case 2 -> Rotation.CLOCKWISE_180;
            case 3 -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }
}
