package za.co.neroland.neroships.link;

import java.util.List;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.link.LinkModuleInfo;
import za.co.neroland.nerolandcore.link.NeroLinkRegistry;
import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.fleet.FleetWatch;
import za.co.neroland.neroships.platform.Services;
import za.co.neroland.neroships.telemetry.NeroShipsTelemetry;

/**
 * NeroShips' plug into Neroland Core's link API (contract in {@code USING-NEROLINK.md}): the requester's own ships
 * for a companion client, one action ({@code anchor}) and three owner-only events. Plain server-side Java against
 * Core's link package; with no bridge mod installed it costs two registry entries.
 *
 * <p><b>Own ships only, no place.</b> Sections list only ships the requester owns, captains or crews, by an opaque
 * per-session handle; no coordinates, dimension, UUID or other person's name is sent. Nothing is stored: the rate
 * windows and request ids of {@link ShipLinkActions} are session memory, dropped on erasure.
 *
 * <p>Registered <b>last</b> in {@link NeroShipsCommon#init()}, wholly inside a try/catch. Bump {@link #SCHEMA_VERSION}
 * whenever a section's shape changes.
 */
public final class ShipLinkModule {

    public static final String MODULE_ID = NeroShipsCommon.MOD_ID;
    public static final int SCHEMA_VERSION = 1;

    public static final String SECTION_SHIPS = "ships";
    public static final String SECTION_SUMMARY = "fleet_summary";
    public static final List<String> SECTIONS = List.of(SECTION_SHIPS, SECTION_SUMMARY);

    public static final String ACTION_ANCHOR = "anchor";
    public static final List<String> ACTIONS = List.of(ACTION_ANCHOR);

    /** The one parameter: a ship handle (a section filter, and the action's target). */
    public static final String PARAM_SHIP = "ship";

    public static final List<String> TOPICS = List.of(FleetWatch.TOPIC_ANCHORED, FleetWatch.TOPIC_WEIGHED,
            FleetWatch.TOPIC_MOORED);

    private static volatile @Nullable ShipLinkActions actions;

    private ShipLinkModule() {
    }

    /** Registers the snapshot provider and the action handler. Never throws. */
    public static void init() {
        try {
            LinkModuleInfo info = new LinkModuleInfo(MODULE_ID, modVersion(), SCHEMA_VERSION, SECTIONS, ACTIONS);
            ShipLinkSource source = new ServerShipLinkSource();
            ShipLinkActions handler = new ShipLinkActions(source);
            NeroLinkRegistry.registerSnapshotProvider(new ShipLinkSnapshots(source), info);
            NeroLinkRegistry.registerActionHandler(handler, info);
            actions = handler;
        } catch (RuntimeException | LinkageError e) {
            NeroShipsCommon.LOGGER.warn("[NeroShips] Could not register the NeroLink module; companion clients will "
                    + "not see ships. Ships themselves are unaffected. ({})", e.getClass().getSimpleName());
            NeroShipsTelemetry.captureHandledException(e, "link-module", "register");
        }
    }

    /** Drops {@code player}'s rate window and request ids (erasure). */
    public static void forget(UUID player) {
        ShipLinkActions a = actions;
        if (a != null) {
            a.forget(player);
        }
    }

    /** Drops every rate window and request id (server stopping). */
    public static void clear() {
        ShipLinkActions a = actions;
        if (a != null) {
            a.clear();
        }
    }

    private static String modVersion() {
        try {
            String version = Services.PLATFORM.getModVersion();
            return version == null || version.isBlank() ? "unknown" : version;
        } catch (RuntimeException | LinkageError e) {
            return "unknown";
        }
    }
}
