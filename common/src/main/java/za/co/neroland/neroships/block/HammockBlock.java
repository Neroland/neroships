package za.co.neroland.neroships.block;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.RenderShape;
//? if <26.2 {
/*import net.minecraft.world.level.block.entity.BlockEntity;
*///?}
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.neroships.registry.ContentTable;
import za.co.neroland.neroships.server.ShipNotices;

/**
 * The Hammock: a two-cell bed slung between posts. It sleeps and sets a spawn point exactly like a bed on land and on a
 * moored ship. Aboard an afloat ship sleeping is refused with a notice: the bed's place would be the ship's storage
 * plot, not where the ship is.
 *
 * <p>The hammock has no block entity. {@link BedBlock} creates a vanilla bed block entity, whose type
 * ({@code minecraft:bed}) accepts only vanilla beds, so placing a hammock (by hand, by the gallery or by a ship transfer)
 * threw "Invalid block entity minecraft:bed state". Below 26.2 the bed block entity only feeds the vanilla bed renderer; the
 * hammock is drawn from its own block model, so it renders as {@link RenderShape#MODEL} on every line.
 */
public class HammockBlock extends BedBlock {

    private final Map<Direction, VoxelShape> shapes;

    public HammockBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(DyeColor.WHITE, properties);
        this.shapes = ShipShapes.horizontal(row.shape());
    }

    // From 26.2 a bed has no block entity at all, so there is nothing to turn off.
    //? if <26.2 {
    /*@Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return null;
    }
    *///?}

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (ShipBlockPlaces.aboard(level, pos)) {
            if (player instanceof ServerPlayer serverPlayer) {
                ShipNotices.info(serverPlayer, Component.translatable("block.neroships.hammock"),
                        Component.translatable("neroships.hammock.afloat"));
            }
            return InteractionResult.SUCCESS;
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state.getValue(FACING));
    }
}
