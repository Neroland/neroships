package za.co.neroland.neroships.block;

import java.util.Map;

import com.mojang.math.OctahedralGroup;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Turns the content table's boxes (sixteenths, drawn facing north) into the shapes each block state uses, with the
 * same quarter turns the blockstate models use, so the outline and collision match the model.
 */
public final class ShipShapes {

    private ShipShapes() {
    }

    /** The union of {@code boxes} (a whole cube when there are none). */
    public static VoxelShape of(int[][] boxes) {
        if (boxes == null || boxes.length == 0) {
            return Shapes.block();
        }
        VoxelShape shape = Shapes.empty();
        for (int[] b : boxes) {
            shape = Shapes.or(shape, Block.box(b[0], b[1], b[2], b[3], b[4], b[5]));
        }
        return shape.optimize();
    }

    /** A north-facing shape turned to each horizontal facing (model {@code y} 0, 90, 180, 270). */
    public static Map<Direction, VoxelShape> horizontal(int[][] boxes) {
        return Shapes.rotateHorizontal(of(boxes));
    }

    /** A floor shape (top toward the south) for each face and facing, like the face-attached blockstate models. */
    public static Map<AttachFace, Map<Direction, VoxelShape>> attached(int[][] boxes) {
        return Shapes.rotateAttachFace(Shapes.rotate(of(boxes), OctahedralGroup.BLOCK_ROT_X_90));
    }

    /** A shape drawn along y, for each axis (models: x turned {@code x=90 y=90}, z turned {@code x=90}). */
    public static Map<Direction.Axis, VoxelShape> pillar(int[][] boxes) {
        VoxelShape y = of(boxes);
        VoxelShape z = Shapes.rotate(y, OctahedralGroup.BLOCK_ROT_X_90);
        VoxelShape x = Shapes.rotate(z, OctahedralGroup.BLOCK_ROT_Y_90);
        return Map.of(Direction.Axis.X, x, Direction.Axis.Y, y, Direction.Axis.Z, z);
    }

    /** A shape drawn for axis x (spanning x), turned for axis z (model {@code y=90}). */
    public static Map<Direction.Axis, VoxelShape> horizontalAxis(int[][] boxes) {
        VoxelShape x = of(boxes);
        return Map.of(Direction.Axis.X, x, Direction.Axis.Z, Shapes.rotate(x, OctahedralGroup.BLOCK_ROT_Y_90));
    }
}
