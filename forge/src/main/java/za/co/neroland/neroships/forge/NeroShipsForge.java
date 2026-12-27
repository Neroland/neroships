package za.co.neroland.neroships.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

import za.co.neroland.nerolandcore.entity.EntityRegistrationSupport;
import za.co.neroland.nerolandcore.registry.RegistrationProvider;

import za.co.neroland.neroships.NeroShipsCommon;

/** MinecraftForge entry point for NeroShips. */
@Mod(NeroShipsCommon.MOD_ID)
public final class NeroShipsForge {

    public NeroShipsForge(FMLJavaModLoadingContext context) {
        NeroShipsCommon.LOGGER.info("[NeroShips] Forge bootstrap");
        NeroShipsCommon.init();
        // Common init created NeroShips' deferred registers through Core's registration seam; this attaches them
        // to our mod bus group.
        //? if >=1.21.6 {
        RegistrationProvider.attach(context.getModBusGroup());
        EntityRegistrationSupport.attach(context.getModBusGroup());
        //?} else {
        /*RegistrationProvider.attach(context.getModEventBus());
        EntityRegistrationSupport.attach(context.getModEventBus());
        *///?}
        ForgeShipNetwork.register();
        ForgeShipCapabilities.register();
        //? if >=1.21.6 {
        // Forge 26.x has no single global bus: each event class owns its BUS.
        RegisterCommandsEvent.BUS.addListener(event -> NeroShipsCommon.registerCommands(event.getDispatcher()));
        ServerStartedEvent.BUS.addListener(event -> NeroShipsCommon.onServerStarted(event.getServer()));
        //? if >=1.21.9 {
        TickEvent.ServerTickEvent.Post.BUS.addListener(event -> NeroShipsCommon.onServerTick(event.server()));
        //?} else {
        /*TickEvent.ServerTickEvent.Post.BUS.addListener(event -> NeroShipsCommon.onServerTick(event.getServer()));
        *///?}
        ServerStoppingEvent.BUS.addListener(event -> NeroShipsCommon.onServerStopping(event.getServer()));
        //?} else {
        /*// Before 1.21.6 Forge has one global event bus.
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                NeroShipsCommon.registerCommands(event.getDispatcher()));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent event) ->
                NeroShipsCommon.onServerStarted(event.getServer()));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((ServerStoppingEvent event) ->
                NeroShipsCommon.onServerStopping(event.getServer()));
        *///?}
        // Separate blocks rather than nested ones: Stonecutter does not open a branch that holds a nested condition.
        //? if >=1.20.4 <1.21.6 {
        /*net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent.Post event) ->
                NeroShipsCommon.onServerTick(event.getServer()));
        *///?} else if <1.20.4 {
        /*// Before 1.20.4 (Forge 49.0) the server tick is one event with a phase.
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                NeroShipsCommon.onServerTick(event.getServer());
            }
        });
        *///?}
        // Client-only wiring; never loaded on a dedicated server.
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClientSetup.init(context);
        }
    }
}
