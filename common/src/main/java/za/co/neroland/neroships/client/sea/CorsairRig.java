package za.co.neroland.neroships.client.sea;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.client.model.geom.ModelPart;

import za.co.neroland.neroships.entity.Corsair;

/** A corsair walks with a sailor's roll, brings its cutlass up when it is after somebody, and hacks with it. */
final class CorsairRig extends SeaRig {

    private final Map<Corsair.Role, List<ModelPart>> clothes = new EnumMap<>(Corsair.Role.class);
    private final ModelPart body = part("body");
    private final ModelPart head = part("head");
    private final ModelPart armR = part("arm_r");
    private final ModelPart forearmR = part("forearm_r");
    private final ModelPart armL = part("arm_l");
    private final ModelPart forearmL = part("forearm_l");
    private final ModelPart grip = part("grip");
    private final ModelPart legR = part("leg_r");
    private final ModelPart shinR = part("shin_r");
    private final ModelPart legL = part("leg_l");
    private final ModelPart shinL = part("shin_l");
    private final ModelPart tails = part("tails");
    private final ModelPart knot = part("deckhand_knot");
    private final ModelPart plume = part("captain_plume_tip");

    CorsairRig(ModelPart root) {
        super(root, SeaModels.CORSAIR_PARTS);
        for (Corsair.Role role : Corsair.Role.values()) {
            String prefix = role.name().toLowerCase(Locale.ROOT) + "_";
            clothes.put(role, parts.entrySet().stream().filter(e -> e.getKey().startsWith(prefix))
                    .map(Map.Entry::getValue).toList());
        }
    }

    @Override
    void pose(SeaPose p) {
        clothes.forEach((role, own) -> own.forEach(part -> part.visible = role == p.role));
        double stride = Math.min(1, p.walkSpeed);
        double step = p.walkPos * 0.6662;
        double swing = Math.sin(step) * stride;
        double breath = Math.sin(p.age * 0.07);
        head.yRot = (float) p.headYaw;
        head.xRot = (float) p.headPitch;

        double swim = p.inWater ? 1 : 0;
        turn(legR, swing * 0.95, 0, 0.03);
        turn(legL, -swing * 0.95, 0, -0.03);
        shinR.xRot = (float) (Math.max(0, Math.cos(step)) * stride * 1.1 + swim * (0.3 + 0.3 * Math.sin(p.age * 0.35)));
        shinL.xRot = (float) (Math.max(0, -Math.cos(step)) * stride * 1.1 + swim * (0.3 - 0.3 * Math.sin(p.age * 0.35)));
        turn(body, stride * 0.10 + (p.roused ? 0.10 : 0), 0, Math.sin(step) * stride * 0.06);
        body.y += (float) (Math.abs(Math.cos(step)) * stride * -0.6 + breath * 0.12);
        head.xRot -= body.xRot;

        turn(armL, swing * 0.8 + breath * 0.03 - (p.roused ? 0.35 : 0), 0, -0.10 - (p.roused ? 0.35 : 0) - swim * 0.5);
        forearmL.xRot = (float) (-0.25 - stride * 0.35 - (p.roused ? 0.7 : 0));
        if (p.roused) {                                                    // point forward and up, elbow in
            turn(armR, -0.75 - swing * 0.15 + breath * 0.04, -0.15, 0.12);
            forearmR.xRot = -0.75F;
            grip.xRot = 0.75F;
        } else {                                                           // carried low, the blade clear of the leg
            turn(armR, -swing * 0.6 - breath * 0.03, 0, 0.12);
            forearmR.xRot = -0.35F;
            grip.xRot = 0.62F;
        }
        if (p.attack > 0) {
            // Up over the shoulder, down hard, and back to where it was.
            double up = Aim.ease(p.attack / 0.28) * (1 - Aim.ease((p.attack - 0.3) / 0.22));
            double down = Aim.ease((p.attack - 0.3) / 0.22) * (1 - Aim.ease((p.attack - 0.62) / 0.38));
            double hold = Math.max(up, down);
            armR.xRot = (float) (armR.xRot * (1 - hold) - 2.55 * up - 0.75 * down);
            armR.yRot += (float) (0.35 * up - 0.55 * down);
            forearmR.xRot = (float) (forearmR.xRot * (1 - hold) - 0.85 * up - 0.05 * down);
            grip.xRot = (float) (grip.xRot * (1 - hold) + 0.35 * up + 0.95 * down);
            turn(body, 0.22 * down - 0.10 * up, 0.30 * down - 0.25 * up, 0);
            turn(head, 0, -0.30 * down + 0.25 * up, 0);
        }
        double flap = stride * 0.45 + Math.sin(p.age * 0.12) * 0.03;
        tails.xRot += (float) (flap * 0.8 - body.xRot);
        turn(part("captain_skirt_l"), 0, 0, -stride * 0.18);
        turn(part("captain_skirt_r"), 0, 0, stride * 0.18);
        turn(knot, flap + Math.sin(p.age * 0.17) * 0.05, 0, Math.sin(step) * stride * 0.15);
        turn(plume, Math.sin(p.age * 0.13) * 0.08 + stride * 0.2 * Math.sin(step * 2), 0, 0);
    }
}
