package za.co.neroland.neroships.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import za.co.neroland.neroships.client.GalleryCaptureHarness;
import za.co.neroland.neroships.client.ShipClient;

/** Fabric client entry point for NeroShips: the clientbound receivers, the client sink, the client tick and the gallery capture command. */
public final class NeroShipsFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        FabricShipNetwork.registerClient();
        ShipClient.init();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ShipClient.tick();
            GalleryCaptureHarness.tick();
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                GalleryCaptureHarness.registerClientCommands(dispatcher));
    }
}
