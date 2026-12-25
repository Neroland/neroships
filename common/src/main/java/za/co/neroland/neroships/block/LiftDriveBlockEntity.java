package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import za.co.neroland.nerolandcore.energy.EnergyBuffer;
import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;
import za.co.neroland.neroships.registry.ModBlockEntities;

/**
 * A Lift Drive's energy. Any Neroland or standard energy source fills it through Core's energy lookup (each loader
 * exposes {@link #getEnergy}); nothing takes energy out of it but the ship it holds up ({@code server.LiftDrives}).
 */
public class LiftDriveBlockEntity extends BlockEntity {

    public static final int CAPACITY = 400_000;
    /** The most energy taken in at a time. */
    public static final int MAX_INSERT = 4_000;

    private final EnergyBuffer energy = new EnergyBuffer(CAPACITY, MAX_INSERT, 0, this::energyChanged);

    public LiftDriveBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LIFT.get(), pos, state);
    }

    /** The drive's energy, for the energy lookup of each loader. */
    public NeroEnergyStorage getEnergy() {
        return energy;
    }

    public int stored() {
        return energy.getRaw();
    }

    /** Whether {@code amount} more fits. */
    public boolean fits(int amount) {
        return stored() + amount <= CAPACITY;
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
