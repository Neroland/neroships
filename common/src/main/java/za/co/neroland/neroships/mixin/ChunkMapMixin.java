package za.co.neroland.neroships.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//? if <1.20.2 {
/*import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
*///?}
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

    //? if >=1.20.2 {
    @Inject(method = "isChunkTracked(Lnet/minecraft/server/level/ServerPlayer;II)Z", at = @At("HEAD"),
            cancellable = true)
    private void neroships$trackShipPlots(ServerPlayer player, int chunkX, int chunkZ,
            CallbackInfoReturnable<Boolean> cir) {
        if (ShipTracking.receives(player, chunkX, chunkZ)) {
            cir.setReturnValue(true);
        }
    }
    //?} else {
    /*// Before 1.20.2 there is no isChunkTracked: vanilla asks getPlayers(ChunkPos, false) who receives a chunk's
    // updates, so the players a plot chunk was delivered to are added to its answer.
    @Shadow
    @Final
    ServerLevel level;

    @Inject(method = "getPlayers(Lnet/minecraft/world/level/ChunkPos;Z)Ljava/util/List;", at = @At("RETURN"),
            cancellable = true)
    private void neroships$trackShipPlots(ChunkPos chunk, boolean onlyOnBorder,
            CallbackInfoReturnable<List<ServerPlayer>> cir) {
        if (onlyOnBorder) {
            return;
        }
        List<ServerPlayer> players = cir.getReturnValue();
        List<ServerPlayer> added = null;
        for (ServerPlayer player : level.players()) {
            if (!players.contains(player) && ShipTracking.receives(player, chunk.x, chunk.z)) {
                if (added == null) {
                    added = new ArrayList<>(players);
                }
                added.add(player);
            }
        }
        if (added != null) {
            cir.setReturnValue(added);
        }
    }
    *///?}
}
