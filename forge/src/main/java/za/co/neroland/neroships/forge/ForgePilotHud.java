package za.co.neroland.neroships.forge;

//? if >=1.20.5 {
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
//?}
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import za.co.neroland.neroships.client.PilotPanel;

// The pilot panel's HUD layer. Only this class names Forge's overlay event (checked first by the setup).
final class ForgePilotHud {

    //? if >=1.20.5 {
    static final String EVENT_CLASS = "net.minecraftforge.client.event.AddGuiOverlayLayersEvent";
    //?} else {
    /*// Before 1.20.5 a HUD overlay is registered through RegisterGuiOverlaysEvent.
    static final String EVENT_CLASS = "net.minecraftforge.client.event.RegisterGuiOverlaysEvent";
    *///?}

    private ForgePilotHud() {
    }

    static void register(FMLJavaModLoadingContext context) {
        //? if >=1.21.9 {
        AddGuiOverlayLayersEvent.BUS.addListener(event -> event.getLayeredDraw().add(PilotPanel.ID,
                (graphics, delta) -> PilotPanel.render(graphics)));
        //?} else if >=1.21.6 {
        /*// Before 1.21.9 the overlay-layer event is on the mod bus group.
        AddGuiOverlayLayersEvent.getBus(context.getModBusGroup()).addListener(event -> event.getLayeredDraw()
                .add(PilotPanel.ID, (graphics, delta) -> PilotPanel.render(graphics)));
        *///?} else if >=1.20.5 {
        /*context.getModEventBus().addListener((AddGuiOverlayLayersEvent event) -> event.getLayeredDraw()
                .add(PilotPanel.ID, (graphics, delta) -> PilotPanel.render(graphics)));
        *///?} else {
        /*context.getModEventBus().addListener((net.minecraftforge.client.event.RegisterGuiOverlaysEvent event) ->
                event.registerAboveAll(PilotPanel.ID.getPath(),
                        (gui, graphics, partialTick, width, height) -> PilotPanel.render(graphics)));
        *///?}
    }
}
