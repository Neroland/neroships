package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import za.co.neroland.neroships.registry.ModBlockEntities;
import za.co.neroland.neroships.ship.fitting.NameplateText;

/**
 * The one line of text on a Pier Nameboard or a Ship Plaque, cleaned by {@link NameplateText}, saved with the block
 * and sent to clients in its update tag. It is free text a player copied from a named item: world data kept with the
 * block, with no player id, never logged. A nameplate placed before this block entity existed simply reads blank.
 */
public class NameplateBlockEntity extends BlockEntity {

    private static final String KEY = "text";

    private String text = "";

    public NameplateBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NAMEPLATE.get(), pos, state);
    }

    /** The line, possibly empty. */
    public String text() {
        return text;
    }

    /** Sets the line (cleaned) and sends it to clients; server side. */
    public void setText(String typed) {
        String cleaned = NameplateText.clean(typed);
        if (cleaned.equals(text)) {
            return;
        }
        text = cleaned;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        text = NameplateText.clean(input.getStringOr(KEY, ""));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!text.isEmpty()) {
            output.putString(KEY, text);
        }
    }
    //?} else {
    /*// Before 1.21.6 a block entity saves to a tag with the registries.
    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        text = NameplateText.clean(readText(tag));
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!text.isEmpty()) {
            tag.putString(KEY, text);
        }
    }
    *///?}

    // 1.21.5 turned CompoundTag's getters into Optionals with getStringOr; before it getString answers "" when absent.
    //? if >=1.21.5 <1.21.6 {
    /*private static String readText(CompoundTag tag) {
        return tag.getStringOr(KEY, "");
    }
    *///?} else if <1.21.5 {
    /*private static String readText(CompoundTag tag) {
        return tag.getString(KEY);
    }
    *///?}

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    //? if >=26.4 {
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
    //?} else if >=1.20.5 {
    /*public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
    *///?} else {
    /*public CompoundTag getUpdateTag() {
    *///?}
        CompoundTag tag = new CompoundTag();
        if (!text.isEmpty()) {
            tag.putString(KEY, text);
        }
        return tag;
    }
}
