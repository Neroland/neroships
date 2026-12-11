package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * Waterlogging for NeroShips' own block classes. Whether a block has the {@code waterlogged} property is its content
 * table row's choice, read while the block's state definition is built: {@link #prime} stores it for the constructor
 * that is running on this thread, and {@link #consume} reads and clears it.
 */
public final class Waterlog {

    private static final ThreadLocal<Boolean> PENDING = new ThreadLocal<>();

    private Waterlog() {
    }

    /** Call inside {@code super(...)}: the next block built on this thread has (or has not) {@code waterlogged}. */
    public static <T> T prime(T properties, boolean waterloggable) {
        PENDING.set(waterloggable);
        return properties;
    }

    /** Read by {@code createBlockStateDefinition}; false when nothing was primed. */
    public static boolean pending() {
        Boolean value = PENDING.get();
        return value != null && value;
    }

    /** Clears the primed flag (call after {@code super(...)} returns). */
    public static void consume() {
        PENDING.remove();
    }

    public static boolean has(BlockState state) {
        return state.hasProperty(BlockStateProperties.WATERLOGGED);
    }

    public static boolean wet(BlockState state) {
        return has(state) && state.getValue(BlockStateProperties.WATERLOGGED);
    }

    /** {@code state} waterlogged when placed into a water source. */
    public static BlockState place(BlockState state, BlockPlaceContext context) {
        if (state == null || !has(state)) {
            return state;
        }
        //? if >=26.4 {
        return state.setValue(BlockStateProperties.WATERLOGGED, context.getClickedFluidState().isSourceOfType(Fluids.WATER));
        //?} else {
        /*return state.setValue(BlockStateProperties.WATERLOGGED,
                context.getLevel().getFluidState(context.getClickedPos()).isSourceOfType(Fluids.WATER));
        *///?}
    }

    /** Keeps the water flowing on a shape update. */
    //? if >=1.21.2 {
    public static void tick(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos) {
        if (wet(state)) {
            ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
    }
    //?} else {
    /*public static void tick(BlockState state, net.minecraft.world.level.LevelAccessor level, BlockPos pos) {
        if (wet(state)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
    }
    *///?}

    /** The fluid of a waterlogged state, or null to defer to the block. */
    public static FluidState fluid(BlockState state) {
        //? if >=26.4 {
        return wet(state) ? Fluids.WATER.getSource() : null;
        //?} else {
        /*return wet(state) ? Fluids.WATER.getSource(false) : null;
        *///?}
    }
}
