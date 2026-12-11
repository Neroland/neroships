package za.co.neroland.neroships.compat;

// Before 1.20.2 a player has no chunk tracking view; on those lines the build points its calls here (see the renames
// in stonecutter.gradle.kts). Same rule vanilla's ChunkMap.getPlayers uses there: the chunk lies within the view
// distance of the player's last section. Compiled only below 1.20.2.
//? if <1.20.2 {
/*import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

public final class LegacyChunkView {

    private LegacyChunkView() {
    }

    public static boolean tracks(ServerPlayer player, int chunkX, int chunkZ) {
        SectionPos section = player.getLastSectionPos();
        int viewDistance = player.server == null ? 2 : Mth.clamp(player.server.getPlayerList().getViewDistance(), 2, 32);
        return ChunkMap.isChunkInRange(chunkX, chunkZ, section.x(), section.z(), viewDistance);
    }
}
*///?}
