package za.co.neroland.neroships.mixin;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
//? if >=1.21.10 {
import net.minecraft.world.entity.ContainerUser;
//?}
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.phys.AABB;

import za.co.neroland.neroships.use.ShipUse;

/**
 * Keeps a container aboard open while someone uses it. Every few ticks a chest, barrel or shulker box counts the
 * players around it who have it open and closes its lid when there are none; for a container aboard it looks around
 * where the container is in the world (at the ship) instead of around its plot position, where nobody is. The same
 * players are found as vanilla's test would find (those whose open menu is this container); every other container is
 * vanilla's.
 */
@Mixin(ContainerOpenersCounter.class)
public abstract class ContainerOpenersCounterMixin {

    //? if >=1.20.5 {
    @Shadow
    private double maxInteractionRange;
    //?}

    //? if >=1.21.10 {
    @Inject(method = "getEntitiesWithContainerOpen(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)"
            + "Ljava/util/List;", at = @At("HEAD"), cancellable = true)
    private void neroships$openersAtTheShip(Level level, BlockPos pos,
            CallbackInfoReturnable<List<ContainerUser>> cir) {
        AABB box = ShipUse.openersSearchBox(level, pos, maxInteractionRange + 4.0);
        if (box == null) {
            return;
        }
        ContainerOpenersCounter self = (ContainerOpenersCounter) (Object) this;
        List<ContainerUser> users = new ArrayList<>();
        for (Entity entity : level.getEntities((Entity) null, box,
                e -> e instanceof ContainerUser user && !user.getLivingEntity().isSpectator()
                        && user.hasContainerOpen(self, pos))) {
            users.add((ContainerUser) entity);
        }
        cir.setReturnValue(users);
    }
    //?} else if >=1.20.5 {
    /*// On 1.21.8 and older the openers are the players that vanilla's isOwnContainer accepts.
    @Shadow
    protected abstract boolean isOwnContainer(net.minecraft.world.entity.player.Player player);

    @Inject(method = "getPlayersWithContainerOpen(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)"
            + "Ljava/util/List;", at = @At("HEAD"), cancellable = true)
    private void neroships$openersAtTheShip(Level level, BlockPos pos,
            CallbackInfoReturnable<List<net.minecraft.world.entity.player.Player>> cir) {
        AABB box = ShipUse.openersSearchBox(level, pos, maxInteractionRange + 4.0);
        if (box == null) {
            return;
        }
        List<net.minecraft.world.entity.player.Player> players = new ArrayList<>();
        for (Entity entity : level.getEntities((Entity) null, box,
                e -> e instanceof net.minecraft.world.entity.player.Player player && isOwnContainer(player))) {
            players.add((net.minecraft.world.entity.player.Player) entity);
        }
        cir.setReturnValue(players);
    }
    *///?} else {
    /*// Before 1.20.5 the openers are counted in getOpenCount, within 5 blocks of the container.
    @Shadow
    protected abstract boolean isOwnContainer(net.minecraft.world.entity.player.Player player);

    @Inject(method = "getOpenCount(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)I",
            at = @At("HEAD"), cancellable = true)
    private void neroships$openersAtTheShip(Level level, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        AABB box = ShipUse.openersSearchBox(level, pos, 5.0 + 4.0);
        if (box == null) {
            return;
        }
        cir.setReturnValue(level.getEntities((Entity) null, box,
                e -> e instanceof net.minecraft.world.entity.player.Player player && isOwnContainer(player)).size());
    }
    *///?}
}
