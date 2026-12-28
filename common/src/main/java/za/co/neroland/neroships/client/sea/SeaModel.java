package za.co.neroland.neroships.client.sea;

//? if >=1.21.2 {
import net.minecraft.client.model.EntityModel;
//?} else {
/*import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Mob;
*///?}

/** Hands a frame's {@link SeaPose} to the creature's {@link SeaRig}. */
//? if >=1.21.2 {
public final class SeaModel extends EntityModel<SeaRenderState> {
//?} else {
/*public final class SeaModel extends HierarchicalModel<Mob> {
*///?}

    private final SeaRig rig;

    //? if >=1.21.2 {
    SeaModel(SeaRig rig) {
        super(rig.root);
        this.rig = rig;
    }

    @Override
    public void setupAnim(SeaRenderState state) {
        super.setupAnim(state);                                            // back to the rest pose
        rig.pose(state.sea);
    }
    //?} else {
    /*// There is no render state on these lines: the renderer leaves the pose here before it draws.
    SeaPose sea = new SeaPose();

    SeaModel(SeaRig rig) {
        this.rig = rig;
    }

    @Override
    public ModelPart root() {
        return rig.root;
    }

    @Override
    public void setupAnim(Mob entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        rig.root.getAllParts().forEach(ModelPart::resetPose);
        rig.pose(sea);
    }
    *///?}
}
