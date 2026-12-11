package za.co.neroland.neroships.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

import za.co.neroland.nerolandcore.registry.PropertiesCompat;
import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.neroships.NeroShipsCommon;

/** NeroShips' items. The Ship Helm is in NeroShips' creative tab, and is crafted from the recipe shipped as data. */
public final class ModItems {

    public static final RegistrationProvider<Item> ITEMS =
            RegistrationProvider.get(Registries.ITEM, NeroShipsCommon.MOD_ID);

    public static final RegistryEntry<Item> SHIP_HELM = ITEMS.register(ModBlocks.SHIP_HELM_ID,
            key -> new BlockItem(ModBlocks.SHIP_HELM.get(), PropertiesCompat.item(key).useBlockDescriptionPrefix()));

    private ModItems() {
    }

    /** Forces registration and queues the items in NeroShips' creative tab (common init step 3). */
    public static void init() {
        ModCreativeTab.add(SHIP_HELM::get);
    }
}
