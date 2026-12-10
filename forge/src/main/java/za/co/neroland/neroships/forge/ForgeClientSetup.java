package za.co.neroland.neroships.forge;

import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.event.TickEvent;

import za.co.neroland.neroships.client.GalleryCaptureHarness;
import za.co.neroland.neroships.client.ShipClient;

/** Forge client wiring: the client sink, the client tick and the gallery capture command. Only loaded on a physical client. */
final class ForgeClientSetup {

    private ForgeClientSetup() {
    }

    static void init() {
        ShipClient.init();
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> {
            ShipClient.tick();
            GalleryCaptureHarness.tick();
        });
        RegisterClientCommandsEvent.BUS.addListener(event ->
                GalleryCaptureHarness.registerClientCommands(event.getDispatcher()));
    }
}
