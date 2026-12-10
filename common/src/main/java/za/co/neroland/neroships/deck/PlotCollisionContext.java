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
        super(entity.isDescending(), false, plotFeetY,
                entity instanceof LivingEntity living ? living.getMainHandItem() : ItemStack.EMPTY, false, entity);
    }
}
