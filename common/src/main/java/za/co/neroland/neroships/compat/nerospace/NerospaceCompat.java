package za.co.neroland.neroships.compat.nerospace;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import za.co.neroland.nerolandcore.map.MapBody;
import za.co.neroland.nerolandcore.map.MapLabel;
import za.co.neroland.nerolandcore.map.MapLayerRegistry;
import za.co.neroland.nerolandcore.map.MapViewer;
import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.platform.Services;
import za.co.neroland.neroships.ship.star.StarChart;
import za.co.neroland.neroships.ship.star.StarWorld;

/**
 * Nerospace, when it is installed: the worlds and stations a Star Drive reaches. Every call is guarded, so a missing
 * or changed Nerospace only leaves the Star Chart without them.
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

    /** The dimension the stations float in, empty without Nerospace. */
    public static String stationVoid() {
        return active() ? stationVoid : "";
    }

    /** What Nerospace calls the world {@code dimension}, a lang key; empty when it is none of its own. */
    public static String worldName(String dimension) {
        if (!active()) {
            return "";
        }
        try {
            return NerospaceBridge.nameOf(dimension);
        } catch (RuntimeException | LinkageError failure) {
            failed(failure);
            return "";
        }
    }

    /** Nerospace's own chart of the sky as {@code viewer} may see it, through Core's map contract; empty without it. */
    public static List<StarChart.Source> sky(ServerPlayer viewer) {
        List<StarChart.Source> out = new ArrayList<>();
        if (!active()) {
            return out;
        }
        for (MapBody body : MapLayerRegistry.system(MOD_ID, MapViewer.of(viewer)).bodies()) {
            MapLabel label = body.label();
            // A world goes by the name the route and the notices use for it.
            String world = body.dimension() == null || body.kind() == MapBody.Kind.STATION ? ""
                    : worldName(body.dimension().identifier().toString());
            out.add(new StarChart.Source(body.id().toString(),
                    body.dimension() == null ? "" : body.dimension().identifier().toString(),
                    body.parent() == null ? "" : body.parent().toString(), body.orbit(), body.size(),
                    switch (body.kind()) {
                        case STAR -> StarChart.Kind.STAR;
                        case PLANET -> StarChart.Kind.PLANET;
                        case MOON -> StarChart.Kind.MOON;
                        case STATION -> StarChart.Kind.STATION;
                        case OTHER -> StarChart.Kind.OTHER;
                    }, !world.isEmpty() ? world : label == null ? body.id().getPath() : label.text(),
                    world.isEmpty() && (label == null || label.literal())));
        }
        return out;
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
