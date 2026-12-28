package za.co.neroland.neroships.neoforge;

//? if >=26.4 {
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
//?} else if >=1.20.4 {
/*import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
*///?} else {
/*import net.neoforged.neoforge.client.event.EntityRenderersEvent;
*///?}
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
//? if >=1.20.5 {
import net.neoforged.neoforge.client.event.ClientTickEvent;
//?}
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
//? if >=1.20.5 <26.4 {
/*import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
*///?}
import net.neoforged.neoforge.common.NeoForge;

import za.co.neroland.neroships.client.BerthScreen;
import za.co.neroland.neroships.client.GalleryCaptureHarness;
import za.co.neroland.neroships.client.HelmScreen;
import za.co.neroland.neroships.client.PilotPanel;
import za.co.neroland.neroships.client.ShipClient;
import za.co.neroland.neroships.client.ShipEntityRenderers;
import za.co.neroland.neroships.client.ShipKeys;
import za.co.neroland.neroships.client.render.NameplateRenderer;
import za.co.neroland.neroships.menu.ModMenus;
import za.co.neroland.neroships.registry.ModBlockEntities;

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
        //? if >=1.20.5 {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            ShipClient.tick();
            GalleryCaptureHarness.tick();
        });
        //?} else {
        /*// Before 1.20.5 the client tick is one event with a phase.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.TickEvent.ClientTickEvent event) -> {
            if (event.phase == net.neoforged.neoforge.event.TickEvent.Phase.END) {
                ShipClient.tick();
                GalleryCaptureHarness.tick();
            }
        });
        *///?}
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) ->
                GalleryCaptureHarness.registerClientCommands(event.getDispatcher()));
        MenuScreens.ScreenConstructor<za.co.neroland.neroships.menu.HelmMenu, HelmScreen> helm = HelmScreen::new;
        MenuScreens.ScreenConstructor<za.co.neroland.neroships.menu.BerthMenu, BerthScreen> berth = BerthScreen::new;
        modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent event) ->
                ShipKeys.all().forEach(event::register));
        //? if >=26.4 {
        modEventBus.addListener((RegisterEvent event) -> event.register(ClientRegistries.MENU_SCREEN,
                helper -> helper.register(BuiltInRegistries.MENU.getKey(ModMenus.HELM.get()),
                        (MenuScreens.ScreenConstructor<?, ?>) helm)));
        modEventBus.addListener((RegisterEvent event) -> event.register(ClientRegistries.MENU_SCREEN,
                helper -> helper.register(BuiltInRegistries.MENU.getKey(ModMenus.BERTH.get()),
                        (MenuScreens.ScreenConstructor<?, ?>) berth)));
        modEventBus.addListener((RegisterEvent event) -> event.register(ClientRegistries.ENTITY_RENDERER,
                helper -> ShipEntityRenderers.register(new ShipEntityRenderers.Sink() {
                    @Override
                    public <T extends Entity> void accept(EntityType<T> type, EntityRendererProvider<T> renderer) {
                        helper.register(BuiltInRegistries.ENTITY_TYPE.getKey(type), renderer);
                    }
                })));
        modEventBus.addListener((RegisterEvent event) -> event.register(ClientRegistries.BLOCK_ENTITY_RENDERER,
                helper -> renderer(helper, ModBlockEntities.NAMEPLATE.get(), ctx -> new NameplateRenderer())));
        // NeoForge renamed gui layers to hud layers during the 26.4 beta (26.4.0.6-beta).
        modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterHudLayersEvent event) ->
                event.registerAboveAll(PilotPanel.ID, graphics -> PilotPanel.render(graphics)));
        //?} else if >=1.20.5 {
        /*// Before 26.4 menu screens and entity renderers have their own NeoForge events, and a layer takes the delta.
        modEventBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModMenus.HELM.get(), helm));
        modEventBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModMenus.BERTH.get(), berth));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                ShipEntityRenderers.register(event::registerEntityRenderer));
        modEventBus.addListener((RegisterGuiLayersEvent event) ->
                event.registerAboveAll(PilotPanel.ID, (graphics, delta) -> PilotPanel.render(graphics)));
        *///?}
        //? if <26.4 {
        /*// Before 26.4 block-entity renderers have their own NeoForge event.
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(ModBlockEntities.NAMEPLATE.get(), ctx -> new NameplateRenderer()));
        *///?}
        //? if <1.20.5 >=1.20.4 {
        /*// Before 1.20.5 a HUD overlay is registered through RegisterGuiOverlaysEvent.
        modEventBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModMenus.HELM.get(), helm));
        modEventBus.addListener((RegisterMenuScreensEvent event) -> event.register(ModMenus.BERTH.get(), berth));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                ShipEntityRenderers.register(event::registerEntityRenderer));
        modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterGuiOverlaysEvent event) ->
                event.registerAboveAll(PilotPanel.ID.getPath(),
                        (gui, graphics, partialTick, width, height) -> PilotPanel.render(graphics)));
        *///?} else if <1.20.4 {
        /*// Before 1.20.4 menu screens are registered on client setup (NeoForge opens MenuScreens.register).
        modEventBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) ->
                event.enqueueWork(() -> {
                    MenuScreens.register(ModMenus.HELM.get(), helm);
                    MenuScreens.register(ModMenus.BERTH.get(), berth);
                }));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                ShipEntityRenderers.register(event::registerEntityRenderer));
        modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterGuiOverlaysEvent event) ->
                event.registerAboveAll(PilotPanel.ID.getPath(),
                        (gui, graphics, partialTick, width, height) -> PilotPanel.render(graphics)));
        *///?}
    }
    //? if >=26.4 {

    private static <T extends net.minecraft.world.level.block.entity.BlockEntity,
            S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState> void renderer(
            RegisterEvent.RegisterHelper<
                    net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<?, ?>> helper,
            net.minecraft.world.level.block.entity.BlockEntityType<? extends T> type,
            net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<T, S> provider) {
        helper.register(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
    }
    //?}
}
