package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import za.co.neroland.neroships.registry.ModBlockEntities;
import za.co.neroland.neroships.server.Berths;
import za.co.neroland.neroships.ship.ShipBlocks;
import za.co.neroland.neroships.ship.berth.Berth;
import za.co.neroland.neroships.ship.berth.BerthPlan;
import za.co.neroland.neroships.ship.berth.Lie;
import za.co.neroland.neroships.ship.fitting.NameplateText;

/**
 * A Berth Marker's settings: its {@link BerthPlan} and one optional name, cleaned by {@link NameplateText}. World data
 * kept with the block, with no player id, never logged. While its chunk is loaded on the server the marker is known to
 * {@link Berths}; adding and removing it there touches nothing in the world.
 */
public class BerthMarkerBlockEntity extends BlockEntity {

    private BerthPlan plan = BerthPlan.DEFAULT;
    private String name = "";

    public BerthMarkerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BERTH.get(), pos, state);
    }

    public BerthPlan plan() {
        return plan;
    }

    /** The berth's name, possibly empty. */
    public String name() {
        return name;
    }

    public void setPlan(BerthPlan next) {
        if (!next.equals(plan)) {
            plan = next;
            setChanged();
        }
    }

    /** Names the berth (cleaned). */
    public void setName(String typed) {
        String cleaned = NameplateText.clean(typed);
        if (!cleaned.equals(name)) {
            name = cleaned;
            setChanged();
        }
    }

    /** The berth this marker marks. */
    public Berth berth() {
        return new Berth(ShipBlocks.cell(worldPosition),
                ShipBlocks.heading(getBlockState().getValue(FittingBlock.FACING)), plan);
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level instanceof ServerLevel serverLevel) {
            Berths.add(serverLevel, this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel serverLevel) {
            Berths.remove(serverLevel, this);
        }
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level instanceof ServerLevel serverLevel) {
            Berths.add(serverLevel, this);
        }
    }

    private void read(int lie, int length, int beam, int offset, boolean tower, String text) {
        plan = new BerthPlan(Lie.byIndex(lie), length, beam, offset, tower);
        name = NameplateText.clean(text);
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        BerthPlan d = BerthPlan.DEFAULT;
        read(input.getIntOr("lie", d.lie().ordinal()), input.getIntOr("length", d.length()),
                input.getIntOr("beam", d.beam()), input.getIntOr("offset", d.offset()),
                input.getIntOr("tower", 0) != 0, input.getStringOr("name", ""));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("lie", plan.lie().ordinal());
        output.putInt("length", plan.length());
        output.putInt("beam", plan.beam());
        output.putInt("offset", plan.offset());
        output.putInt("tower", plan.tower() ? 1 : 0);
        output.putString("name", name);
    }
    //?} else {
    /*// Before 1.21.6 a block entity saves to a tag with the registries.
    @Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        BerthPlan d = BerthPlan.DEFAULT;
        read(number(tag, "lie", d.lie().ordinal()), number(tag, "length", d.length()), number(tag, "beam", d.beam()),
                number(tag, "offset", d.offset()), number(tag, "tower", 0) != 0, text(tag));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("lie", plan.lie().ordinal());
        tag.putInt("length", plan.length());
        tag.putInt("beam", plan.beam());
        tag.putInt("offset", plan.offset());
        tag.putInt("tower", plan.tower() ? 1 : 0);
        tag.putString("name", name);
    }
    *///?}

    // 1.21.5 gave CompoundTag's getters a fallback; before it a missing number reads 0 and a missing string "".
    //? if >=1.21.5 <1.21.6 {
    /*private static int number(CompoundTag tag, String key, int fallback) {
        return tag.getIntOr(key, fallback);
    }

    private static String text(CompoundTag tag) {
        return tag.getStringOr("name", "");
    }
    *///?} else if <1.21.5 {
    /*private static int number(CompoundTag tag, String key, int fallback) {
        return tag.contains(key) ? tag.getInt(key) : fallback;
    }

    private static String text(CompoundTag tag) {
        return tag.getString("name");
    }
    *///?}
}
