package za.co.neroland.neroships.mixin;

//? if <1.20.5 {
/*import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.block.Block;

import za.co.neroland.neroships.use.ShipUse;
*///?}
import org.spongepowered.asm.mixin.Mixin;

// Before 1.20.5 a block menu (crafting table, anvil, stonecutter, loom, enchanting table and the like) is "still
// valid" within a fixed distance of the block (AbstractContainerMenu.stillValid(access, player, block)). For a block
// aboard, where vanilla says no, the 1.20.5 rule asks again from the eyes carried into plot space (ShipUse.reaches,
// buffer 4 like 1.20.5). From 1.20.5 on PlayerMixin's reach hook covers it, and this mixin is empty.
@Mixin(net.minecraft.world.inventory.AbstractContainerMenu.class)
public abstract class MenuReachMixin {

    //? if <1.20.5 {
    /*@Inject(method = "stillValid(Lnet/minecraft/world/inventory/ContainerLevelAccess;"
            + "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/block/Block;)Z",
            at = @At("RETURN"), cancellable = true)
    private static void neroships$reachShipBlock(ContainerLevelAccess access, Player player, Block block,
            CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && access.evaluate((level, pos) -> level.getBlockState(pos).is(block)
                && ShipUse.reaches(player, pos, 4.0), false)) {
            cir.setReturnValue(true);
        }
    }
    *///?}
}
