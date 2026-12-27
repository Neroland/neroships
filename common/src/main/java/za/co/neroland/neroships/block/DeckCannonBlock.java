package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
//? if >=1.21.2 {
import net.minecraft.world.level.redstone.Orientation;
//?}
import net.minecraft.world.phys.BlockHitResult;

import za.co.neroland.neroships.registry.ContentTable;
import za.co.neroland.neroships.server.Guns;

/**
 * The Deck Cannon. Using it with a shot loads it, using it loaded fires along the player's look ({@link Guns}); a
 * redstone signal fires it straight ahead. Its rest is the block's own scheduled tick, after which a gun aboard a ship
 * takes the next shot from the holds.
 */
public class DeckCannonBlock extends FittingBlock {

    public static final EnumProperty<CannonLoad> LOADED = EnumProperty.create("loaded", CannonLoad.class);

    public DeckCannonBlock(BlockBehaviour.Properties properties, ContentTable.Row row) {
        super(properties, row);
    }

    @Override
    protected BlockState defaults(BlockState state) {
        return state.setValue(LOADED, CannonLoad.NONE);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LOADED);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Guns.rested(level, pos, state);
    }

    /** Loads the gun from {@code stack}, or fires it. */
    private static void work(Level level, BlockPos pos, BlockState state, Player player, ItemStack stack) {
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer gunner)) {
            return;
        }
        CannonLoad load = CannonLoad.of(stack);
        if (state.getValue(LOADED) != CannonLoad.NONE) {
            Guns.fireBy(server, pos, state, gunner);
        } else if (load == CannonLoad.NONE) {
            player.sendOverlayMessage(Component.translatable("neroships.gun.needs_shot"));
        } else if (Guns.load(server, pos, state, load) && !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
    }

    //? if >=1.21.2 {
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block from, Orientation orientation,
            boolean moved) {
        signal(state, level, pos);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (CannonLoad.of(stack) == CannonLoad.NONE) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        work(level, pos, state, player, stack);
        return InteractionResult.SUCCESS;
    }
    //?} else if >=1.20.5 {
    /*@Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block from, BlockPos fromPos,
            boolean moved) {
        signal(state, level, pos);
    }

    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (CannonLoad.of(stack) == CannonLoad.NONE) {
            return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        work(level, pos, state, player, stack);
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?} else {
    /*@Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block from, BlockPos fromPos,
            boolean moved) {
        signal(state, level, pos);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        work(level, pos, state, player, player.getItemInHand(hand));
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?}

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        work(level, pos, state, player, ItemStack.EMPTY);
        return InteractionResult.SUCCESS;
    }
    //?}

    /** A signal fires a loaded gun once; it needs a new shot before the next, so a steady signal does no harm. */
    private static void signal(BlockState state, Level level, BlockPos pos) {
        if (level instanceof ServerLevel server && state.getValue(LOADED) != CannonLoad.NONE
                && level.hasNeighborSignal(pos)) {
            Guns.fireStraight(server, pos, state);
        }
    }

    public static Direction side(BlockState state) {
        return state.getValue(FACING);
    }
}
