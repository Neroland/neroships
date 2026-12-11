package za.co.neroland.neroships.mixin;

//? if <1.20.5 {
/*import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;

import za.co.neroland.neroships.use.ShipUse;
*///?}
import org.spongepowered.asm.mixin.Mixin;

// Before 1.20.5 a container block entity's "still valid" test is a fixed distance from the player to the block
// (Container.stillValidBlockEntity, a static interface method). For a container aboard it is far away in the ship's
// plot, so a menu on it would close at once; where vanilla says no, the 1.20.5 rule asks again from the eyes carried
// into plot space (ShipUse.reaches, buffer 4 like 1.20.5's stillValidBlockEntity). The targets are the vanilla
// classes that call that test: chests, barrels, shulker boxes, dispensers, hoppers and NeroShips' cargo (all
// RandomizableContainerBlockEntity), furnaces and brewing stands. From 1.20.5 on PlayerMixin's reach hook covers
// them, and this mixin is empty.
//? if <1.20.5 {
/*@Mixin({net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity.class,
        net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.class,
        net.minecraft.world.level.block.entity.BrewingStandBlockEntity.class})
*///?} else {
@Mixin(net.minecraft.world.level.block.entity.BlockEntity.class)
//?}
public abstract class ContainerReachMixin {

    //? if <1.20.5 {
    /*@Inject(method = "stillValid(Lnet/minecraft/world/entity/player/Player;)Z", at = @At("RETURN"),
            cancellable = true)
    private void neroships$reachShipContainer(Player player, CallbackInfoReturnable<Boolean> cir) {
        BlockEntity self = (BlockEntity) (Object) this;
        if (!cir.getReturnValueZ() && self.getLevel() != null
                && self.getLevel().getBlockEntity(self.getBlockPos()) == self
                && ShipUse.reaches(player, self.getBlockPos(), 4.0)) {
            cir.setReturnValue(true);
        }
    }
    *///?}
}
