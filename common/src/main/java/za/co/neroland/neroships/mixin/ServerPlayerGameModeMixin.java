package za.co.neroland.neroships.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

import za.co.neroland.neroships.server.LaunchPreviews;
import za.co.neroland.neroships.server.ShipCombat;
import za.co.neroland.neroships.use.ShipUse;

/**
 * The ship's permissions where a player breaks or uses a block aboard. Breaking: a player who may not change the ship
 * ({@code CrewRules.mayEdit}) may not start or finish breaking its blocks, and nobody breaks an afloat ship's Ship Helm
 * (the ship's pivot); the player is told why and the block is sent again (undoing the client's prediction). Aborting is
 * left to vanilla. Using (right-click on a block, placing against it included): refused, with the reason, when
 * {@code CrewRules} does not let the player use that block ({@code ShipUse.refusesUse}); vanilla's packet handler then
 * sends the block and its neighbour again. Server only; the server's own afloat ships and records decide.
 */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {

    @Shadow
    @Final
    protected ServerPlayer player;

    @Inject(method = "handleBlockBreakAction(Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket$Action;"
            + "Lnet/minecraft/core/Direction;II)V", at = @At("HEAD"), cancellable = true)
    private void neroships$keepAfloatHelm(BlockPos pos, ServerboundPlayerActionPacket.Action action,
            Direction direction, int maxY, int sequence, CallbackInfo ci) {
        if (action != ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK
                && action != ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK) {
            return;
        }
        boolean helm = ShipUse.isAfloatHelm(player.level(), pos);
        String refused = helm ? null : ShipUse.refusesBreak(player, player.level(), pos);
        if (!helm && refused == null) {
            return;
        }
        player.connection.send(new ClientboundBlockUpdatePacket(pos, player.level().getBlockState(pos)));
        if (action == ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK) {
            if (helm) {
                player.sendOverlayMessage(Component.translatable("neroships.use.helm_afloat"));
            } else {
                ShipUse.tellRefused(player, refused);
            }
        }
        ci.cancel();
    }

    @Inject(method = "useItemOn(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/level/Level;"
            + "Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/InteractionHand;"
            + "Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;",
            at = @At("HEAD"), cancellable = true)
    private void neroships$crewUse(ServerPlayer user, Level level, ItemStack stack, InteractionHand hand,
            BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        String refused = ShipUse.refusesUse(user, level, hit.getBlockPos());
        if (refused != null) {
            ShipUse.tellRefused(user, refused);
            cir.setReturnValue(InteractionResult.FAIL);
            return;
        }
        // A Tar Bucket or a Field Repair Kit on a damaged hull mends it, whatever block it is used on.
        if (user.isSpectator()) {
            return;
        }
        if (ShipCombat.mend(user, level, hit.getBlockPos(), stack)) {
            cir.setReturnValue(InteractionResult.SUCCESS);
            return;
        }
        // While a launch preview is open, sneaking with an empty hand cuts a block out of the hull (or puts it back).
        if (user.isSecondaryUseActive() && user.getMainHandItem().isEmpty() && LaunchPreviews.toggleCut(user, level,
                hit.getBlockPos(), hand == InteractionHand.MAIN_HAND)) {
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }

    //? if <1.20.5 {
    /*// Before 1.20.5 breaking measures from the eyes to the block's centre with a fixed limit; a ship block passes when
    // the 1.20.5 rule passes from the eyes carried into plot space (buffer 1 like 1.20.5's handler).
    @org.spongepowered.asm.mixin.injection.Redirect(method = "handleBlockBreakAction", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/phys/Vec3;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"), require = 0)
    private double neroships$eyesToShipBlock(net.minecraft.world.phys.Vec3 eyes, net.minecraft.world.phys.Vec3 centre) {
        if (ShipUse.reaches(player, BlockPos.containing(centre), 1.0)) {
            return 0.0;
        }
        return eyes.distanceToSqr(centre);
    }

    // The loaders' reach test: a ship block in reach gets a padding no distance exceeds.
    @org.spongepowered.asm.mixin.injection.ModifyArg(method = "handleBlockBreakAction", index = 1, require = 0,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lnet/minecraft/server/level/ServerPlayer;canReach(Lnet/minecraft/core/BlockPos;D)Z"))
    private double neroships$shipBlockPadding(BlockPos pos, double padding) {
        return ShipUse.reaches(player, pos, 1.0) ? 1.0E9 : padding;
    }

    @org.spongepowered.asm.mixin.injection.ModifyArg(method = "handleBlockBreakAction", index = 1, require = 0,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lnet/minecraft/server/level/ServerPlayer;canReachRaw(Lnet/minecraft/core/BlockPos;D)Z"))
    private double neroships$shipBlockPadding2(BlockPos pos, double padding) {
        return ShipUse.reaches(player, pos, 1.0) ? 1.0E9 : padding;
    }

    @org.spongepowered.asm.mixin.injection.ModifyArg(method = "testPlayerCanReach", index = 1, require = 0, remap = false,
            at = @At(value = "INVOKE", remap = false,
                    target = "Lnet/minecraft/server/level/ServerPlayer;canReach(Lnet/minecraft/core/BlockPos;D)Z"))
    private double neroships$shipBlockPadding3(BlockPos pos, double padding) {
        return ShipUse.reaches(player, pos, 1.0) ? 1.0E9 : padding;
    }
    *///?}
}
