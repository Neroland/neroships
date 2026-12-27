package za.co.neroland.neroships.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
//? if >=1.20.5 {
import net.neoforged.neoforge.event.tick.ServerTickEvent;
//?}
import za.co.neroland.nerolandcore.entity.EntityRegistrationSupport;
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
        EntityRegistrationSupport.attach(modEventBus);
        NeoForgeShipNetwork.register(modEventBus);
        NeoForgeShipCapabilities.register(modEventBus);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                NeroShipsCommon.registerCommands(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) ->
                NeroShipsCommon.onServerStarted(event.getServer()));
        //? if >=1.20.5 {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) ->
                NeroShipsCommon.onServerTick(event.getServer()));
        //?} else {
        /*// Before 1.20.5 the server tick is one event with a phase.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.TickEvent.ServerTickEvent event) -> {
            if (event.phase == net.neoforged.neoforge.event.TickEvent.Phase.END) {
                NeroShipsCommon.onServerTick(event.getServer());
            }
        });
        *///?}
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) ->
                NeroShipsCommon.onServerStopping(event.getServer()));
        // Client-only wiring; never loaded on a dedicated server.
        //? if >=1.21.9 {
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
        //?} else {
        /*if (FMLEnvironment.dist == Dist.CLIENT) {
        *///?}
            NeoForgeClientSetup.init(modEventBus);
        }
    }
}
