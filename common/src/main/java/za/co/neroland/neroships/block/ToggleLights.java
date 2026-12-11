package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The switch shared by the Signal Lamp and the Harbour Light: a use flips {@code lit}; a rising redstone edge switches
 * it on and a falling edge off ({@code powered} remembers the last signal, so a steady signal changes nothing).
 */
public final class ToggleLights {

    private ToggleLights() {
    }

    /** Flips {@code lit} (server side). */
    public static void use(BlockState state, Level level, BlockPos pos) {
        boolean lit = !state.getValue(BlockStateProperties.LIT);
        level.setBlock(pos, state.setValue(BlockStateProperties.LIT, lit), Block.UPDATE_ALL);
        Vec3 at = ShipBlockPlaces.seen(level, pos, 0);
        //? if >=1.20.3 {
        level.playSound(null, at.x, at.y, at.z, lit ? SoundEvents.COPPER_BULB_TURN_ON : SoundEvents.COPPER_BULB_TURN_OFF,
                SoundSource.BLOCKS, 0.6F, 1.0F);
        //?} else {
        /*// Before 1.20.3 there is no copper bulb: a lever's click, higher when lit.
        level.playSound(null, at.x, at.y, at.z, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3F, lit ? 0.6F : 0.5F);
        *///?}
    }

    /** Follows a change of the redstone signal (server side). */
    public static void signal(BlockState state, Level level, BlockPos pos) {
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(BlockStateProperties.POWERED)) {
            level.setBlock(pos, state.setValue(BlockStateProperties.POWERED, powered)
                    .setValue(BlockStateProperties.LIT, powered), Block.UPDATE_ALL);
        }
    }
}
