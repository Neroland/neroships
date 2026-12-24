package za.co.neroland.neroships.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.player.LocalPlayer;

import za.co.neroland.neroships.deck.SleepAboard;

/**
 * A player asleep aboard a ship afloat moves with it on both sides by the same rule, so this client reports no movement
 * for them: the server refuses movement from a sleeper and would put them back every tick.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerSleepMixin {

    @Inject(method = "sendPosition()V", at = @At("HEAD"), cancellable = true)
    private void neroships$sleepAboard(CallbackInfo ci) {
        if (SleepAboard.shipOf((LocalPlayer) (Object) this) != null) {
            ci.cancel();
        }
    }
}
