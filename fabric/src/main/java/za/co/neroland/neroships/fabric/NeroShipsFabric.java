package za.co.neroland.neroships.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

import za.co.neroland.neroships.NeroShipsCommon;

/** Fabric entry point for NeroShips: common init, commands and the server-start hook. */
public final class NeroShipsFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        NeroShipsCommon.LOGGER.info("[NeroShips] Fabric bootstrap");
        NeroShipsCommon.init();
        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> NeroShipsCommon.registerCommands(dispatcher));
        ServerLifecycleEvents.SERVER_STARTED.register(NeroShipsCommon::onServerStarted);
    }
}
