package za.co.neroland.neroships.compat.nerologistics;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.platform.Services;

/**
 * NeroLogistics, when it is installed: a Cargo Hoist next to one of its item networks puts a ship's cargo into that
 * network. Without it, or after it fails, every call answers that there is no network. Nothing about a player crosses
 * this façade.
 */
public final class NeroLogisticsCompat {

    private static final String MOD_ID = "nerologistics";

    private static boolean active;

    private NeroLogisticsCompat() {
    }

    /** Common init step 5. */
    public static void init() {
        if (!Services.PLATFORM.isModLoaded(MOD_ID)) {
            return;
        }
        try {
            active = NeroLogisticsBridge.probe();
        } catch (RuntimeException | LinkageError failure) {
            failed(failure);
        }
    }

    /** Whether an item network is reached from {@code pos}. */
    public static boolean hasNetwork(ServerLevel level, BlockPos pos) {
        if (!active) {
            return false;
        }
        try {
            return NeroLogisticsBridge.hasNetwork(level, pos);
        } catch (RuntimeException | LinkageError failure) {
            failed(failure);
            return false;
        }
    }

    /** Puts {@code stack} into the item network reached from {@code pos}; how many of it went in. */
    public static int insert(ServerLevel level, BlockPos pos, ItemStack stack) {
        if (!active) {
            return 0;
        }
        try {
            return (int) Math.max(0, Math.min(stack.getCount(), NeroLogisticsBridge.insert(level, pos, stack)));
        } catch (RuntimeException | LinkageError failure) {
            failed(failure);
            return 0;
        }
    }

    private static void failed(Throwable failure) {
        active = false;
        NeroShipsCommon.LOGGER.warn("NeroLogistics support is off: its API could not be used ({})",
                failure.getClass().getSimpleName());
    }
}
