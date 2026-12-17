package za.co.neroland.neroships.item;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The Boatswain's Whistle: a use pipes a high call where the player stands (aboard a ship that is the ship), then
 * rests {@link #COOLDOWN_TICKS}. The rest is vanilla's item cooldown; nothing is stored.
 */
public class WhistleItem extends ShipItem {

    public static final int COOLDOWN_TICKS = 30;

    public WhistleItem(Properties properties) {
        super(properties);
    }

    @Override
    //? if >=1.21.2 {
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
    //?} else {
    /*public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player,
            InteractionHand hand) {
    *///?}
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            // The note block's flute, played high. Its constant is a plain SoundEvent from 26.4 and a holder before.
            //? if >=26.4 {
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.NOTE_BLOCK_FLUTE,
                    SoundSource.PLAYERS, 2.0F, 1.8F);
            //?} else {
            /*level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.NOTE_BLOCK_FLUTE.value(),
                    SoundSource.PLAYERS, 2.0F, 1.8F);
            *///?}
            //? if >=1.21.2 {
            player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
            //?} else {
            /*player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            *///?}
        }
        //? if >=1.21.2 {
        return InteractionResult.SUCCESS;
        //?} else {
        /*// Before 1.21.2 an item's use answers with the stack held.
        return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        *///?}
    }
}
