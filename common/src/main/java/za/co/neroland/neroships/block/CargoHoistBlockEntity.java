package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.neroships.registry.ModBlockEntities;
import za.co.neroland.neroships.server.CargoHoists;

/**
 * Makes a Cargo Hoist known to {@link CargoHoists} while its chunk is loaded on the server. Saves nothing; adding and
 * removing it there touches nothing in the world.
 */
public class CargoHoistBlockEntity extends BlockEntity {

    public CargoHoistBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HOIST.get(), pos, state);
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level instanceof ServerLevel serverLevel) {
            CargoHoists.add(serverLevel, worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel serverLevel) {
            CargoHoists.remove(serverLevel, worldPosition);
        }
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level instanceof ServerLevel serverLevel) {
            CargoHoists.add(serverLevel, worldPosition);
        }
    }
}
