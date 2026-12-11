package za.co.neroland.neroships.fleet;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

import za.co.neroland.nerolandcore.data.PlayerDataEraser;
import za.co.neroland.nerolandcore.data.PlayerDataErasure;
import za.co.neroland.nerolandcore.event.ThresholdEvents;
import za.co.neroland.nerolandcore.link.LinkAlert;
import za.co.neroland.nerolandcore.map.MapAlert;
import za.co.neroland.nerolandcore.map.MapAlerts;
import za.co.neroland.nerolandcore.map.MapLabel;
import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.link.ShipLinkEvents;
import za.co.neroland.neroships.link.ShipLinkModule;
import za.co.neroland.neroships.map.NeroShipsMapLayers;
import za.co.neroland.neroships.progression.QuestHooks;
import za.co.neroland.neroships.progression.ShipMilestones;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.telemetry.NeroShipsTelemetry;

/**
 * The Neroland family integrations' server side, in one place: the map layers, the quest hook, the milestones, the
 * launch threshold channel, the link events and the anchor alert. Common init calls {@link #init()}; the lifecycle
 * hooks in {@code NeroShipsCommon} call {@link #started}, {@link #tick} and {@link #stopping}. Every call swallows
 * its own failures: an integration never takes ships down.
 *
 * <p>Nothing here is saved. The session memory ({@link FleetWatch}, the quest hook's online set, the link module's
 * rate windows) is dropped when the server stops and, for one player, by the eraser registered with Core's
 * {@code PlayerDataErasure}.
 */
public final class FleetIntegrations {

    /** The threshold channel: the world's total of ships ever launched. Scope: the newest ship's dimension id. */
    public static final Identifier SHIPS_LAUNCHED =
            Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, "ships_launched");

    /** How often the fleet is watched, in ticks. */
    public static final int WATCH_INTERVAL = 5;
    /** How long the anchor alert may be shown, in seconds. */
    public static final int ALERT_TTL = 300;

    private static final AtomicBoolean REGISTERED = new AtomicBoolean();
    private static final FleetWatch WATCH = new FleetWatch();
    private static final PlayerDataEraser ERASER = FleetIntegrations::erase;

    private FleetIntegrations() {
    }

    /** Common init: the map provider, the quest hook listener and the session-memory eraser. */
    public static void init() {
        if (!REGISTERED.compareAndSet(false, true)) {
            return;
        }
        NeroShipsMapLayers.register();
        try {
            QuestHooks.init();
            PlayerDataErasure.register(ERASER);
        } catch (RuntimeException | LinkageError e) {
            NeroShipsCommon.LOGGER.warn("[NeroShips] integrations not fully registered: {}",
                    e.getClass().getSimpleName());
            NeroShipsTelemetry.captureHandledException(e, "integrations", "init");
        }
    }

    /** A server started. */
    public static void started(MinecraftServer server) {
        ServerFleet.started(server);
        synchronized (WATCH) {
            WATCH.reset();
        }
    }

    /** Each server tick. */
    public static void tick(MinecraftServer server) {
        try {
            QuestHooks.tick(server);
            if (server.getTickCount() % WATCH_INTERVAL != 0) {
                return;
            }
            ShipStore store = ShipStore.get(server);
            synchronized (WATCH) {
                WATCH.tick(ServerFleet.views(server), store.launches(), new Server(server));
            }
        } catch (RuntimeException e) {
            NeroShipsTelemetry.captureHandledException(e, "integrations", "tick");
        }
    }

    /** The server is stopping. */
    public static void stopping(MinecraftServer server) {
        synchronized (WATCH) {
            WATCH.reset();
        }
        QuestHooks.stopping();
        ShipLinkModule.clear();
        ServerFleet.stopping(server);
    }

    static void erase(MinecraftServer server, UUID player) {
        if (player == null) {
            return;
        }
        synchronized (WATCH) {
            WATCH.forget(player);
        }
        QuestHooks.forget(player);
        ShipLinkModule.forget(player);
    }

    /** The alert id for {@code ship}: its handle, never its id or a position. */
    static String alertId(FleetView ship) {
        return "ship/" + ShipHandles.of(ship.id()) + "/anchored";
    }

    /** The effects on a live server. */
    private record Server(MinecraftServer server) implements FleetWatch.Effects {

        @Override
        public void milestone(UUID player, Identifier gate) {
            ShipMilestones.record(server, player, gate);
        }

        @Override
        public void event(UUID owner, String topic, FleetView ship) {
            ShipLinkEvents.publish(owner, topic, ship);
        }

        @Override
        public void alertAnchored(UUID owner, FleetView ship) {
            ResourceKey<Level> dim = dimension(ship.dimension());
            if (dim == null) {
                return;
            }
            try {
                MapAlerts.raise(owner, MapAlert.of(alertId(ship), NeroShipsCommon.MOD_ID, LinkAlert.Severity.INFO, dim,
                        new BlockPos(ship.x(), ship.y(), ship.z()), ALERT_TTL)
                        .withLabel(MapLabel.translatable("map.neroships.alert.anchored")));
            } catch (RuntimeException | LinkageError e) {
                NeroShipsTelemetry.captureHandledException(e, "integrations", "alert");
            }
        }

        @Override
        public void clearAlert(UUID owner, FleetView ship) {
            try {
                MapAlerts.clear(owner, NeroShipsCommon.MOD_ID, alertId(ship));
            } catch (RuntimeException | LinkageError e) {
                NeroShipsTelemetry.captureHandledException(e, "integrations", "alert");
            }
        }

        @Override
        public void launches(String dimension, long value, long threshold) {
            try {
                ThresholdEvents.fire(NeroShipsCommon.MOD_ID, new ThresholdEvents.ThresholdCrossing(SHIPS_LAUNCHED,
                        dimension, value, threshold, true));
            } catch (RuntimeException | LinkageError e) {
                NeroShipsTelemetry.captureHandledException(e, "integrations", "threshold");
            }
        }
    }

    private static @Nullable ResourceKey<Level> dimension(String id) {
        Identifier parsed = Identifier.tryParse(id);
        return parsed == null ? null : ResourceKey.create(Registries.DIMENSION, parsed);
    }
}
