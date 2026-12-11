package za.co.neroland.neroships.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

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
        RegistrationProvider.attach(context.getModBusGroup());
        ForgeShipNetwork.register();
        // Forge 26.x has no single global bus: each event class owns its BUS.
        RegisterCommandsEvent.BUS.addListener(event -> NeroShipsCommon.registerCommands(event.getDispatcher()));
        ServerStartedEvent.BUS.addListener(event -> NeroShipsCommon.onServerStarted(event.getServer()));
        TickEvent.ServerTickEvent.Post.BUS.addListener(event -> NeroShipsCommon.onServerTick(event.server()));
        ServerStoppingEvent.BUS.addListener(event -> NeroShipsCommon.onServerStopping(event.getServer()));
        // Client-only wiring; never loaded on a dedicated server.
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClientSetup.init(context.getModBusGroup());
        }
    }
}
