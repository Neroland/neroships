package za.co.neroland.neroships.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;

import za.co.neroland.neroships.NeroShipsCommon;

/** NeoForge entry point for NeroShips. */
@Mod(NeroShipsCommon.MOD_ID)
public final class NeroShipsNeoForge {

    public NeroShipsNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        NeroShipsCommon.LOGGER.info("[NeroShips] NeoForge bootstrap");
        NeroShipsCommon.init();
        // Common init created NeroShips' deferred registers through Core's registration seam; this attaches them
        // to our mod event bus.
        RegistrationProvider.attach(modEventBus);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                NeroShipsCommon.registerCommands(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) ->
                NeroShipsCommon.onServerStarted(event.getServer()));
    }
}
