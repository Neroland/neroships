package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The Ship's Lantern: a vanilla lantern (standing or hanging) with the bigger brass lamp's outline. */
public class ShipLanternBlock extends LanternBlock {

    private static final VoxelShape STANDING = Block.box(5, 0, 5, 11, 10, 11);
    private static final VoxelShape HANGING_SHAPE = Shapes.or(Block.box(5, 3, 5, 11, 13, 11), Block.box(7, 13, 7, 9, 16, 9));

    public ShipLanternBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HANGING) ? HANGING_SHAPE : STANDING;
    }
}
