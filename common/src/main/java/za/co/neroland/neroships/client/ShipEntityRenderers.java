package za.co.neroland.neroships.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

import za.co.neroland.neroships.client.sea.SeaKind;
import za.co.neroland.neroships.client.sea.SeaRenderer;
import za.co.neroland.neroships.registry.ModEntities;

/** The one list of entity renderers; each loader passes its own way to register one. */
public final class ShipEntityRenderers {

    /** How a loader registers a renderer. */
    public interface Sink {
        <T extends Entity> void accept(EntityType<T> type, EntityRendererProvider<T> renderer);
    }

    private ShipEntityRenderers() {
    }

    public static void register(Sink sink) {
        sink.accept(ModEntities.SEAT.get(), NoopRenderer::new);
        sink.accept(ModEntities.CANNON_SHOT.get(), ctx -> new ThrownItemRenderer<>(ctx, 1.0F, false));
        sink.accept(ModEntities.CORSAIR.get(), sea(SeaKind.CORSAIR));
        sink.accept(ModEntities.RAZORFIN.get(), sea(SeaKind.RAZORFIN));
        sink.accept(ModEntities.GRASPER.get(), sea(SeaKind.GRASPER));
        sink.accept(ModEntities.GRASPER_ARM.get(), sea(SeaKind.GRASPER_ARM));
        sink.accept(ModEntities.TIDEWYRM.get(), sea(SeaKind.TIDEWYRM));
    }

    /** A renderer of one of the sea's creatures; every one of them reads the entity as a mob. */
    @SuppressWarnings("unchecked")
    private static <T extends Mob> EntityRendererProvider<T> sea(SeaKind kind) {
        return (EntityRendererProvider<T>) (EntityRendererProvider<?>) (EntityRendererProvider<Mob>) context ->
                new SeaRenderer(context, kind);
    }
}
