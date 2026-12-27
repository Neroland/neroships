package za.co.neroland.neroships.registry;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import za.co.neroland.nerolandcore.registry.PropertiesCompat;
import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.item.BoardingLineItem;
import za.co.neroland.neroships.item.BuoyItem;
import za.co.neroland.neroships.item.CaptainsLogItem;
import za.co.neroland.neroships.item.SextantItem;
import za.co.neroland.neroships.item.ShipBlockItem;
import za.co.neroland.neroships.item.ShipDoorItem;
import za.co.neroland.neroships.item.ShipItem;
import za.co.neroland.neroships.item.WhistleItem;

/**
 * NeroShips' items: one per row of {@link ContentTable} (a block's item, or an item of its own), all in NeroShips'
 * creative tab in the table's order. Recipes ship as data.
 */
public final class ModItems {

    public static final RegistrationProvider<Item> ITEMS =
            RegistrationProvider.get(Registries.ITEM, NeroShipsCommon.MOD_ID);

    private static final Map<String, RegistryEntry<Item>> BY_ID = new LinkedHashMap<>();

    static {
        for (ContentTable.Row row : ContentTable.ROWS) {
            BY_ID.put(row.id(), ITEMS.register(row.id(), key -> create(row, key)));
        }
    }

    public static final RegistryEntry<Item> SHIP_HELM = BY_ID.get(ModBlocks.SHIP_HELM_ID);

    private ModItems() {
    }

    /** Forces registration and queues the items in NeroShips' creative tab (common init step 3). */
    public static void init() {
        for (RegistryEntry<Item> entry : BY_ID.values()) {
            ModCreativeTab.add(entry::get);
        }
    }

    public static RegistryEntry<Item> entry(String id) {
        RegistryEntry<Item> entry = BY_ID.get(id);
        if (entry == null) {
            throw new IllegalArgumentException("no NeroShips item " + id);
        }
        return entry;
    }

    public static Item item(String id) {
        return entry(id).get();
    }

    /** Every registered item, in tab order. */
    public static Map<String, RegistryEntry<Item>> all() {
        return Collections.unmodifiableMap(BY_ID);
    }

    private static Item create(ContentTable.Row row, ResourceKey<Item> key) {
        Item.Properties p = PropertiesCompat.item(key).stacksTo(row.stackSize());
        if (row.isBlock()) {
            Block block = ModBlocks.block(row.id());
            p = p.useBlockDescriptionPrefix();
            return switch (row.archetype()) {
                case "door" -> new ShipDoorItem(block, p);
                case "floats_on_water" -> new BuoyItem(block, p);
                default -> new ShipBlockItem(block, p);
            };
        }
        if ("minecraft:bucket".equals(row.craftRemainder())) {
            p = p.craftRemainder(Items.BUCKET);
        } else if (row.craftRemainder() != null) {
            throw new IllegalStateException(row.id() + ": unsupported craft remainder " + row.craftRemainder());
        }
        return switch (row.id()) {
            case "sextant" -> new SextantItem(p);
            case "captains_log" -> new CaptainsLogItem(p);
            case "boarding_line" -> new BoardingLineItem(p);
            case "boatswains_whistle" -> new WhistleItem(p);
            default -> new ShipItem(p);
        };
    }
}
