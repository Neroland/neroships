package za.co.neroland.neroships.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;

import za.co.neroland.neroships.use.ShipUse;

/**
 * Keeps an afloat ship's Ship Helm in place. A player may break any other block aboard, as on land; breaking the helm
 * would leave the ship without its pivot while it sails, so starting or finishing to break it is refused while the ship
 * is afloat: the player is told why and the block is sent again (undoing the client's own prediction). Aborting is left
 * to vanilla. Server only; the server's own afloat ships decide.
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
        if (!ShipUse.isAfloatHelm(player.level(), pos)) {
            return;
        }
        player.connection.send(new ClientboundBlockUpdatePacket(pos, player.level().getBlockState(pos)));
        if (action == ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK) {
            player.sendOverlayMessage(Component.translatable("neroships.use.helm_afloat"));
        }
        ci.cancel();
    }
}
