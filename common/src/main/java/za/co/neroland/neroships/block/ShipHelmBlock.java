package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import za.co.neroland.neroships.registry.ContentTable;
import za.co.neroland.neroships.registry.ModTags;
import za.co.neroland.neroships.server.ShipHelm;

/**
 * A helm (the Ship, Brass and Steel Helm share this class): the one block a ship needs. It faces the way it was placed
 * (away from the player), and that facing is the ship's bow. Using it with an empty hand launches the hull it belongs
 * to: every block connected to it by faces, within the size limits, moves into the ship's storage plot, and the
 * launcher owns the ship. On an afloat ship, using it takes (or leaves) the wheel, and sneaking and using it with empty
 * hands opens the helm screen. Everything is decided on the server ({@code server.ShipHelm}).
 *
 * <p>Every "is this a helm?" question asks {@link #isHelm}: the block tag {@code neroships:helms} and a horizontal
 * facing.
 */
public class ShipHelmBlock extends FittingBlock {

    public ShipHelmBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(properties, row);
    }

    /** Whether {@code state} is a helm: tagged {@code neroships:helms}, with a facing to read the bow from. */
    public static boolean isHelm(BlockState state) {
        return state.is(ModTags.HELMS) && state.hasProperty(HorizontalDirectionalBlock.FACING);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            ShipHelm.use(serverLevel, pos, serverPlayer, player.isSecondaryUseActive());
        }
        return InteractionResult.SUCCESS_SERVER;
    }
}
