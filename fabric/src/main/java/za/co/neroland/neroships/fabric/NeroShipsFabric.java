package za.co.neroland.neroships.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import za.co.neroland.nerolandcore.platform.FabricEnergyLookup;
import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.registry.ModBlockEntities;

/** Fabric entry point for NeroShips: common init, payloads, commands and the server hooks. */
public final class NeroShipsFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        NeroShipsCommon.LOGGER.info("[NeroShips] Fabric bootstrap");
        NeroShipsCommon.init();
        FabricShipNetwork.registerCommon();
        FabricEnergyLookup.ENERGY.registerForBlockEntity((drive, side) -> drive.getEnergy(), ModBlockEntities.LIFT.get());
        FabricEnergyLookup.ENERGY.registerForBlockEntity((drive, side) -> drive.getEnergy(), ModBlockEntities.STAR.get());
        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> NeroShipsCommon.registerCommands(dispatcher));
        ServerLifecycleEvents.SERVER_STARTED.register(NeroShipsCommon::onServerStarted);
        ServerTickEvents.END_SERVER_TICK.register(NeroShipsCommon::onServerTick);
        ServerLifecycleEvents.SERVER_STOPPING.register(NeroShipsCommon::onServerStopping);
    }
}
