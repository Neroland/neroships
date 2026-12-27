package za.co.neroland.neroships.item;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.server.ShotHits;
import za.co.neroland.neroships.ship.combat.Leap;
import za.co.neroland.neroships.ship.pose.Point3;

/**
 * Boarding Line: look at a ship within twenty blocks and swing over to her deck. The fall at the end of a swing does no
 * harm while the line is still in hand.
 */
public class BoardingLineItem extends ShipItem {

    public static final int COOLDOWN_TICKS = 60;

    public BoardingLineItem(Properties properties) {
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
        if (level instanceof ServerLevel server && !player.isPassenger()) {
            if (swing(server, player)) {
                //? if >=1.21.2 {
                player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
                //?} else {
                /*player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
                *///?}
            } else {
                player.sendOverlayMessage(Component.translatable("neroships.boarding_line.nothing"));
            }
        }
        //? if >=1.21.2 {
        return InteractionResult.SUCCESS;
        //?} else {
        /*// Before 1.21.2 an item's use answers with the stack held.
        return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        *///?}
    }

    private static boolean swing(ServerLevel level, Player player) {
        BlockPos under = ShipBodies.plotCellAt(level, player.getX(), player.getY() - 0.2, player.getZ());
        ShipBodies.Body own = under == null ? null : ShipBodies.hullAt(level, under);
        Vec3 eyes = player.getEyePosition();
        ShotHits.ShipHit hit = ShotHits.nearest(level, player, eyes, eyes.add(player.getLookAngle().scale(Leap.REACH)),
                own == null ? 0 : own.shipId());
        if (hit == null) {
            return false;
        }
        Vec3 land = ShotHits.footing(level, hit);
        Point3 speed = Leap.speed(new Point3(player.getX(), player.getY(), player.getZ()),
                new Point3(land.x, land.y, land.z));
        player.setDeltaMovement(speed.x(), speed.y(), speed.z());
        // A player's own computer moves them: this sends the push there.
        //? if >=26.3 {
        player.syncVelocity = true;
        //?} else {
        /*player.hurtMarked = true;
        *///?}
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW,
                SoundSource.PLAYERS, 1.0F, 0.7F);
        return true;
    }

    //? if >=1.21.5 {
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity holder, EquipmentSlot slot) {
        soften(stack, holder);
    }
    //?} else {
    /*@Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        soften(stack, holder);
    }
    *///?}

    private void soften(ItemStack stack, Entity holder) {
        //? if >=1.21.2 {
        boolean swinging = holder instanceof Player player && player.getCooldowns().isOnCooldown(stack);
        //?} else {
        /*boolean swinging = holder instanceof Player player && player.getCooldowns().isOnCooldown(this);
        *///?}
        if (swinging) {
            holder.resetFallDistance();
        }
    }
}
