package za.co.neroland.neroships.client.sea;

import net.minecraft.client.model.geom.ModelPart;

/** Lays the arm's segments along the line in {@link SeaPose#line}, suckers on the side it reaches to. */
final class GrasperArmRig extends SeaRig {

    static final int SEGMENTS = ArmCurve.JOINTS - 1;

    GrasperArmRig(ModelPart root) {
        super(root, SeaModels.GRASPER_ARM_PARTS);
    }

    @Override
    void pose(SeaPose p) {
        double[] side = {-p.towards[2], 0, p.towards[0]};
        for (int n = 0; n < SEGMENTS; n++) {
            ModelPart segment = part("seg_" + n);
            segment.visible = p.line.length > n + 1;
            if (segment.visible) {
                double[] on = Aim.unit(Aim.minus(p.line[n + 1], p.line[n], 1));
                Aim.place(segment, p.line[n], on, Aim.cross(side, on));
                double pulse = 1 + 0.03 * Math.sin(p.age * 0.14 - n * 0.8);
                segment.xScale = (float) pulse;
                segment.yScale = (float) pulse;
            }
        }
    }
}
