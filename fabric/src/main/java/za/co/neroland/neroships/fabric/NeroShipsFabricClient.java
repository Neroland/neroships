package za.co.neroland.neroships.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import za.co.neroland.neroships.client.ShipClient;

/** Fabric client entry point for NeroShips: the clientbound receivers, the client sink and the client tick. */
public final class NeroShipsFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        FabricShipNetwork.registerClient();
        ShipClient.init();
        ClientTickEvents.END_CLIENT_TICK.register(client -> ShipClient.tick());
    }
}
