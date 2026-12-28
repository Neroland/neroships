package za.co.neroland.neroships.forge;

//? if >=26.4 {
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
//?} else {
/*import net.minecraftforge.client.event.EntityRenderersEvent;
*///?}
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.event.TickEvent;
//? if >=1.21.6 {
import net.minecraftforge.eventbus.api.bus.BusGroup;
//?}
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.client.BerthScreen;
import za.co.neroland.neroships.client.GalleryCaptureHarness;
import za.co.neroland.neroships.client.HelmScreen;
import za.co.neroland.neroships.client.ShipClient;
import za.co.neroland.neroships.client.ShipEntityRenderers;
import za.co.neroland.neroships.client.ShipKeys;
import za.co.neroland.neroships.client.render.NameplateRenderer;
import za.co.neroland.neroships.menu.BerthMenu;
import za.co.neroland.neroships.menu.HelmMenu;
import za.co.neroland.neroships.menu.ModMenus;
import za.co.neroland.neroships.registry.ModBlockEntities;

/**
 * Forge client wiring: the client sink, the client tick, the gallery capture command, the helm screen and the pilot
 * panel's HUD layer. Forge 26.4 freezes the client registries before mods load and fires no register event for them,
 * so the menu-screen and entity-renderer registries are opened just long enough to add the helm screen and the seat's
 * empty renderer (as Neroland Core does). The HUD layer
 * is added only when this Forge build has the overlay-layer event ({@link ForgePilotHud}). Only loaded on a physical
 * client.
 */
final class ForgeClientSetup {

    private ForgeClientSetup() {
    }

    static void init(FMLJavaModLoadingContext context) {
        ShipClient.init();
        //? if >=1.21.6 {
        BusGroup modBusGroup = context.getModBusGroup();
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> {
            ShipClient.tick();
            GalleryCaptureHarness.tick();
        });
        RegisterClientCommandsEvent.BUS.addListener(event ->
                GalleryCaptureHarness.registerClientCommands(event.getDispatcher()));
        FMLClientSetupEvent.getBus(modBusGroup).addListener(event -> event.enqueueWork(ForgeClientSetup::screens));
        //?} else {
        /*// Before 1.21.6 Forge has one global event bus and one mod event bus.
        net.minecraftforge.eventbus.api.IEventBus modBus = context.getModEventBus();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) ->
                GalleryCaptureHarness.registerClientCommands(event.getDispatcher()));
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(ForgeClientSetup::screens));
        *///?}
        // Separate blocks rather than nested ones: Stonecutter does not open a branch that holds a nested condition.
        //? if >=1.20.4 <1.21.6 {
        /*net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent.Post event) -> {
            ShipClient.tick();
            GalleryCaptureHarness.tick();
        });
        *///?} else if <1.20.4 {
        /*// Before 1.20.4 (Forge 49.0) the client tick is one event with a phase.
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                ShipClient.tick();
                GalleryCaptureHarness.tick();
            }
        });
        *///?}
        //? if >=1.21.9 <26.4 {
        /*EntityRenderersEvent.RegisterRenderers.BUS.addListener(event -> {
            ShipEntityRenderers.register(event::registerEntityRenderer);
            event.registerBlockEntityRenderer(ModBlockEntities.NAMEPLATE.get(), ctx -> new NameplateRenderer());
        });
        *///?} else if >=1.21.6 <1.21.9 {
        /*// Before 1.21.9 the renderer event is on the mod bus group.
        EntityRenderersEvent.RegisterRenderers.getBus(modBusGroup).addListener(event -> {
            ShipEntityRenderers.register(event::registerEntityRenderer);
            event.registerBlockEntityRenderer(ModBlockEntities.NAMEPLATE.get(), ctx -> new NameplateRenderer());
        });
        *///?} else if <1.21.6 {
        /*modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            ShipEntityRenderers.register(event::registerEntityRenderer);
            event.registerBlockEntityRenderer(ModBlockEntities.NAMEPLATE.get(), ctx -> new NameplateRenderer());
        });
        *///?}
        //? if >=26.1 {
        net.minecraftforge.client.event.RegisterKeyMappingsEvent.BUS.addListener(
                event -> ShipKeys.all().forEach(event::register));
        //?} else if >=1.21.6 {
        /*net.minecraftforge.client.event.RegisterKeyMappingsEvent.getBus(modBusGroup).addListener(
                event -> ShipKeys.all().forEach(event::register));
        *///?} else {
        /*modBus.addListener((net.minecraftforge.client.event.RegisterKeyMappingsEvent event) ->
                ShipKeys.all().forEach(event::register));
        *///?}
        try {
            Class.forName(ForgePilotHud.EVENT_CLASS, false, ForgeClientSetup.class.getClassLoader());
            ForgePilotHud.register(context);
        } catch (ClassNotFoundException | LinkageError e) {
            NeroShipsCommon.LOGGER.warn("[NeroShips] This Forge build has no GUI overlay layer event; the pilot panel "
                    + "is off. Update Forge to the latest build for your version.");
        }
    }

    private static void screens() {
        MenuScreens.ScreenConstructor<HelmMenu, HelmScreen> helm = HelmScreen::new;
        MenuScreens.ScreenConstructor<BerthMenu, BerthScreen> berth = BerthScreen::new;
        //? if >=26.4 {
        registerClient(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(ModMenus.HELM.get()), helm);
        registerClient(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(ModMenus.BERTH.get()), berth);
        ShipEntityRenderers.register(ForgeClientSetup::entityRenderer);
        blockEntityRenderer(ModBlockEntities.NAMEPLATE.get(), ctx -> new NameplateRenderer());
        //?} else {
        /*// Before 26.4 there are no client registries: vanilla's screen map, opened by Forge's access transformer.
        MenuScreens.register(ModMenus.HELM.get(), helm);
        MenuScreens.register(ModMenus.BERTH.get(), berth);
        *///?}
    }

    //? if >=26.4 {
    private static <T extends Entity> void entityRenderer(EntityType<T> type, EntityRendererProvider<T> renderer) {
        registerClient(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), renderer);
    }

    @SuppressWarnings("unchecked")
    private static <T> void registerClient(Registry<T> registry, net.minecraft.resources.Identifier id, T value) {
        MappedRegistry<T> mapped = (MappedRegistry<T>) registry;
        mapped.unfreeze();
        try {
            Registry.register(mapped, id, value);
        } finally {
            mapped.freeze();
        }
    }

    private static <T extends net.minecraft.world.level.block.entity.BlockEntity,
            S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState> void blockEntityRenderer(
            net.minecraft.world.level.block.entity.BlockEntityType<? extends T> type,
            net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<T, S> provider) {
        registerClient(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
    }
    //?}
}
