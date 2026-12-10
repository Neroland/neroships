package za.co.neroland.neroships.neoforge;

import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import za.co.neroland.neroships.client.ShipClient;

/** NeoForge client wiring: the client sink and the client tick. Only loaded on a physical client. */
final class NeoForgeClientSetup {

    private NeoForgeClientSetup() {
    }

    static void init() {
        ShipClient.init();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ShipClient.tick());
    }
}
