package za.co.neroland.neroships.deck;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.shapes.EntityCollisionContext;

/**
 * The collision context vanilla gives an entity ({@code CollisionContext.of(entity)}), with the entity's feet moved to
 * the matching height in a ship's plot. Blocks whose collision depends on whether the entity is above them
 * (scaffolding, powder snow, fluids) then answer as they would for an entity standing on the ship.
 */
final class PlotCollisionContext extends EntityCollisionContext {

    PlotCollisionContext(Entity entity, double plotFeetY) {
        //? if >=1.21.10 {
        super(entity.isDescending(), false, plotFeetY,
                entity instanceof LivingEntity living ? living.getMainHandItem() : ItemStack.EMPTY, false, entity);
        //?} else if >=1.21.5 {
        /*// On 1.21.8 and older the fluid rule is a predicate: vanilla's for an entity that does not always collide.
        super(entity.isDescending(), false, plotFeetY,
                entity instanceof LivingEntity living ? living.getMainHandItem() : ItemStack.EMPTY,
                entity instanceof LivingEntity standing ? fluid -> standing.canStandOnFluid(fluid) : fluid -> false,
                entity);
        *///?} else {
        /*// Before 1.21.5 the context has no placement flag.
        super(entity.isDescending(), plotFeetY,
                entity instanceof LivingEntity living ? living.getMainHandItem() : ItemStack.EMPTY,
                entity instanceof LivingEntity standing ? fluid -> standing.canStandOnFluid(fluid) : fluid -> false,
                entity);
        *///?}
    }
}
