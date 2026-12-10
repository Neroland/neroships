package za.co.neroland.neroships.mixin.client;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import za.co.neroland.neroships.client.ClientShips;

/**
 * Keeps the plot chunk of each tracked ship as an ordinary client chunk, although it lies far outside the player's
 * view. Vanilla's chunk cache is a fixed square around the player and ignores ("not in the view range") any chunk
 * outside it; for a chunk a tracked ship expects (see {@link ClientShips#expectsChunk}) that case keeps the chunk in a
 * small side map instead. Lookups fall back to the side map only where vanilla has no chunk, and a forget drops it. So
 * block updates, block entities and light reach a ship's blocks through vanilla's own packets.
 */
@Mixin(ClientChunkCache.class)
public abstract class ClientChunkCacheMixin {

    @Shadow
    @Final
    private ClientLevel level;

    @Unique
    private final Long2ObjectOpenHashMap<LevelChunk> neroships$plotChunks = new Long2ObjectOpenHashMap<>();

    /** A new copy of a chunk replaces any side-map copy (and an in-view copy takes over from it). */
    @Inject(method = "replaceWithPacketData(IILnet/minecraft/network/protocol/game/ClientboundLevelChunkPacketData;)"
            + "Lnet/minecraft/world/level/chunk/LevelChunk;", at = @At("HEAD"))
    private void neroships$replacePlotChunk(int x, int z, ClientboundLevelChunkPacketData data,
            CallbackInfoReturnable<LevelChunk> cir) {
        if (!neroships$plotChunks.isEmpty()) {
            LevelChunk old = neroships$plotChunks.remove(ChunkPos.pack(x, z));
            if (old != null) {
                level.unload(old);
            }
        }
    }

    /** Only reached for a chunk outside the view (the "not in the view range" warning): keep a ship's plot chunk. */
    @Inject(method = "replaceWithPacketData(IILnet/minecraft/network/protocol/game/ClientboundLevelChunkPacketData;)"
            + "Lnet/minecraft/world/level/chunk/LevelChunk;",
            at = @At(value = "INVOKE",
                    target = "Lorg/slf4j/Logger;warn(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V"),
            cancellable = true)
    private void neroships$keepPlotChunk(int x, int z, ClientboundLevelChunkPacketData data,
            CallbackInfoReturnable<LevelChunk> cir) {
        if (!ClientShips.expectsChunk(x, z)) {
            return;
        }
        ChunkPos pos = new ChunkPos(x, z);
        LevelChunk chunk = new LevelChunk(level, pos);
        chunk.replaceWithPacketData(x, z, data);
        neroships$plotChunks.put(ChunkPos.pack(x, z), chunk);
        level.onChunkLoaded(pos);
        cir.setReturnValue(chunk);
    }

    /** Where vanilla has no chunk, a ship's plot chunk answers. */
    @Inject(method = "getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)"
            + "Lnet/minecraft/world/level/chunk/LevelChunk;", at = @At("RETURN"), cancellable = true)
    private void neroships$findPlotChunk(int x, int z, ChunkStatus status, boolean loadOrGenerate,
            CallbackInfoReturnable<LevelChunk> cir) {
        if (neroships$plotChunks.isEmpty()) {
            return;
        }
        LevelChunk found = cir.getReturnValue();
        if (found == null || found instanceof EmptyLevelChunk) {
            LevelChunk plot = neroships$plotChunks.get(ChunkPos.pack(x, z));
            if (plot != null) {
                cir.setReturnValue(plot);
            }
        }
    }

    /** A forget (the server's chunk forget packet) drops a side-map chunk too. */
    @Inject(method = "drop(Lnet/minecraft/world/level/ChunkPos;)V", at = @At("HEAD"))
    private void neroships$dropPlotChunk(ChunkPos pos, CallbackInfo ci) {
        if (neroships$plotChunks.isEmpty()) {
            return;
        }
        LevelChunk old = neroships$plotChunks.remove(pos.pack());
        if (old != null) {
            level.unload(old);
        }
    }
}
