package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
//? if >=26.1 {
import net.minecraft.core.component.DataComponents;
//?}
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Dyeing the sail and the pennant: a dye in hand sets {@code color} and is used up (kept in creative). */
public final class Dyes {

    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);

    private Dyes() {
    }

    /** The dye colour {@code stack} carries, or null. */
    public static DyeColor of(ItemStack stack) {
        //? if >=26.1 {
        return stack.isEmpty() ? null : stack.get(DataComponents.DYE);
        //?} else {
        /*// Before 26.1 the colour is the dye item's own.
        return stack.getItem() instanceof net.minecraft.world.item.DyeItem dye ? dye.getDyeColor() : null;
        *///?}
    }

    /** Sets the colour at {@code pos} (server side); false when it already has it. */
    public static boolean apply(BlockState state, Level level, BlockPos pos, Player player, ItemStack stack,
            DyeColor colour) {
        if (state.getValue(COLOR) == colour) {
            return false;
        }
        level.setBlock(pos, state.setValue(COLOR, colour), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return true;
    }
}
