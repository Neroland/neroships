package za.co.neroland.neroships.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.neroships.deck.SeatCarry;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.server.SeatsAboard;

/**
 * Lets entities collide with ships. {@code collectCollidersIgnoringWorldBorder} gathers the shapes an entity's
 * movement is resolved against: the main move, the step-up attempt and the space-below test all go through it. Adding
 * the ships' block shapes there (in world space, at each ship's pose) lets vanilla's own collision resolve standing,
 * walking, jumping, stepping up and landing on a deck, on the server and on the client alike, with no second solver.
 * Every other entity, and every entity far from a ship, gets vanilla's list unchanged.
 *
 * <p>It also brings other mods' seats aboard to the ship: a seat in a ship's plot is taken to the ship before its rider is
 * ({@link SeatsAboard}), and a rider set down in the plot is set down at the matching place on the deck.
 */
@Mixin(Entity.class)
public abstract class EntityMixin {

    // Somebody is about to sit down on an entity in an afloat ship's plot: a seat another mod made at its own block.
    //? if >=1.21.9 {
    @Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z", at = @At("HEAD"), cancellable = true)
    private void neroships$sitAboard(Entity vehicle, boolean force, boolean sendEvents,
            CallbackInfoReturnable<Boolean> cir) {
        if (!SeatsAboard.mount(vehicle)) {
            cir.setReturnValue(false);
        }
    }
    //?} else {
    /*@Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z", at = @At("HEAD"), cancellable = true)
    private void neroships$sitAboard(Entity vehicle, boolean force, CallbackInfoReturnable<Boolean> cir) {
        if (!SeatsAboard.mount(vehicle)) {
            cir.setReturnValue(false);
        }
    }
    *///?}

    // The place a seat sets its rider down is looked for round its block: aboard, that is in the plot.
    @Inject(method = "dismountTo(DDD)V", at = @At("HEAD"), cancellable = true)
    private void neroships$getOffAboard(double x, double y, double z, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        Vec3 at = SeatCarry.setDown(self.level(), x, y, z);
        if (at != null) {
            ci.cancel();
            self.dismountTo(at.x, at.y, at.z);
        }
    }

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
