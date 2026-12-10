package za.co.neroland.neroships.ship.motion;

import java.util.List;

import za.co.neroland.neroships.ship.pose.Box3;

/**
 * What {@link MoveRule} may ask the world, block by block. The live implementation reads only chunks that are already
 * loaded and never loads one; tests use a fake.
 */
public interface MoveProbe {

    /** Whether the chunk holding block column {@code (x, z)} is loaded. Nothing else is asked about an unloaded one. */
    boolean loaded(int x, int z);

    /**
     * The collision boxes of the block at {@code (x, y, z)}, relative to that block's corner (a full block is
     * {@code 0..1} on each axis). Fluids have none; empty when nothing solid is there.
     */
    List<Box3> collision(int x, int y, int z);

    /** Whether the block at {@code (x, y, z)} holds water (a source, flowing water or a waterlogged block). */
    boolean water(int x, int y, int z);
}
