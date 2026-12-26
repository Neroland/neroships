package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import za.co.neroland.neroships.registry.ContentTable;

/**
 * The Star Drive: takes an airship from the top of one world's sky to another world. How it does is
 * {@code server.StarTravel}'s.
 */
public class StarDriveBlock extends DriveBlock {

    public StarDriveBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(properties, row);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StarDriveBlockEntity(pos, state);
    }
}
