package za.co.neroland.neroships.fabric;

import net.fabricmc.api.ModInitializer;

import za.co.neroland.neroships.NeroShipsCommon;

/** Fabric entry point for NeroShips. */
public final class NeroShipsFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        NeroShipsCommon.LOGGER.info("[NeroShips] Fabric bootstrap");
        NeroShipsCommon.init();
    }
}
