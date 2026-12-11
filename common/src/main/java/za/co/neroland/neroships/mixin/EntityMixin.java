package za.co.neroland.neroships.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.neroships.deck.ShipBodies;

/**
 * Lets entities collide with ships. {@code collectCollidersIgnoringWorldBorder} gathers the shapes an entity's
 * movement is resolved against: the main move, the step-up attempt and the space-below test all go through it. Adding
 * the ships' block shapes there (in world space, at each ship's pose) lets vanilla's own collision resolve standing,
 * walking, jumping, stepping up and landing on a deck, on the server and on the client alike, with no second solver.
 * Every other entity, and every entity far from a ship, gets vanilla's list unchanged.
 */
@Mixin(Entity.class)
public abstract class EntityMixin {

    // 26.2 renamed vanilla's collectColliders (same signature and body) to collectCollidersIgnoringWorldBorder.
    //? if >=26.2 {
    @Inject(method = "collectCollidersIgnoringWorldBorder(Lnet/minecraft/world/entity/Entity;"
            + "Lnet/minecraft/world/level/Level;Ljava/util/List;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;",
            at = @At("RETURN"), cancellable = true)
    //?} else if >=1.21 {
    /*@Inject(method = "collectColliders(Lnet/minecraft/world/entity/Entity;"
            + "Lnet/minecraft/world/level/Level;Ljava/util/List;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;",
            at = @At("RETURN"), cancellable = true)
    *///?}
    //? if >=1.21 {
    private static void neroships$collideWithShips(Entity source, Level level, List<VoxelShape> entityColliders,
            AABB boundingBox, CallbackInfoReturnable<List<VoxelShape>> cir) {
        List<VoxelShape> vanilla = cir.getReturnValue();
        List<VoxelShape> withShips = ShipBodies.withShips(source, level, vanilla, boundingBox);
        if (withShips != vanilla) {
            cir.setReturnValue(withShips);
        }
    }
    //?} else {
    /*// Before 1.21 the colliders are gathered inside collideBoundingBox itself: the ships' shapes join the entity
    // colliders it starts from, and vanilla adds the world border and the level's blocks as usual (one re-entry).
    @Inject(method = "collideBoundingBox(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;"
            + "Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/level/Level;Ljava/util/List;)"
            + "Lnet/minecraft/world/phys/Vec3;", at = @At("HEAD"), cancellable = true)
    private static void neroships$collideWithShips(Entity source, net.minecraft.world.phys.Vec3 movement,
            AABB boundingBox, Level level, List<VoxelShape> entityColliders,
            CallbackInfoReturnable<net.minecraft.world.phys.Vec3> cir) {
        boolean[] inner = ShipBodies.LEGACY_COLLIDING.get();
        if (inner[0]) {
            return;
        }
        List<VoxelShape> withShips = ShipBodies.withShips(source, level, entityColliders,
                boundingBox.expandTowards(movement));
        if (withShips != entityColliders) {
            inner[0] = true;
            try {
                cir.setReturnValue(Entity.collideBoundingBox(source, movement, boundingBox, level, withShips));
            } finally {
                inner[0] = false;
            }
        }
    }
    *///?}
}
