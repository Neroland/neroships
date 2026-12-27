package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import za.co.neroland.neroships.registry.ModBlockEntities;
import za.co.neroland.neroships.server.Salvage;

/**
 * What a Salvage Winch has brought up: nine slots, which it fills by itself and a hopper or a player empties. Where it
 * is working is session memory ({@link Salvage}).
 */
public class SalvageWinchBlockEntity extends RandomizableContainerBlockEntity {

    public static final int SIZE = 9;

    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);

    public SalvageWinchBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WINCH.get(), pos, state);
    }

    /** The container on the sea bed being emptied, or null. */
    private BlockPos source;
    /** Whether something came up since the last player looked. */
    private boolean hauled;

    public BlockPos source() {
        return source;
    }

    public void setSource(BlockPos source) {
        this.source = source;
    }

    public void haul() {
        hauled = true;
    }

    /** Whether something came up since this was last asked. */
    public boolean takeHauled() {
        boolean was = hauled;
        hauled = false;
        return was;
    }

    /** Nothing but the winch itself puts goods here. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return false;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SalvageWinchBlockEntity winch) {
        if (level instanceof ServerLevel server) {
            Salvage.tick(server, pos, winch);
        }
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable(getBlockState().getBlock().getDescriptionId());
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new ChestMenu(MenuType.GENERIC_9x1, id, inventory, this, 1);
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        if (!tryLoadLootTable(input)) {
            ContainerHelper.loadAllItems(input, items);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!trySaveLootTable(output)) {
            ContainerHelper.saveAllItems(output, items);
        }
    }
    //?} else {
    /*// Before 1.21.6 a block entity saves to a tag with the registries.
    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        if (!tryLoadLootTable(tag)) {
            ContainerHelper.loadAllItems(tag, items, registries);
        }
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!trySaveLootTable(tag)) {
            ContainerHelper.saveAllItems(tag, items, registries);
        }
    }
    *///?}
}
