package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import za.co.neroland.neroships.registry.ContentTable;

/**
 * The Lift Drive: holds a ship in the air while it has energy. How a ship flies on it is {@code server.ShipFlight}'s.
 */
public class LiftDriveBlock extends DriveBlock {

    public LiftDriveBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(properties, row);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LiftDriveBlockEntity(pos, state);
    }
}
