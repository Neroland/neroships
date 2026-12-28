package za.co.neroland.neroships.client.sea;

import net.minecraft.client.model.geom.ModelPart;

/** A razorfin swims from the tail; charging, it lays its blade back, pins its fins and opens its jaws. */
final class RazorfinRig extends SeaRig {

    private final ModelPart body = part("body");
    private final ModelPart head = part("head");
    private final ModelPart jaw = part("jaw");
    private final ModelPart razor = part("razor");
    private final ModelPart finL = part("fin_l");
    private final ModelPart finR = part("fin_r");
    private final ModelPart rear = part("rear");
    private final ModelPart tail = part("tail");
    private final ModelPart fluke = part("fluke");

    RazorfinRig(ModelPart root) {
        super(root, SeaModels.RAZORFIN_PARTS);
    }

    @Override
    void pose(SeaPose p) {
        double charge = p.roused ? 1 : 0;
        double beat = p.age * (p.inWater ? 0.28 + 0.38 * charge : 0.75);
        double strength = p.inWater ? 0.55 + 0.45 * Math.min(1, p.walkSpeed) + 0.25 * charge : 0.9;
        turn(body, p.inWater ? p.headPitch : 0, Math.sin(beat) * 0.07 * strength, 0);
        turn(head, 0, Math.sin(beat + 0.7) * -0.11 * strength + p.headYaw * 0.3, 0);
        rear.yRot += (float) (Math.sin(beat - 0.9) * 0.24 * strength);
        tail.yRot += (float) (Math.sin(beat - 1.7) * 0.36 * strength);
        fluke.yRot += (float) (Math.sin(beat - 2.4) * 0.48 * strength);
        double paddle = Math.sin(p.age * 0.16) * 0.14 * (1 - charge);
        turn(finL, 0, -0.65 * charge, paddle + 0.12 * charge);
        turn(finR, 0, 0.65 * charge, -paddle - 0.12 * charge);
        razor.xRot -= (float) (0.62 * charge + Math.sin(p.age * 0.11) * 0.02);
        double bite = Math.sin(p.attack * Math.PI);
        jaw.xRot += (float) (0.05 + Math.sin(p.age * 0.09) * 0.04 + 0.5 * charge * (1 - bite) + 0.65 * bite);
        head.xRot -= (float) (0.12 * charge + 0.14 * bite);
        if (!p.inWater) {                                                  // stranded: over on its side, thrashing
            body.zRot += (float) (1.35 + Math.sin(p.age * 0.5) * 0.12);
            body.y += 4 - (float) Math.abs(Math.sin(p.age * 0.38)) * 2.5F;
        }
    }
}
