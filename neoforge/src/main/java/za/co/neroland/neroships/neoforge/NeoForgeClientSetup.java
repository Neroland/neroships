package za.co.neroland.neroships.neoforge;

import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

import za.co.neroland.neroships.client.GalleryCaptureHarness;
import za.co.neroland.neroships.client.ShipClient;

/** NeoForge client wiring: the client sink, the client tick and the gallery capture command. Only loaded on a physical client. */
final class NeoForgeClientSetup {

    private NeoForgeClientSetup() {
    }

    static void init() {
        ShipClient.init();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            ShipClient.tick();
            GalleryCaptureHarness.tick();
        });
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) ->
                GalleryCaptureHarness.registerClientCommands(event.getDispatcher()));
    }
}
