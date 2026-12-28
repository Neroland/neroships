package za.co.neroland.neroships.client.sea;

import net.minecraft.client.model.geom.ModelPart;

/** The Grasper drifts and breathes with its eyes half shut; angry, they open, its fins spread and its beak gapes. */
final class GrasperRig extends SeaRig {

    private final ModelPart body = part("body");
    private final ModelPart mantle = part("mantle");
    private final ModelPart mantleMid = part("mantle_mid");
    private final ModelPart mantleTop = part("mantle_top");
    private final ModelPart beakTop = part("beak_top");
    private final ModelPart beakLow = part("beak_low");

    GrasperRig(ModelPart root) {
        super(root, SeaModels.GRASPER_PARTS);
    }

    @Override
    void pose(SeaPose p) {
        double rage = p.roused ? 1 : 0;
        double pace = 0.055 + 0.065 * rage;
        double breath = Math.sin(p.age * pace);
        turn(body, p.headPitch * 0.35 + Math.sin(p.age * 0.031) * 0.03, p.headYaw * 0.4, Math.sin(p.age * 0.023) * 0.04);
        body.y += (float) (breath * 1.2 + p.death * 34);
        body.zRot += (float) (p.death * 0.7);
        swell(mantle, 0.035 * breath + 0.05 * rage);
        swell(mantleMid, 0.045 * Math.sin(p.age * pace - 0.6) + 0.05 * rage);
        turn(mantle, 0.05 * breath + 0.22 * rage, 0, 0);
        turn(mantleMid, 0.05 * Math.sin(p.age * pace - 0.8) + 0.10 * rage, 0, 0);
        turn(mantleTop, 0.07 * Math.sin(p.age * pace - 1.6) + 0.10 * rage, 0, 0);

        double blink = p.age % 130 < 7 ? Math.sin(p.age % 130 / 7 * Math.PI) : 0;
        for (int k = -1; k <= 1; k += 2) {
            String s = k > 0 ? "l" : "r";
            part("lid_top_" + s).y += (float) (-3.6 * rage + 2.6 * blink * (1 + rage) - 0.3 * breath);
            part("lid_low_" + s).y += (float) (2.4 * rage - 2.2 * blink * (1 + rage));
            turn(part("eye_" + s), 0, p.headYaw * 0.15, 0);
            double wave = Math.sin(p.age * (0.09 + 0.12 * rage)) * (0.16 + 0.10 * rage);
            turn(part("frill_" + s), 0, 0, k * (wave + 0.12 - 0.45 * rage));
            turn(part("frill_top_" + s), 0, 0, k * (Math.sin(p.age * (0.09 + 0.12 * rage) - 0.9) * 0.2 - 0.40 * rage));
            swell(part("siphon_" + s), 0.10 * Math.max(0, -breath));
        }
        double gape = 0.10 + 0.06 * Math.sin(p.age * 0.08) + rage * (0.32 + 0.14 * Math.sin(p.age * 0.5));
        turn(beakTop, -gape * 0.6, 0, 0);
        turn(beakLow, gape, 0, 0);

        for (int n = 0; n < 8; n++) {
            double own = p.age * (0.07 + 0.05 * rage) + n * 2.4;
            turn(part("stub_" + n), 0.12 * Math.sin(own) - 0.10 * rage, 0.12 * Math.sin(own * 0.7), 0);
            turn(part("stub_mid_" + n), 0.18 * Math.sin(own - 0.9) + 0.10 * rage, 0.14 * Math.sin(own * 0.7 - 0.8), 0);
            turn(part("stub_tip_" + n), 0.28 * Math.sin(own - 1.8) - 0.45 * rage, 0.2 * Math.sin(own * 0.7 - 1.6), 0);
        }
    }

    private static void swell(ModelPart part, double by) {
        part.xScale = (float) (1 + by);
        part.zScale = (float) (1 + by);
        part.yScale = (float) (1 - by * 0.4);
    }
}
