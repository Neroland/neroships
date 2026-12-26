package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import za.co.neroland.neroships.registry.ModBlockEntities;

/** A Lift Drive's energy: burned by the airship it holds up. */
public class LiftDriveBlockEntity extends DriveBlockEntity {

    public static final int CAPACITY = 400_000;
    /** The most energy taken in at a time. */
    public static final int MAX_INSERT = 4_000;

    public LiftDriveBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LIFT.get(), pos, state, CAPACITY, MAX_INSERT);
    }
}
