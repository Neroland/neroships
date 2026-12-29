package za.co.neroland.neroships.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import za.co.neroland.neroships.NeroShipsCommon;

/** NeroShips' tags read from Java (the tag files come from {@code tools/gen_resources.py}). */
public final class ModTags {

    /** Every helm: what a launch starts from, what is exempt from the use rule, what may not break afloat. */
    public static final TagKey<Block> HELMS = block("helms");

    /** The containers aboard that Cargo Hoists load and unload. */
    public static final TagKey<Block> CARGO_HOLDS = block("cargo_holds");

    /** What a Lift Drive burns: each item gives the same energy. */
    public static final TagKey<Item> LIFT_FUEL = TagKey.create(Registries.ITEM,
            Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, "lift_fuel"));

    /** Planks and other blocks of living trees (Neroland Core's tag): in a hull they heal by themselves. */
    public static final TagKey<Block> LIVING_WOOD = TagKey.create(Registries.BLOCK,
            Identifier.fromNamespaceAndPath("neroland", "living_wood"));

    private ModTags() {
    }

    private static TagKey<Block> block(String path) {
        return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, path));
    }
}
