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

/**
 * The Ship's Lantern and the Stern Lantern: vanilla lanterns (standing or hanging) with their own outlines, the brass
 * lamp's or the tall crowned stern lamp's.
 */
public class ShipLanternBlock extends LanternBlock {

    private static final VoxelShape STANDING = Block.box(5, 0, 5, 11, 10, 11);
    private static final VoxelShape HANGING_SHAPE = Shapes.or(Block.box(5, 3, 5, 11, 13, 11), Block.box(7, 13, 7, 9, 16, 9));
    private static final VoxelShape STERN_STANDING = Block.box(4, 0, 4, 12, 14, 12);
    private static final VoxelShape STERN_HANGING = Block.box(4, 1, 4, 12, 16, 12);

    private final VoxelShape standing;
    private final VoxelShape hanging;

    public ShipLanternBlock(BlockBehaviour.Properties properties) {
        this(properties, false);
    }

    /** {@code stern}: the Stern Lantern's taller outline. */
    public ShipLanternBlock(BlockBehaviour.Properties properties, boolean stern) {
        super(properties);
        this.standing = stern ? STERN_STANDING : STANDING;
        this.hanging = stern ? STERN_HANGING : HANGING_SHAPE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HANGING) ? hanging : standing;
    }
}
