package za.co.neroland.neroships.neoforge;

import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;

import za.co.neroland.neroships.client.GalleryCaptureHarness;
import za.co.neroland.neroships.client.HelmScreen;
import za.co.neroland.neroships.client.PilotPanel;
import za.co.neroland.neroships.client.ShipClient;
import za.co.neroland.neroships.entity.SeatEntity;
import za.co.neroland.neroships.menu.ModMenus;
import za.co.neroland.neroships.registry.ModEntities;

/**
 * NeoForge client wiring: the client sink, the client tick, the gallery capture command, the helm screen (26.4 keeps
 * menu screens and entity renderers in client registries, filled through {@link RegisterEvent}; the seat draws
 * nothing) and the pilot panel's HUD layer. Only loaded on a physical client.
 */
final class NeoForgeClientSetup {

    private NeoForgeClientSetup() {
    }

    static void init(IEventBus modEventBus) {
        ShipClient.init();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            ShipClient.tick();
            GalleryCaptureHarness.tick();
        });
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) ->
                GalleryCaptureHarness.registerClientCommands(event.getDispatcher()));
        modEventBus.addListener((RegisterEvent event) -> event.register(ClientRegistries.MENU_SCREEN,
                helper -> helper.register(BuiltInRegistries.MENU.getKey(ModMenus.HELM.get()),
                        (MenuScreens.ScreenConstructor<?, ?>) (MenuScreens.ScreenConstructor<
                                za.co.neroland.neroships.menu.HelmMenu, HelmScreen>) HelmScreen::new)));
        EntityRendererProvider<SeatEntity> seat = NoopRenderer::new;
        modEventBus.addListener((RegisterEvent event) -> event.register(ClientRegistries.ENTITY_RENDERER,
                helper -> helper.register(BuiltInRegistries.ENTITY_TYPE.getKey(ModEntities.SEAT.get()), seat)));
        modEventBus.addListener((RegisterGuiLayersEvent event) ->
                event.registerAboveAll(PilotPanel.ID, graphics -> PilotPanel.render(graphics)));
    }
}
