package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import za.co.neroland.nerolandcore.energy.EnergyBuffer;
import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;

/**
 * A drive's energy. Any Neroland or standard energy source fills it through Core's energy lookup (each loader
 * exposes {@link #getEnergy}); nothing takes energy out of it but the ship it drives ({@code server.LiftDrives}).
 */
public abstract class DriveBlockEntity extends BlockEntity {

    private final int capacity;
    private final EnergyBuffer energy;

    /** A drive that holds {@code capacity} and takes in at most {@code insert} at a time. */
    protected DriveBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity, int insert) {
        super(type, pos, state);
        this.capacity = capacity;
        this.energy = new EnergyBuffer(capacity, insert, 0, this::energyChanged);
    }

    /** The drive's energy, for the energy lookup of each loader. */
    public NeroEnergyStorage getEnergy() {
        return energy;
    }

    /** The most energy it holds. */
    public int capacity() {
        return capacity;
    }

    public int stored() {
        return energy.getRaw();
    }

    /** Whether {@code amount} more fits. */
    public boolean fits(int amount) {
        return stored() + amount <= capacity;
    }

    public void add(int amount) {
        energy.generate(amount);
    }

    /** Takes up to {@code amount} and answers how much it had. */
    public int burn(int amount) {
        int taken = Math.max(0, Math.min(amount, stored()));
        energy.consume(taken);
        return taken;
    }

    /** Marks the chunk to be saved. A drive's charge weighs nothing, so its ship is not counted again for it. */
    private void energyChanged() {
        if (level != null) {
            level.blockEntityChanged(worldPosition);
        }
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        energy.setRaw(input.getIntOr("energy", 0));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("energy", stored());
    }
    //?} else {
    /*// Before 1.21.6 a block entity saves to a tag with the registries.
    @Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy.setRaw(charge(tag));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("energy", stored());
    }
    *///?}

    //? if >=1.21.5 <1.21.6 {
    /*private static int charge(CompoundTag tag) {
        return tag.getIntOr("energy", 0);
    }
    *///?} else if <1.21.5 {
    /*private static int charge(CompoundTag tag) {
        return tag.getInt("energy");
    }
    *///?}
}
