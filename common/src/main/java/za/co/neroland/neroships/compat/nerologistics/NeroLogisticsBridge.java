package za.co.neroland.neroships.compat.nerologistics;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerologistics.api.NeroLogisticsStorage;

/**
 * The only class that names a NeroLogistics type. Loaded only from {@link NeroLogisticsCompat} once NeroLogistics is
 * known to be there; compiled against its stable public API alone.
 */
final class NeroLogisticsBridge {

    private NeroLogisticsBridge() {
    }

    /** Resolves the API now, so a missing or too old NeroLogistics fails at init and not in the middle of a handoff. */
    static boolean probe() {
        return NeroLogisticsStorage.API_VERSION >= 1 && NeroLogisticsStorage.class.getName() != null;
    }

    static boolean hasNetwork(ServerLevel level, BlockPos pos) {
        return NeroLogisticsStorage.hasNetworkAt(level, pos);
    }

    static long insert(ServerLevel level, BlockPos pos, ItemStack stack) {
        return NeroLogisticsStorage.insertIntoNetwork(level, pos, stack, false);
    }
}
