package za.co.neroland.neroships.compat.nerospace;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.platform.Services;
import za.co.neroland.neroships.ship.star.StarWorld;

/**
 * Nerospace, when it is installed: the worlds and stations a Star Drive reaches. Every call is guarded, so a missing
 * or changed Nerospace only leaves the Stars page without them.
 */
public final class NerospaceCompat {

    private static final String MOD_ID = "nerospace";

    /** The dimension stations float in, or null without Nerospace. */
    private static String stationVoid;

    private NerospaceCompat() {
    }

    /** Common init step 5. */
    public static void init() {
        if (!Services.PLATFORM.isModLoaded(MOD_ID)) {
            return;
        }
        try {
            stationVoid = NerospaceBridge.probe();
        } catch (RuntimeException | LinkageError failure) {
            failed(failure);
        }
    }

    public static boolean active() {
        return stationVoid != null;
    }

    /** Whether {@code dimension} is the void the stations float in, which has no sky to climb. */
    public static boolean isVoid(String dimension) {
        return dimension.equals(stationVoid);
    }

    /**
     * The worlds {@code pilot} may set a course for (with {@code visitedOnly}, those they have been to) and the
     * stations they own.
     */
    public static List<StarWorld> destinations(ServerPlayer pilot, boolean visitedOnly) {
        if (!active()) {
            return List.of();
        }
        try {
            List<StarWorld> out = new ArrayList<>(NerospaceBridge.worlds(pilot, visitedOnly));
            out.addAll(NerospaceBridge.stations(pilot));
            return out;
        } catch (RuntimeException | LinkageError failure) {
            failed(failure);
            return List.of();
        }
    }

    private static void failed(Throwable failure) {
        stationVoid = null;
        NeroShipsCommon.LOGGER.warn("Nerospace support is off: its API could not be used ({})",
                failure.getClass().getSimpleName());
    }
}
