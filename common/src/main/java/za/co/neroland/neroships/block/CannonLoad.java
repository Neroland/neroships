package za.co.neroland.neroships.block;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.neroships.registry.ModItems;

/** What lies in a Deck Cannon. */
public enum CannonLoad implements StringRepresentable {
    NONE(null),
    ROUND("round_shot"),
    CHAIN("chain_shot"),
    GRAPPLE("grapple_shot");

    private final String item;

    CannonLoad(String item) {
        this.item = item;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The shot as an item; empty for {@link #NONE}. */
    public ItemStack stack() {
        return item == null ? ItemStack.EMPTY : new ItemStack(ModItems.item(item));
    }

    /** What {@code stack} loads, or {@link #NONE}. */
    public static CannonLoad of(ItemStack stack) {
        for (CannonLoad load : values()) {
            if (load.item != null && stack.is(ModItems.item(load.item))) {
                return load;
            }
        }
        return NONE;
    }
}
