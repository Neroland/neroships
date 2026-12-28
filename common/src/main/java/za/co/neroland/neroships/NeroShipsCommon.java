package za.co.neroland.neroships;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;

import za.co.neroland.neroships.command.ShipCommands;
import za.co.neroland.neroships.compat.nerologistics.NeroLogisticsCompat;
import za.co.neroland.neroships.compat.nerospace.NerospaceCompat;
import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.data.ShipData;
import za.co.neroland.neroships.fleet.FleetIntegrations;
import za.co.neroland.neroships.link.ShipLinkModule;
import za.co.neroland.neroships.menu.ModMenus;
import za.co.neroland.neroships.network.ShipNetwork;
import za.co.neroland.neroships.platform.Services;
import za.co.neroland.neroships.registry.ModBlockEntities;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.registry.ModCreativeTab;
import za.co.neroland.neroships.registry.ModEntities;
import za.co.neroland.neroships.registry.ModItems;
import za.co.neroland.neroships.server.ShipFreight;
import za.co.neroland.neroships.server.ShipServer;
import za.co.neroland.neroships.telemetry.NeroShipsTelemetry;

/**
 * Loader-agnostic entry point for NeroShips. Each loader entry point (Fabric / Forge / NeoForge) calls
 * {@link #init()} once during mod construction, then wires its own event hooks.
 *
 * <p>The ordering below is not cosmetic. Fabric registers <em>eagerly</em> (the moment a registry class is
 * touched), so anything that must exist before something else has to be listed before it, on every loader.
 * The numbered steps are the Neroland convention; later work fills the reserved slots rather than inserting
 * itself wherever is convenient.
 */
public final class NeroShipsCommon {

    public static final String MOD_ID = "neroships";
    public static final Logger LOGGER = LoggerFactory.getLogger("NeroShips");

    private NeroShipsCommon() {
    }

    /** Called once per loader during mod construction. */
    public static void init() {
        LOGGER.info("[NeroShips] common init");

        // 0. Platform seam (PlatformInfo), resolved here during construction and never lazily on a tick
        //    path: a late ServiceLoader read can throw ServiceConfigurationError out of gameplay code.
        Services.init();

        // 1. Config first: everything below reads it, including telemetry's opt-out flag.
        NeroShipsConfig.init();

        // 2. Anonymous, NeroShips-only crash reporting. Follows the config registration and precedes the rest
        //    of init so early failures are still reported. On by default (opt-out via telemetryEnabled=false);
        //    a fork whose DSN is the placeholder stays inert (see NeroShipsTelemetry's PLACEHOLDER_DSN guard).
        NeroShipsTelemetry.init();

        // 3. Content registries: blocks (one per ContentTable row), their block entity type, then the items, the seat
        //    entity, the menus, then NeroShips' own creative tab, after every contributor has queued its items.
        ModBlocks.init();
        ModBlockEntities.init();
        ModItems.init();
        ModEntities.init();
        ModEntities.registerAttributes();
        ModMenus.init();
        ModCreativeTab.init();

        // 4. Player-data erasure and export: the ship store (ship/storage/ShipStore) keeps each afloat ship's crew,
        //    so its eraser and exporter register with Core here, before any store can exist.
        ShipData.init();

        // 5. Compat detection: NeroLogistics item networks, for the Cargo Hoist.
        NeroLogisticsCompat.init();
        NerospaceCompat.init();
        // 5b. Ships as a carrier in Core's freight contract, for colony trade lanes.
        ShipFreight.init();

        // 6. Network payloads on NeroShips' own channel, neroships:main, declared once before any loader builds
        //    its channel (each loader registers them right after this init returns).
        ShipNetwork.init();

        // 7. Server hooks: each loader calls registerCommands, onServerStarted, onServerTick and onServerStopping
        //    from its own events.
        // 7b. Family integrations: Core map layers, the quest hook, record gates and the launch threshold channel.
        FleetIntegrations.init();
        // 7c. The exhibit in Core's Nero Mods Demo world (26.3 and newer); built only when a player creates that world.
        //? if >=26.3
        za.co.neroland.neroships.demo.NeroShipsDemoModule.register();
        // 8. The NeroLink module goes last and swallows its own failures.
        ShipLinkModule.init();
    }

    /** Registers {@code /neroships}. Each loader calls this from its command-registration event. */
    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        ShipCommands.register(dispatcher);
    }

    /** Each loader calls this once the server has started (journal recovery, plot tickets). */
    public static void onServerStarted(MinecraftServer server) {
        ShipServer.onServerStarted(server);
        FleetIntegrations.started(server);
    }

    /** Each loader calls this at the end of every server tick (pilots, ship motion, ship tracking). */
    public static void onServerTick(MinecraftServer server) {
        ShipServer.onServerTick(server);
        FleetIntegrations.tick(server);
    }

    /** Each loader calls this when the server is stopping (moving ships' poses are written). */
    public static void onServerStopping(MinecraftServer server) {
        FleetIntegrations.stopping(server);
        ShipServer.onServerStopping(server);
    }
}
