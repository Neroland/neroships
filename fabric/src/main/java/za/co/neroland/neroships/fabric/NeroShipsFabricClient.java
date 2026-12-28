package za.co.neroland.neroships.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//? if >=1.21.6 {
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
//?}
//? if >=26.4 {
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
//?} else {
/*import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
*///?}
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import za.co.neroland.neroships.client.BerthScreen;
import za.co.neroland.neroships.client.GalleryCaptureHarness;
import za.co.neroland.neroships.client.HelmScreen;
import za.co.neroland.neroships.client.PilotPanel;
import za.co.neroland.neroships.client.ShipClient;
import za.co.neroland.neroships.client.ShipEntityRenderers;
import za.co.neroland.neroships.client.ShipKeys;
import za.co.neroland.neroships.client.render.NameplateRenderer;
import za.co.neroland.neroships.menu.BerthMenu;
import za.co.neroland.neroships.menu.HelmMenu;
import za.co.neroland.neroships.menu.ModMenus;
import za.co.neroland.neroships.registry.ModBlockEntities;

/**
 * Fabric client entry point for NeroShips: the clientbound receivers, the client sink, the client tick, the gallery
 * capture command, the helm screen and the seat's empty renderer (26.4's client registries) and the pilot panel's HUD element.
 */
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
        MenuScreens.ScreenConstructor<HelmMenu, HelmScreen> helm = HelmScreen::new;
        MenuScreens.ScreenConstructor<BerthMenu, BerthScreen> berth = BerthScreen::new;
        //? if >=26.1 {
        ShipKeys.all().forEach(net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper::registerKeyMapping);
        //?} else {
        /*ShipKeys.all().forEach(net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper::registerKeyBinding);
        *///?}
        //? if >=26.4 {
        Registry.register(BuiltInClientRegistries.MENU_SCREEN,
                ResourceKey.create(ClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(ModMenus.HELM.get())),
                helm);
        Registry.register(BuiltInClientRegistries.MENU_SCREEN,
                ResourceKey.create(ClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(ModMenus.BERTH.get())),
                berth);
        ShipEntityRenderers.register(NeroShipsFabricClient::entityRenderer);
        blockEntityRenderer(ModBlockEntities.NAMEPLATE.get(), ctx -> new NameplateRenderer());
        HudElementRegistry.addLast(PilotPanel.ID, graphics -> PilotPanel.render(graphics));
        //?} else {
        /*// Before 26.4 there are no client registries: vanilla's maps, opened by Fabric API's transitive wideners.
        MenuScreens.register(ModMenus.HELM.get(), helm);
        MenuScreens.register(ModMenus.BERTH.get(), berth);
        ShipEntityRenderers.register(NeroShipsFabricClient::entityRenderer);
        BlockEntityRendererRegistry.register(ModBlockEntities.NAMEPLATE.get(), ctx -> new NameplateRenderer());
        *///?}
        //? if >=1.21.6 <26.4 {
        /*HudElementRegistry.addLast(PilotPanel.ID, (graphics, delta) -> PilotPanel.render(graphics));
        *///?} else if <1.21.6 {
        /*// Before 1.21.6 Fabric API has one HUD callback, drawn after vanilla's HUD.
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register(
                (graphics, delta) -> PilotPanel.render(graphics));
        *///?}
    }
    //? if >=26.4 {

    private static <T extends net.minecraft.world.level.block.entity.BlockEntity,
            S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState> void blockEntityRenderer(
            net.minecraft.world.level.block.entity.BlockEntityType<? extends T> type,
            net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<T, S> provider) {
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                ResourceKey.create(ClientRegistries.BLOCK_ENTITY_RENDERER,
                        BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type)),
                provider);
    }
    //?}

    private static <T extends Entity> void entityRenderer(EntityType<T> type, EntityRendererProvider<T> renderer) {
        //? if >=26.4 {
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER,
                ResourceKey.create(ClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type)),
                renderer);
        //?} else {
        /*EntityRendererRegistry.register(type, renderer);
        *///?}
    }
}
