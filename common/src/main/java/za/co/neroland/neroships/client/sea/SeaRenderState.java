package za.co.neroland.neroships.client.sea;

//? if >=1.21.2 {
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
//?}

/** Vanilla's living state and the pose, read when the frame is prepared; older lines keep the pose in the model. */
//? if >=1.21.2 {
public final class SeaRenderState extends LivingEntityRenderState {
//?} else {
/*public final class SeaRenderState {
*///?}

    SeaPose sea = new SeaPose();
}
