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
        //? if >=1.21.5 {
        return Shapes.rotateHorizontal(of(boxes));
        //?} else {
        /*java.util.EnumMap<Direction, VoxelShape> map = new java.util.EnumMap<>(Direction.class);
        map.put(Direction.NORTH, of(boxes));
        map.put(Direction.EAST, of(turnY(boxes, 1)));
        map.put(Direction.SOUTH, of(turnY(boxes, 2)));
        map.put(Direction.WEST, of(turnY(boxes, 3)));
        return map;
        *///?}
    }

    /** A floor shape (top toward the south) for each face and facing, like the face-attached blockstate models. */
    public static Map<AttachFace, Map<Direction, VoxelShape>> attached(int[][] boxes) {
        //? if >=1.21.5 {
        return Shapes.rotateAttachFace(Shapes.rotate(of(boxes), OctahedralGroup.BLOCK_ROT_X_90));
        //?} else {
        /*int[][] wall = turnX(boxes);
        return Map.of(AttachFace.WALL, horizontal(wall), AttachFace.FLOOR, horizontal(boxes),
                AttachFace.CEILING, horizontal(turnY(turnX(wall), 2)));
        *///?}
    }

    /** A shape drawn along y, for each axis (models: x turned {@code x=90 y=90}, z turned {@code x=90}). */
    public static Map<Direction.Axis, VoxelShape> pillar(int[][] boxes) {
        //? if >=1.21.5 {
        VoxelShape y = of(boxes);
        VoxelShape z = Shapes.rotate(y, OctahedralGroup.BLOCK_ROT_X_90);
        VoxelShape x = Shapes.rotate(z, OctahedralGroup.BLOCK_ROT_Y_90);
        return Map.of(Direction.Axis.X, x, Direction.Axis.Y, y, Direction.Axis.Z, z);
        //?} else {
        /*int[][] z = turnX(boxes);
        return Map.of(Direction.Axis.X, of(turnY(z, 1)), Direction.Axis.Y, of(boxes), Direction.Axis.Z, of(z));
        *///?}
    }

    /** A shape drawn for axis x (spanning x), turned for axis z (model {@code y=90}). */
    public static Map<Direction.Axis, VoxelShape> horizontalAxis(int[][] boxes) {
        //? if >=1.21.5 {
        VoxelShape x = of(boxes);
        return Map.of(Direction.Axis.X, x, Direction.Axis.Z, Shapes.rotate(x, OctahedralGroup.BLOCK_ROT_Y_90));
        //?} else {
        /*return Map.of(Direction.Axis.X, of(boxes), Direction.Axis.Z, of(turnY(boxes, 1)));
        *///?}
    }

    //? if <1.21.5 {
    /*// Before 1.21.5 Minecraft cannot turn a shape, so the boxes are turned in sixteenths before the union, exactly as
    // 1.21.5's Shapes.rotate turns them (y quarter: (x, y, z) to (16 - z, y, x); x quarter: (x, y, z) to
    // (x, z, 16 - y)).
    private static int[][] turnY(int[][] boxes, int quarters) {
        if (boxes == null || boxes.length == 0) {
            return boxes;
        }
        int[][] out = boxes;
        for (int q = 0; q < quarters; q++) {
            int[][] next = new int[out.length][];
            for (int i = 0; i < out.length; i++) {
                int[] b = out[i];
                next[i] = sorted(16 - b[2], b[1], b[0], 16 - b[5], b[4], b[3]);
            }
            out = next;
        }
        return out;
    }

    private static int[][] turnX(int[][] boxes) {
        if (boxes == null || boxes.length == 0) {
            return boxes;
        }
        int[][] out = new int[boxes.length][];
        for (int i = 0; i < boxes.length; i++) {
            int[] b = boxes[i];
            out[i] = sorted(b[0], b[2], 16 - b[1], b[3], b[5], 16 - b[4]);
        }
        return out;
    }

    private static int[] sorted(int x1, int y1, int z1, int x2, int y2, int z2) {
        return new int[] {Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2), Math.max(x1, x2), Math.max(y1, y2),
                Math.max(z1, z2)};
    }
    *///?}
}
