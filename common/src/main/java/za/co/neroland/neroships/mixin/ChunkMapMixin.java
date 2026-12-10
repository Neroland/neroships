package za.co.neroland.neroships.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.neroships.server.ShipTracking;

/**
 * Lets vanilla keep a delivered ship-plot chunk current for the players who track that ship. {@code isChunkTracked}
 * decides who receives a chunk's block, block-entity and light updates ({@code getPlayers}); answering true for exactly
 * the plot chunks {@link ShipTracking} delivered to that player means a ship's blocks stay live on the client without
 * a second sync path. Every other chunk and player falls through to vanilla.
 */
@Mixin(ChunkMap.class)
public abstract class ChunkMapMixin {

    @Inject(method = "isChunkTracked(Lnet/minecraft/server/level/ServerPlayer;II)Z", at = @At("HEAD"),
            cancellable = true)
    private void neroships$trackShipPlots(ServerPlayer player, int chunkX, int chunkZ,
            CallbackInfoReturnable<Boolean> cir) {
        if (ShipTracking.receives(player, chunkX, chunkZ)) {
            cir.setReturnValue(true);
        }
    }
}
