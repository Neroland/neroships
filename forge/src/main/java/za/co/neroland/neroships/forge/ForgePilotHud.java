package za.co.neroland.neroships.forge;

import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;

import za.co.neroland.neroships.client.PilotPanel;

/** The pilot panel's HUD layer. Only this class names Forge's overlay-layer event (checked first by the setup). */
final class ForgePilotHud {

    static final String EVENT_CLASS = "net.minecraftforge.client.event.AddGuiOverlayLayersEvent";

    private ForgePilotHud() {
    }

    static void register() {
        AddGuiOverlayLayersEvent.BUS.addListener(event -> event.getLayeredDraw().add(PilotPanel.ID,
                (graphics, delta) -> PilotPanel.render(graphics)));
    }
}
