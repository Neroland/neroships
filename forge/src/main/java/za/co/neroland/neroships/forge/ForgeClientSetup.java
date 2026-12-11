package za.co.neroland.neroships.forge;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.client.GalleryCaptureHarness;
import za.co.neroland.neroships.client.HelmScreen;
import za.co.neroland.neroships.client.ShipClient;
import za.co.neroland.neroships.entity.SeatEntity;
import za.co.neroland.neroships.menu.HelmMenu;
import za.co.neroland.neroships.menu.ModMenus;
import za.co.neroland.neroships.registry.ModEntities;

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

    static void init(BusGroup modBusGroup) {
        ShipClient.init();
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> {
            ShipClient.tick();
            GalleryCaptureHarness.tick();
        });
        RegisterClientCommandsEvent.BUS.addListener(event ->
                GalleryCaptureHarness.registerClientCommands(event.getDispatcher()));
        FMLClientSetupEvent.getBus(modBusGroup).addListener(event -> event.enqueueWork(ForgeClientSetup::screens));
        try {
            Class.forName(ForgePilotHud.EVENT_CLASS, false, ForgeClientSetup.class.getClassLoader());
            ForgePilotHud.register();
        } catch (ClassNotFoundException | LinkageError e) {
            NeroShipsCommon.LOGGER.warn("[NeroShips] This Forge build has no GUI overlay layer event; the pilot panel "
                    + "is off. Update Forge to the latest build for your version.");
        }
    }

    private static void screens() {
        MenuScreens.ScreenConstructor<HelmMenu, HelmScreen> helm = HelmScreen::new;
        registerClient(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(ModMenus.HELM.get()), helm);
        EntityRendererProvider<SeatEntity> seat = NoopRenderer::new;
        registerClient(BuiltInClientRegistries.ENTITY_RENDERER,
                BuiltInRegistries.ENTITY_TYPE.getKey(ModEntities.SEAT.get()), seat);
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
}
