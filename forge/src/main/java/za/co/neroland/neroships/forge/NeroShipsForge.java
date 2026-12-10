package za.co.neroland.neroships.forge;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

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
    }
}
