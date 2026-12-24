package za.co.neroland.neroships.menu;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.neroships.NeroShipsCommon;

/**
 * NeroShips' menu types, registered through Core's registration seam over the vanilla {@code MENU} registry (common
 * init step 3). Each loader registers the matching screen in its client setup.
 */
public final class ModMenus {

    public static final RegistrationProvider<MenuType<?>> MENUS =
            RegistrationProvider.get(Registries.MENU, NeroShipsCommon.MOD_ID);

    public static final RegistryEntry<MenuType<HelmMenu>> HELM =
            MENUS.register("helm", key -> new MenuType<>(HelmMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryEntry<MenuType<BerthMenu>> BERTH =
            MENUS.register("berth", key -> new MenuType<>(BerthMenu::new, FeatureFlags.VANILLA_SET));

    private ModMenus() {
    }

    /** Forces registration (common init step 3). */
    public static void init() {
    }
}
