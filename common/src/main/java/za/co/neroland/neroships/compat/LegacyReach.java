package za.co.neroland.neroships.compat;

// Before 1.20.5 a player has no block interaction range and no canInteractWithBlock(pos, buffer): vanilla measures
// each use, break and container check with its own fixed distance. On those lines the build points every
// canInteractWithBlock call at this class (see the renames in stonecutter.gradle.kts), and the reach mixins ask it in
// vanilla's place, so the 1.20.5 rule holds everywhere: survival reach 4.5 blocks (creative 5) plus a buffer, from
// the eyes to the nearest point of the block, or to a ship block through ShipUse.reaches. Compiled only below 1.20.5.
//? if <1.20.5 {
/*import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import za.co.neroland.neroships.use.ShipUse;

public final class LegacyReach {

    private LegacyReach() {
    }

    // The block reach of a player (the client's pick range).
    public static double blockRange(Player player) {
        return player.isCreative() ? 5.0 : 4.5;
    }

    // Whether the player reaches the block within its reach plus the buffer, measured like 1.20.5, or reaches it as
    // a ship block.
    public static boolean canInteractWithBlock(Player player, BlockPos pos, double buffer) {
        double range = blockRange(player) + buffer;
        return new AABB(pos).distanceToSqr(player.getEyePosition()) < Mth.square(range)
                || ShipUse.reaches(player, pos, buffer);
    }
}
*///?}
