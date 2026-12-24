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
//? if <26.3 {
/*import java.util.Map;
import java.util.function.Consumer;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.levelgen.Heightmap;
*///?}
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

    // Before 26.3 the chunk data arrives as a buffer, its heightmaps and a block-entity consumer instead of the packet
    // data record.
    /** A new copy of a chunk replaces any side-map copy (and an in-view copy takes over from it). */
    //? if >=26.3 {
    @Inject(method = "replaceWithPacketData(IILnet/minecraft/network/protocol/game/ClientboundLevelChunkPacketData;)"
            + "Lnet/minecraft/world/level/chunk/LevelChunk;", at = @At("HEAD"))
    private void neroships$replacePlotChunk(int x, int z, ClientboundLevelChunkPacketData data,
            CallbackInfoReturnable<LevelChunk> cir) {
    //?} else if >=1.21.5 {
    /*@Inject(method = "replaceWithPacketData(IILnet/minecraft/network/FriendlyByteBuf;Ljava/util/Map;"
            + "Ljava/util/function/Consumer;)Lnet/minecraft/world/level/chunk/LevelChunk;", at = @At("HEAD"))
    private void neroships$replacePlotChunk(int x, int z, FriendlyByteBuf buffer, Map<Heightmap.Types, long[]> heightmaps,
            Consumer<ClientboundLevelChunkPacketData.BlockEntityTagOutput> blockEntities,
            CallbackInfoReturnable<LevelChunk> cir) {
    *///?} else {
    /*// Before 1.21.5 the heightmaps arrive as a tag.
    @Inject(method = "replaceWithPacketData(IILnet/minecraft/network/FriendlyByteBuf;Lnet/minecraft/nbt/CompoundTag;"
            + "Ljava/util/function/Consumer;)Lnet/minecraft/world/level/chunk/LevelChunk;", at = @At("HEAD"))
    private void neroships$replacePlotChunk(int x, int z, FriendlyByteBuf buffer,
            net.minecraft.nbt.CompoundTag heightmaps,
            Consumer<ClientboundLevelChunkPacketData.BlockEntityTagOutput> blockEntities,
            CallbackInfoReturnable<LevelChunk> cir) {
    *///?}
        if (!neroships$plotChunks.isEmpty()) {
            LevelChunk old = neroships$plotChunks.remove(ChunkPos.pack(x, z));
            if (old != null) {
                level.unload(old);
            }
        }
    }

    /** Only reached for a chunk outside the view (the "not in the view range" warning): keep a ship's plot chunk. */
    //? if >=26.3 {
    @Inject(method = "replaceWithPacketData(IILnet/minecraft/network/protocol/game/ClientboundLevelChunkPacketData;)"
            + "Lnet/minecraft/world/level/chunk/LevelChunk;",
            at = @At(value = "INVOKE",
                    target = "Lorg/slf4j/Logger;warn(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V"),
            cancellable = true)
    private void neroships$keepPlotChunk(int x, int z, ClientboundLevelChunkPacketData data,
            CallbackInfoReturnable<LevelChunk> cir) {
    //?} else if >=1.21.5 {
    /*@Inject(method = "replaceWithPacketData(IILnet/minecraft/network/FriendlyByteBuf;Ljava/util/Map;"
            + "Ljava/util/function/Consumer;)Lnet/minecraft/world/level/chunk/LevelChunk;",
            at = @At(value = "INVOKE",
                    target = "Lorg/slf4j/Logger;warn(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V"),
            cancellable = true)
    private void neroships$keepPlotChunk(int x, int z, FriendlyByteBuf buffer, Map<Heightmap.Types, long[]> heightmaps,
            Consumer<ClientboundLevelChunkPacketData.BlockEntityTagOutput> blockEntities,
            CallbackInfoReturnable<LevelChunk> cir) {
    *///?} else {
    /*@Inject(method = "replaceWithPacketData(IILnet/minecraft/network/FriendlyByteBuf;Lnet/minecraft/nbt/CompoundTag;"
            + "Ljava/util/function/Consumer;)Lnet/minecraft/world/level/chunk/LevelChunk;",
            at = @At(value = "INVOKE",
                    target = "Lorg/slf4j/Logger;warn(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V"),
            cancellable = true)
    private void neroships$keepPlotChunk(int x, int z, FriendlyByteBuf buffer, net.minecraft.nbt.CompoundTag heightmaps,
            Consumer<ClientboundLevelChunkPacketData.BlockEntityTagOutput> blockEntities,
            CallbackInfoReturnable<LevelChunk> cir) {
    *///?}
        if (!ClientShips.expectsChunk(x, z)) {
            return;
        }
        ChunkPos pos = new ChunkPos(x, z);
        LevelChunk chunk = new LevelChunk(level, pos);
        //? if >=26.3 {
        chunk.replaceWithPacketData(x, z, data);
        //?} else {
        /*chunk.replaceWithPacketData(buffer, heightmaps, blockEntities);
        *///?}
        neroships$plotChunks.put(ChunkPos.pack(x, z), chunk);
        neroships$lightAround(x, z);
        level.onChunkLoaded(pos);
        cir.setReturnValue(chunk);
    }

    /**
     * The chunks beside a plot are never sent, and the light engine takes such a neighbour for a dark one, which draws
     * the sides of a hull that stand on the plot's edge black. They are open sky, so they are lit as that.
     */
    @Unique
    private void neroships$lightAround(int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && !ClientShips.expectsChunk(x + dx, z + dz)) {
                    level.getLightEngine().setLightEnabled(new ChunkPos(x + dx, z + dz), true);
                }
            }
        }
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
    //? if >=1.20.2 {
    @Inject(method = "drop(Lnet/minecraft/world/level/ChunkPos;)V", at = @At("HEAD"))
    private void neroships$dropPlotChunk(ChunkPos pos, CallbackInfo ci) {
    //?} else {
    /*@Inject(method = "drop(II)V", at = @At("HEAD"))
    private void neroships$dropPlotChunk(int chunkX, int chunkZ, CallbackInfo ci) {
        ChunkPos pos = new ChunkPos(chunkX, chunkZ);
    *///?}
        if (neroships$plotChunks.isEmpty()) {
            return;
        }
        //? if >=26.1 {
        LevelChunk old = neroships$plotChunks.remove(pos.pack());
        //?} else {
        /*LevelChunk old = neroships$plotChunks.remove(pos.toLong());
        *///?}
        if (old != null) {
            level.unload(old);
        }
    }
}
