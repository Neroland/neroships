package za.co.neroland.neroships.client.sea;

import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/** The five creatures {@link SeaRenderer} draws: their mesh, how it moves, and how the renderer treats them. */
public enum SeaKind {
    CORSAIR(SeaModels::corsair, CorsairRig::new, 0.5F, false, false),
    RAZORFIN(SeaModels::razorfin, RazorfinRig::new, 0.6F, false, true),
    GRASPER(SeaModels::grasper, GrasperRig::new, 2.6F, false, true),
    GRASPER_ARM(SeaModels::grasperArm, GrasperArmRig::new, 0.0F, true, false),
    TIDEWYRM(SeaModels::tidewyrm, TidewyrmRig::new, 0.0F, true, true);

    final Supplier<LayerDefinition> mesh;
    final Function<ModelPart, SeaRig> rig;
    final float shadow;
    /** Its parts are placed along the world's axes, so the renderer must not turn it by its own yaw. */
    final boolean laidOut;
    /** It has a second sheet of texels that shine in the dark. */
    final boolean glows;

    SeaKind(Supplier<LayerDefinition> mesh, Function<ModelPart, SeaRig> rig, float shadow, boolean laidOut,
            boolean glows) {
        this.mesh = mesh;
        this.rig = rig;
        this.shadow = shadow;
        this.laidOut = laidOut;
        this.glows = glows;
    }

    SeaRig bake() {
        return rig.apply(mesh.get().bakeRoot());
    }
}
