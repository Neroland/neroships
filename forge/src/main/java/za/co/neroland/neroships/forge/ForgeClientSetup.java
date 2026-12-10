package za.co.neroland.neroships.forge;

import net.minecraftforge.event.TickEvent;

import za.co.neroland.neroships.client.ShipClient;

/** Forge client wiring: the client sink and the client tick. Only loaded on a physical client. */
final class ForgeClientSetup {

    private ForgeClientSetup() {
    }

    static void init() {
        ShipClient.init();
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> ShipClient.tick());
    }
}
