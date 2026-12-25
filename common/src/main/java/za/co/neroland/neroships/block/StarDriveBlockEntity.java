package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import za.co.neroland.neroships.registry.ModBlockEntities;

/** A Star Drive's energy: spent on journeys between worlds. */
public class StarDriveBlockEntity extends DriveBlockEntity {

    public static final int CAPACITY = 1_000_000;
    /** The most energy taken in at a time. */
    public static final int MAX_INSERT = 10_000;

    public StarDriveBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STAR.get(), pos, state, CAPACITY, MAX_INSERT);
    }
}
