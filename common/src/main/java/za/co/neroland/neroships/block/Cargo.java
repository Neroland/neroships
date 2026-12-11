package za.co.neroland.neroships.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.menu.MenuOpener;

/**
 * What the two cargo blocks share: open the 27-slot screen through {@link MenuOpener}, and give comparators the fill
 * level. Who may open cargo aboard a ship is the crew rule, checked before the use reaches the block.
 */
public final class Cargo {

    private Cargo() {
    }

    public static InteractionResult open(Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof CargoBlockEntity cargo) {
            if (MenuOpener.open(player, cargo).isPresent()) {
                Vec3 at = ShipBlockPlaces.seen(serverLevel, pos, 0);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.5F, 1.0F);
            }
        }
        return InteractionResult.SUCCESS;
    }

    public static int signal(Level level, BlockPos pos) {
        return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
    }
}
