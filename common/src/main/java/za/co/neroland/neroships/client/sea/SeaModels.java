package za.co.neroland.neroships.client.sea;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The meshes of the corsair and the sea monsters. {@code tools/gen_sea_art.py} writes everything between the two
 * markers, together with the sheets it is painted on; the {@code *Rig} classes move the parts by name.
 */
final class SeaModels {

    private SeaModels() {
    }

    private static void part(Map<String, PartDefinition> made, String name, String parent, CubeListBuilder cubes,
            PartPose pose) {
        made.put(name, made.get(parent).addOrReplaceChild(name, cubes, pose));
    }

    // gen:begin (tools/gen_sea_art.py writes this; do not edit)

    /** Part names of {@link #corsair()}, each followed by its parent's (empty: the root). */
    static final String[] CORSAIR_PARTS = {
            "body", "",
            "head", "body",
            "arm_r", "body",
            "forearm_r", "arm_r",
            "arm_l", "body",
            "forearm_l", "arm_l",
            "tails", "body",
            "grip", "forearm_r",
            "leg_r", "",
            "shin_r", "leg_r",
            "leg_l", "",
            "shin_l", "leg_l",
            "deckhand_head", "head",
            "deckhand_knot", "deckhand_head",
            "deckhand_body", "body",
            "deckhand_sash", "deckhand_body",
            "deckhand_arm_r", "arm_r",
            "deckhand_forearm_r", "forearm_r",
            "deckhand_leg_r", "leg_r",
            "deckhand_shin_r", "shin_r",
            "deckhand_arm_l", "arm_l",
            "deckhand_forearm_l", "forearm_l",
            "deckhand_leg_l", "leg_l",
            "deckhand_shin_l", "shin_l",
            "bosun_head", "head",
            "bosun_body", "body",
            "bosun_horn", "bosun_body",
            "bosun_arm_r", "arm_r",
            "bosun_forearm_r", "forearm_r",
            "bosun_leg_r", "leg_r",
            "bosun_shin_r", "shin_r",
            "bosun_arm_l", "arm_l",
            "bosun_forearm_l", "forearm_l",
            "bosun_leg_l", "leg_l",
            "bosun_shin_l", "shin_l",
            "captain_head", "head",
            "captain_hat", "captain_head",
            "captain_hat_l", "captain_hat",
            "captain_hat_r", "captain_hat",
            "captain_hat_back", "captain_hat",
            "captain_plume", "captain_hat",
            "captain_plume_tip", "captain_plume",
            "captain_body", "body",
            "captain_tail_l", "tails",
            "captain_tail_r", "tails",
            "captain_skirt_l", "body",
            "captain_skirt_r", "body",
            "captain_arm_r", "arm_r",
            "captain_forearm_r", "forearm_r",
            "captain_epaulette_r", "captain_arm_r",
            "captain_leg_r", "leg_r",
            "captain_shin_r", "shin_r",
            "captain_arm_l", "arm_l",
            "captain_forearm_l", "forearm_l",
            "captain_epaulette_l", "captain_arm_l",
            "captain_leg_l", "leg_l",
            "captain_shin_l", "shin_l",
            "deckhand_cutlass", "grip",
            "deckhand_cutlass_tip", "deckhand_cutlass",
            "bosun_cutlass", "grip",
            "bosun_cutlass_tip", "bosun_cutlass",
            "captain_cutlass", "grip",
            "captain_cutlass_tip", "captain_cutlass",
    };

    /** One of a pirate crew. The bones are shared; each role's own parts hang from them. */
    static LayerDefinition corsair() {
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> made = new HashMap<>();
        made.put("", mesh.getRoot());
        part(made, "body", "", CubeListBuilder.create(),
                PartPose.offset(0.0F, 13.0F, 0.0F));
        part(made, "head", "body", CubeListBuilder.create(),
                PartPose.offset(0.0F, -11.0F, 0.0F));
        part(made, "arm_r", "body", CubeListBuilder.create(),
                PartPose.offset(-5.0F, -9.5F, 0.0F));
        part(made, "forearm_r", "arm_r", CubeListBuilder.create(),
                PartPose.offset(0.0F, 5.0F, 0.0F));
        part(made, "arm_l", "body", CubeListBuilder.create(),
                PartPose.offset(5.0F, -9.5F, 0.0F));
        part(made, "forearm_l", "arm_l", CubeListBuilder.create(),
                PartPose.offset(0.0F, 5.0F, 0.0F));
        part(made, "tails", "body", CubeListBuilder.create(),
                PartPose.offset(0.0F, -1.0F, 2.0F));
        part(made, "grip", "forearm_r", CubeListBuilder.create(),
                PartPose.offset(0.0F, 5.5F, 0.0F));
        part(made, "leg_r", "", CubeListBuilder.create(),
                PartPose.offset(-2.1F, 13.0F, 0.0F));
        part(made, "shin_r", "leg_r", CubeListBuilder.create(),
                PartPose.offset(0.0F, 5.0F, 0.0F));
        part(made, "leg_l", "", CubeListBuilder.create(),
                PartPose.offset(2.1F, 13.0F, 0.0F));
        part(made, "shin_l", "leg_l", CubeListBuilder.create(),
                PartPose.offset(0.0F, 5.0F, 0.0F));
        part(made, "deckhand_head", "head", CubeListBuilder.create()
                .texOffs(86, 16).addBox(-3.5F, -8.0F, -3.5F, 7.0F, 8.0F, 7.0F)
                .texOffs(124, 117).addBox(-0.5F, -5.0F, -4.5F, 1.0F, 2.0F, 1.0F)
                .texOffs(48, 55).addBox(-3.5F, -8.4F, -3.5F, 7.0F, 3.0F, 7.0F,
                        new CubeDeformation(0.45F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "deckhand_knot", "deckhand_head", CubeListBuilder.create()
                .texOffs(96, 117).addBox(-0.5F, -1.0F, 0.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(118, 73).addBox(0.0F, 0.0F, 1.5F, 1.0F, 7.0F, 3.0F),
                PartPose.offsetAndRotation(3.4F, -6.5F, 2.5F,
                0.3142F, 0.0F, -0.2443F));
        part(made, "deckhand_body", "body", CubeListBuilder.create()
                .texOffs(54, 31).addBox(-3.5F, -11.0F, -2.0F, 7.0F, 9.0F, 4.0F)
                .texOffs(84, 92).addBox(-3.5F, -2.5F, -2.0F, 7.0F, 3.0F, 4.0F,
                        new CubeDeformation(0.35F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "deckhand_sash", "deckhand_body", CubeListBuilder.create()
                .texOffs(64, 100).addBox(-1.0F, 0.0F, -0.5F, 2.0F, 6.0F, 1.0F),
                PartPose.offsetAndRotation(2.6F, 0.0F, -2.3F,
                -0.1047F, 0.0F, -0.1396F));
        part(made, "deckhand_arm_r", "arm_r", CubeListBuilder.create()
                .texOffs(94, 73).addBox(-1.7F, -1.5F, -1.5F, 3.0F, 7.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "deckhand_forearm_r", "forearm_r", CubeListBuilder.create()
                .texOffs(12, 85).addBox(-1.7F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F)
                .texOffs(50, 107).addBox(-1.7F, 4.6F, -1.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "deckhand_leg_r", "leg_r", CubeListBuilder.create()
                .texOffs(76, 55).addBox(-1.75F, 0.0F, -1.75F, 4.0F, 6.0F, 4.0F,
                        new CubeDeformation(-0.1F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "deckhand_shin_r", "shin_r", CubeListBuilder.create()
                .texOffs(36, 76).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F)
                .texOffs(84, 99).addBox(-1.75F, 0.0F, -1.75F, 4.0F, 3.0F, 4.0F,
                        new CubeDeformation(0.05F))
                .texOffs(6, 118).addBox(-1.5F, 5.0F, -3.0F, 3.0F, 1.0F, 2.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "deckhand_arm_l", "arm_l", CubeListBuilder.create()
                .texOffs(106, 73).addBox(-1.3F, -1.5F, -1.5F, 3.0F, 7.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "deckhand_forearm_l", "forearm_l", CubeListBuilder.create()
                .texOffs(24, 85).addBox(-1.3F, 0.0F, -1.5F, 3.0F, 5.0F, 3.0F)
                .texOffs(50, 112).addBox(-1.3F, 4.6F, -1.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "deckhand_leg_l", "leg_l", CubeListBuilder.create()
                .texOffs(0, 56).addBox(-1.75F, 0.0F, -1.75F, 4.0F, 6.0F, 4.0F,
                        new CubeDeformation(-0.1F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "deckhand_shin_l", "shin_l", CubeListBuilder.create()
                .texOffs(48, 84).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F)
                .texOffs(100, 99).addBox(-1.75F, 0.0F, -1.75F, 4.0F, 3.0F, 4.0F,
                        new CubeDeformation(0.05F))
                .texOffs(16, 118).addBox(-1.5F, 5.0F, -3.0F, 3.0F, 1.0F, 2.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "bosun_head", "head", CubeListBuilder.create()
                .texOffs(56, 16).addBox(-4.0F, -8.0F, -3.5F, 8.0F, 8.0F, 7.0F)
                .texOffs(10, 113).addBox(-1.0F, -5.0F, -5.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(48, 75).addBox(-4.0F, -3.0F, -4.2F, 8.0F, 6.0F, 3.0F)
                .texOffs(46, 44).addBox(-4.0F, -8.8F, -3.5F, 8.0F, 4.0F, 7.0F,
                        new CubeDeformation(0.5F))
                .texOffs(106, 92).addBox(-3.0F, -10.5F, -2.5F, 6.0F, 2.0F, 5.0F)
                .texOffs(104, 117).addBox(-1.0F, -12.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "bosun_body", "body", CubeListBuilder.create()
                .texOffs(56, 0).addBox(-4.5F, -11.0F, -2.5F, 9.0F, 11.0F, 5.0F,
                        new CubeDeformation(0.1F))
                .texOffs(0, 100).addBox(-5.0F, -11.4F, -2.5F, 3.0F, 2.0F, 5.0F,
                        new CubeDeformation(0.15F))
                .texOffs(16, 100).addBox(2.0F, -11.4F, -2.5F, 3.0F, 2.0F, 5.0F,
                        new CubeDeformation(0.15F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "bosun_horn", "bosun_body", CubeListBuilder.create()
                .texOffs(116, 99).addBox(0.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(26, 118).addBox(-0.0F, -1.0F, -1.0F, 2.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(4.6F, 0.0F, 0.5F,
                0.4189F, 0.0F, 0.0F));
        part(made, "bosun_arm_r", "arm_r", CubeListBuilder.create()
                .texOffs(0, 45).addBox(-2.2F, -1.5F, -2.0F, 4.0F, 7.0F, 4.0F,
                        new CubeDeformation(0.1F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "bosun_forearm_r", "forearm_r", CubeListBuilder.create()
                .texOffs(20, 76).addBox(-2.2F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F,
                        new CubeDeformation(-0.15F))
                .texOffs(62, 112).addBox(-1.7F, 4.6F, -1.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "bosun_leg_r", "leg_r", CubeListBuilder.create()
                .texOffs(16, 56).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F,
                        new CubeDeformation(0.1F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "bosun_shin_r", "shin_r", CubeListBuilder.create()
                .texOffs(92, 63).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F,
                        new CubeDeformation(0.15F))
                .texOffs(48, 117).addBox(-2.0F, 4.0F, -3.4F, 4.0F, 2.0F, 2.0F,
                        new CubeDeformation(0.15F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "bosun_arm_l", "arm_l", CubeListBuilder.create()
                .texOffs(16, 45).addBox(-1.8F, -1.5F, -2.0F, 4.0F, 7.0F, 4.0F,
                        new CubeDeformation(0.1F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "bosun_forearm_l", "forearm_l", CubeListBuilder.create()
                .texOffs(70, 83).addBox(-1.8F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F,
                        new CubeDeformation(-0.15F))
                .texOffs(74, 112).addBox(-1.3F, 4.6F, -1.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "bosun_leg_l", "leg_l", CubeListBuilder.create()
                .texOffs(108, 63).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F,
                        new CubeDeformation(0.1F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "bosun_shin_l", "shin_l", CubeListBuilder.create()
                .texOffs(48, 65).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F,
                        new CubeDeformation(0.15F))
                .texOffs(60, 117).addBox(-2.0F, 4.0F, -3.4F, 4.0F, 2.0F, 2.0F,
                        new CubeDeformation(0.15F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "captain_head", "head", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-3.5F, -8.0F, -3.5F, 7.0F, 8.0F, 7.0F)
                .texOffs(122, 112).addBox(-0.5F, -5.0F, -4.7F, 1.0F, 3.0F, 2.0F)
                .texOffs(0, 113).addBox(-1.5F, -1.0F, -4.2F, 3.0F, 3.0F, 2.0F)
                .texOffs(14, 121).addBox(-0.5F, 2.0F, -4.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(0, 76).addBox(-3.5F, -4.0F, 1.5F, 7.0F, 6.0F, 3.0F,
                        new CubeDeformation(0.15F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "captain_hat", "captain_head", CubeListBuilder.create()
                .texOffs(76, 44).addBox(-3.5F, -4.0F, -3.5F, 7.0F, 4.0F, 7.0F,
                        new CubeDeformation(0.3F))
                .texOffs(0, 33).addBox(-6.0F, -1.0F, -5.5F, 12.0F, 1.0F, 11.0F),
                PartPose.offsetAndRotation(0.0F, -7.0F, 0.0F,
                -0.0873F, 0.0F, 0.0F));
        part(made, "captain_hat_l", "captain_hat", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-0.5F, -5.0F, -7.0F, 1.0F, 5.0F, 13.0F),
                PartPose.offsetAndRotation(5.6F, -0.5F, 0.5F,
                0.0F, 0.4189F, 0.2443F));
        part(made, "captain_hat_r", "captain_hat", CubeListBuilder.create()
                .texOffs(28, 0).addBox(-0.5F, -5.0F, -7.0F, 1.0F, 5.0F, 13.0F),
                PartPose.offsetAndRotation(-5.6F, -0.5F, 0.5F,
                0.0F, -0.4189F, -0.2443F));
        part(made, "captain_hat_back", "captain_hat", CubeListBuilder.create()
                .texOffs(70, 106).addBox(-6.0F, -5.0F, -0.5F, 12.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -0.5F, 5.4F,
                -0.2443F, 0.0F, 0.0F));
        part(made, "captain_plume", "captain_hat", CubeListBuilder.create()
                .texOffs(80, 73).addBox(-0.5F, -4.0F, 0.0F, 1.0F, 4.0F, 6.0F),
                PartPose.offsetAndRotation(4.8F, -4.0F, 1.0F,
                0.4189F, 0.1745F, 0.1396F));
        part(made, "captain_plume_tip", "captain_plume", CubeListBuilder.create()
                .texOffs(36, 85).addBox(-0.5F, -2.0F, 0.0F, 1.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -1.5F, 5.5F,
                -0.6632F, 0.0F, 0.0F));
        part(made, "captain_body", "body", CubeListBuilder.create()
                .texOffs(84, 0).addBox(-4.0F, -11.0F, -2.5F, 8.0F, 11.0F, 5.0F,
                        new CubeDeformation(0.2F))
                .texOffs(86, 112).addBox(-2.0F, -11.6F, -3.2F, 4.0F, 3.0F, 2.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "captain_tail_l", "tails", CubeListBuilder.create()
                .texOffs(118, 28).addBox(-2.0F, 0.0F, -0.5F, 4.0F, 11.0F, 1.0F),
                PartPose.offsetAndRotation(2.2F, 0.6F, 0.4F,
                0.0698F, -0.0873F, 0.0F));
        part(made, "captain_tail_r", "tails", CubeListBuilder.create()
                .texOffs(118, 40).addBox(-2.0F, 0.0F, -0.5F, 4.0F, 11.0F, 1.0F),
                PartPose.offsetAndRotation(-2.2F, 0.6F, 0.4F,
                0.0698F, 0.0873F, 0.0F));
        part(made, "captain_skirt_l", "body", CubeListBuilder.create()
                .texOffs(114, 0).addBox(-0.5F, 0.0F, -2.4F, 1.0F, 9.0F, 5.0F),
                PartPose.offsetAndRotation(4.1F, 0.0F, 0.0F,
                0.0F, 0.0F, -0.1222F));
        part(made, "captain_skirt_r", "body", CubeListBuilder.create()
                .texOffs(114, 14).addBox(-0.5F, 0.0F, -2.4F, 1.0F, 9.0F, 5.0F),
                PartPose.offsetAndRotation(-4.1F, 0.0F, 0.0F,
                0.0F, 0.0F, 0.1222F));
        part(made, "captain_arm_r", "arm_r", CubeListBuilder.create()
                .texOffs(104, 52).addBox(-2.2F, -1.5F, -2.0F, 4.0F, 7.0F, 4.0F,
                        new CubeDeformation(0.05F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "captain_forearm_r", "forearm_r", CubeListBuilder.create()
                .texOffs(86, 83).addBox(-2.2F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F,
                        new CubeDeformation(-0.15F))
                .texOffs(98, 112).addBox(-1.7F, 4.6F, -1.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "captain_epaulette_r", "captain_arm_r", CubeListBuilder.create()
                .texOffs(12, 93).addBox(-2.9F, -0.6F, -2.5F, 5.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F,
                0.0F, 0.0F, -0.1396F));
        part(made, "captain_leg_r", "leg_r", CubeListBuilder.create()
                .texOffs(64, 65).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "captain_shin_r", "shin_r", CubeListBuilder.create()
                .texOffs(0, 66).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F,
                        new CubeDeformation(0.1F))
                .texOffs(32, 100).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 3.0F, 4.0F,
                        new CubeDeformation(0.45F))
                .texOffs(72, 117).addBox(-2.0F, 4.0F, -3.6F, 4.0F, 2.0F, 2.0F,
                        new CubeDeformation(0.1F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "captain_arm_l", "arm_l", CubeListBuilder.create()
                .texOffs(32, 55).addBox(-1.8F, -1.5F, -2.0F, 4.0F, 7.0F, 4.0F,
                        new CubeDeformation(0.05F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "captain_forearm_l", "forearm_l", CubeListBuilder.create()
                .texOffs(102, 83).addBox(-1.8F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F,
                        new CubeDeformation(-0.15F))
                .texOffs(110, 112).addBox(-1.3F, 4.6F, -1.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "captain_epaulette_l", "captain_arm_l", CubeListBuilder.create()
                .texOffs(32, 93).addBox(-2.1F, -0.6F, -2.5F, 5.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F,
                0.0F, 0.0F, 0.1396F));
        part(made, "captain_leg_l", "leg_l", CubeListBuilder.create()
                .texOffs(16, 66).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "captain_shin_l", "shin_l", CubeListBuilder.create()
                .texOffs(32, 66).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F,
                        new CubeDeformation(0.1F))
                .texOffs(48, 100).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 3.0F, 4.0F,
                        new CubeDeformation(0.45F))
                .texOffs(84, 117).addBox(-2.0F, 4.0F, -3.6F, 4.0F, 2.0F, 2.0F,
                        new CubeDeformation(0.1F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "deckhand_cutlass", "grip", CubeListBuilder.create()
                .texOffs(14, 107).addBox(-0.5F, -0.5F, -2.0F, 1.0F, 1.0F, 5.0F)
                .texOffs(124, 120).addBox(-0.5F, -1.0F, 3.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(18, 113).addBox(-1.5F, -1.5F, -3.0F, 3.0F, 4.0F, 1.0F)
                .texOffs(96, 106).addBox(-1.0F, 1.6F, -2.4F, 2.0F, 1.0F, 5.0F)
                .texOffs(76, 31).addBox(-0.5F, -1.5F, -13.0F, 1.0F, 3.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "deckhand_cutlass_tip", "deckhand_cutlass", CubeListBuilder.create()
                .texOffs(60, 92).addBox(-0.5F, -3.0F, -4.0F, 1.0F, 3.0F, 5.0F,
                        new CubeDeformation(-0.02F))
                .texOffs(112, 117).addBox(-0.5F, -3.0F, -6.0F, 1.0F, 2.0F, 2.0F)
                .texOffs(34, 118).addBox(-0.5F, -3.0F, -8.0F, 1.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 1.5F, -13.0F,
                -0.2793F, 0.0F, 0.0F));
        part(made, "bosun_cutlass", "grip", CubeListBuilder.create()
                .texOffs(26, 107).addBox(-0.5F, -0.5F, -2.0F, 1.0F, 1.0F, 5.0F)
                .texOffs(6, 121).addBox(-0.5F, -1.0F, 3.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(26, 113).addBox(-1.5F, -1.5F, -3.0F, 3.0F, 4.0F, 1.0F)
                .texOffs(110, 106).addBox(-1.0F, 1.6F, -2.4F, 2.0F, 1.0F, 5.0F)
                .texOffs(98, 31).addBox(-0.5F, -1.5F, -12.0F, 1.0F, 4.0F, 9.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "bosun_cutlass_tip", "bosun_cutlass", CubeListBuilder.create()
                .texOffs(0, 85).addBox(-0.5F, -4.0F, -4.0F, 1.0F, 4.0F, 5.0F,
                        new CubeDeformation(-0.02F))
                .texOffs(42, 113).addBox(-0.5F, -4.0F, -6.0F, 1.0F, 3.0F, 2.0F)
                .texOffs(118, 117).addBox(-0.5F, -4.0F, -8.0F, 1.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 2.5F, -12.0F,
                -0.2793F, 0.0F, 0.0F));
        part(made, "captain_cutlass", "grip", CubeListBuilder.create()
                .texOffs(38, 107).addBox(-0.5F, -0.5F, -2.0F, 1.0F, 1.0F, 5.0F)
                .texOffs(10, 121).addBox(-0.5F, -1.0F, 3.0F, 1.0F, 2.0F, 1.0F)
                .texOffs(34, 113).addBox(-1.5F, -1.5F, -3.0F, 3.0F, 4.0F, 1.0F)
                .texOffs(0, 107).addBox(-1.0F, 1.6F, -2.4F, 2.0F, 1.0F, 5.0F)
                .texOffs(28, 18).addBox(-0.5F, -1.5F, -15.0F, 1.0F, 3.0F, 12.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "captain_cutlass_tip", "captain_cutlass", CubeListBuilder.create()
                .texOffs(72, 92).addBox(-0.5F, -3.0F, -4.0F, 1.0F, 3.0F, 5.0F,
                        new CubeDeformation(-0.02F))
                .texOffs(0, 118).addBox(-0.5F, -3.0F, -6.0F, 1.0F, 2.0F, 2.0F)
                .texOffs(40, 118).addBox(-0.5F, -3.0F, -8.0F, 1.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 1.5F, -15.0F,
                -0.2793F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** Part names of {@link #razorfin()}, each followed by its parent's (empty: the root). */
    static final String[] RAZORFIN_PARTS = {
            "body", "",
            "head", "body",
            "jaw", "head",
            "razor", "body",
            "fin_l", "body",
            "fin_r", "body",
            "rear", "body",
            "vent_l", "rear",
            "vent_r", "rear",
            "tail", "rear",
            "fluke", "tail",
            "fluke_up", "fluke",
            "fluke_down", "fluke",
    };

    /** A pack hunter with a notched bone blade for a back fin. */
    static LayerDefinition razorfin() {
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> made = new HashMap<>();
        made.put("", mesh.getRoot());
        part(made, "body", "", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-4.0F, -3.5F, -7.0F, 8.0F, 7.0F, 13.0F)
                .texOffs(0, 0).addBox(-3.0F, -4.5F, -6.0F, 6.0F, 9.0F, 12.0F)
                .texOffs(0, 34).addBox(-1.0F, -5.3F, -6.0F, 2.0F, 1.0F, 11.0F),
                PartPose.offset(0.0F, 15.0F, -2.0F));
        part(made, "head", "body", CubeListBuilder.create()
                .texOffs(36, 20).addBox(-3.5F, -3.5F, -7.0F, 7.0F, 6.0F, 8.0F)
                .texOffs(54, 53).addBox(-2.5F, -4.2F, -5.0F, 5.0F, 1.0F, 6.0F)
                .texOffs(66, 44).addBox(-2.5F, -3.0F, -12.0F, 5.0F, 4.0F, 5.0F)
                .texOffs(48, 60).addBox(-1.5F, -2.5F, -16.0F, 3.0F, 2.0F, 4.0F)
                .texOffs(28, 65).addBox(-0.5F, -2.2F, -19.0F, 1.0F, 1.0F, 3.0F)
                .texOffs(32, 46).addBox(-2.4F, 0.9F, -11.6F, 5.0F, 2.0F, 6.0F)
                .texOffs(100, 60).addBox(3.0F, -2.4F, -5.4F, 1.0F, 2.0F, 3.0F,
                        new CubeDeformation(0.1F))
                .texOffs(20, 61).addBox(-4.0F, -2.4F, -5.4F, 1.0F, 2.0F, 3.0F,
                        new CubeDeformation(0.1F))
                .texOffs(62, 60).addBox(2.6F, -3.6F, -6.0F, 2.0F, 1.0F, 5.0F)
                .texOffs(76, 60).addBox(-4.6F, -3.6F, -6.0F, 2.0F, 1.0F, 5.0F),
                PartPose.offset(0.0F, 0.0F, -7.0F));
        part(made, "jaw", "head", CubeListBuilder.create()
                .texOffs(66, 32).addBox(-2.5F, 0.0F, -9.0F, 5.0F, 2.0F, 10.0F)
                .texOffs(36, 65).addBox(-1.5F, 0.2F, -11.0F, 3.0F, 1.0F, 2.0F)
                .texOffs(86, 52).addBox(-2.4F, -1.6F, -9.4F, 5.0F, 2.0F, 6.0F)
                .texOffs(96, 43).addBox(-1.5F, -0.2F, -8.0F, 3.0F, 1.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, 2.2F, -2.0F,
                0.1047F, 0.0F, 0.0F));
        part(made, "razor", "body", CubeListBuilder.create()
                .texOffs(106, 0).addBox(-0.5F, -4.0F, -1.0F, 1.0F, 5.0F, 10.0F)
                .texOffs(48, 34).addBox(-0.5F, -8.0F, 2.0F, 1.0F, 4.0F, 8.0F)
                .texOffs(18, 46).addBox(-0.5F, -11.0F, 5.0F, 1.0F, 3.0F, 6.0F)
                .texOffs(90, 60).addBox(-0.5F, -13.0F, 8.0F, 1.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, -4.6F, -3.0F));
        part(made, "fin_l", "body", CubeListBuilder.create()
                .texOffs(108, 52).addBox(0.0F, 0.0F, -2.0F, 5.0F, 1.0F, 5.0F)
                .texOffs(0, 55).addBox(5.0F, 0.0F, -1.0F, 7.0F, 1.0F, 5.0F),
                PartPose.offsetAndRotation(3.6F, 1.5F, -3.0F,
                0.0F, -0.4887F, 0.4189F));
        part(made, "fin_r", "body", CubeListBuilder.create()
                .texOffs(108, 58).addBox(-5.0F, 0.0F, -2.0F, 5.0F, 1.0F, 5.0F)
                .texOffs(24, 55).addBox(-12.0F, 0.0F, -1.0F, 7.0F, 1.0F, 5.0F),
                PartPose.offsetAndRotation(-3.6F, 1.5F, -3.0F,
                0.0F, 0.4887F, -0.4189F));
        part(made, "rear", "body", CubeListBuilder.create()
                .texOffs(0, 21).addBox(-3.0F, -2.5F, -0.5F, 6.0F, 5.0F, 8.0F)
                .texOffs(78, 18).addBox(-2.0F, -3.5F, -0.5F, 4.0F, 7.0F, 7.0F),
                PartPose.offset(0.0F, 0.0F, 6.0F));
        part(made, "vent_l", "rear", CubeListBuilder.create()
                .texOffs(28, 61).addBox(0.0F, 0.0F, -1.0F, 5.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(2.0F, 2.4F, 2.0F,
                0.0F, -0.4189F, 0.8378F));
        part(made, "vent_r", "rear", CubeListBuilder.create()
                .texOffs(108, 64).addBox(-5.0F, 0.0F, -1.0F, 5.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(-2.0F, 2.4F, 2.0F,
                0.0F, 0.4189F, -0.8378F));
        part(made, "tail", "rear", CubeListBuilder.create()
                .texOffs(26, 34).addBox(-1.5F, -2.0F, -0.5F, 3.0F, 4.0F, 8.0F)
                .texOffs(0, 61).addBox(-0.5F, -4.0F, 1.0F, 1.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 0.0F, 7.0F));
        part(made, "fluke", "tail", CubeListBuilder.create()
                .texOffs(10, 61).addBox(-1.0F, -1.5F, 0.0F, 2.0F, 3.0F, 3.0F),
                PartPose.offset(0.0F, 0.0F, 6.5F));
        part(made, "fluke_up", "fluke", CubeListBuilder.create()
                .texOffs(78, 0).addBox(-0.5F, -2.0F, 0.0F, 1.0F, 5.0F, 13.0F)
                .texOffs(100, 30).addBox(-0.5F, -3.0F, 0.0F, 1.0F, 1.0F, 12.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, 0.5F,
                0.6632F, 0.0F, 0.0F));
        part(made, "fluke_down", "fluke", CubeListBuilder.create()
                .texOffs(106, 15).addBox(-0.5F, -3.0F, 0.0F, 1.0F, 5.0F, 10.0F)
                .texOffs(0, 46).addBox(-0.5F, 2.0F, 0.0F, 1.0F, 1.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, 1.0F, 0.5F,
                -0.6632F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** Part names of {@link #grasper()}, each followed by its parent's (empty: the root). */
    static final String[] GRASPER_PARTS = {
            "body", "",
            "mantle", "body",
            "mantle_mid", "mantle",
            "mantle_top", "mantle_mid",
            "plate_0", "body",
            "plate_1", "mantle",
            "plate_2", "mantle_mid",
            "plate_3", "mantle_top",
            "barnacles_a", "mantle",
            "barnacles_b", "body",
            "beak_top", "body",
            "beak_low", "body",
            "socket_l", "body",
            "eye_l", "socket_l",
            "lid_top_l", "socket_l",
            "lid_low_l", "socket_l",
            "frill_l", "mantle",
            "frill_top_l", "mantle_mid",
            "siphon_l", "body",
            "socket_r", "body",
            "eye_r", "socket_r",
            "lid_top_r", "socket_r",
            "lid_low_r", "socket_r",
            "frill_r", "mantle",
            "frill_top_r", "mantle_mid",
            "siphon_r", "body",
            "stub_0", "body",
            "stub_mid_0", "stub_0",
            "stub_tip_0", "stub_mid_0",
            "stub_1", "body",
            "stub_mid_1", "stub_1",
            "stub_tip_1", "stub_mid_1",
            "stub_2", "body",
            "stub_mid_2", "stub_2",
            "stub_tip_2", "stub_mid_2",
            "stub_3", "body",
            "stub_mid_3", "stub_3",
            "stub_tip_3", "stub_mid_3",
            "stub_4", "body",
            "stub_mid_4", "stub_4",
            "stub_tip_4", "stub_mid_4",
            "stub_5", "body",
            "stub_mid_5", "stub_5",
            "stub_tip_5", "stub_mid_5",
            "stub_6", "body",
            "stub_mid_6", "stub_6",
            "stub_tip_6", "stub_mid_6",
            "stub_7", "body",
            "stub_mid_7", "stub_7",
            "stub_tip_7", "stub_mid_7",
    };

    /** The Grasper's head and mantle, its eyes half shut until it is angry. */
    static LayerDefinition grasper() {
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> made = new HashMap<>();
        made.put("", mesh.getRoot());
        part(made, "body", "", CubeListBuilder.create()
                .texOffs(116, 0).addBox(-15.0F, -9.0F, -14.0F, 30.0F, 18.0F, 28.0F)
                .texOffs(0, 0).addBox(-12.0F, -10.0F, -17.0F, 24.0F, 16.0F, 34.0F)
                .texOffs(342, 40).addBox(-17.0F, -6.0F, -11.0F, 34.0F, 14.0F, 22.0F)
                .texOffs(186, 115).addBox(-11.0F, -12.5F, -17.5F, 22.0F, 5.0F, 8.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        part(made, "mantle", "body", CubeListBuilder.create()
                .texOffs(342, 0).addBox(-16.0F, -13.0F, -12.0F, 32.0F, 15.0F, 25.0F)
                .texOffs(232, 0).addBox(-13.0F, -15.0F, -14.0F, 26.0F, 16.0F, 29.0F),
                PartPose.offsetAndRotation(0.0F, -7.0F, 5.0F,
                -0.3491F, 0.0F, 0.0F));
        part(made, "mantle_mid", "mantle", CubeListBuilder.create()
                .texOffs(116, 46).addBox(-12.0F, -8.0F, -10.0F, 24.0F, 9.0F, 20.0F)
                .texOffs(232, 45).addBox(-9.0F, -9.0F, -11.0F, 18.0F, 10.0F, 22.0F),
                PartPose.offsetAndRotation(0.0F, -13.0F, 1.0F,
                -0.2269F, 0.0F, 0.0F));
        part(made, "mantle_top", "mantle_mid", CubeListBuilder.create()
                .texOffs(312, 76).addBox(-7.0F, -6.0F, -6.0F, 14.0F, 7.0F, 13.0F)
                .texOffs(246, 115).addBox(-4.0F, -10.0F, -3.0F, 8.0F, 5.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, -8.0F, 1.0F,
                -0.2443F, 0.0F, 0.0F));
        part(made, "plate_0", "body", CubeListBuilder.create()
                .texOffs(494, 124).addBox(-2.0F, -4.0F, -2.0F, 4.0F, 5.0F, 5.0F)
                .texOffs(262, 128).addBox(-1.0F, -7.0F, 0.0F, 2.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -12.0F, -13.0F,
                -0.4189F, 0.0F, 0.0F));
        part(made, "plate_1", "mantle", CubeListBuilder.create()
                .texOffs(86, 113).addBox(-2.5F, -5.0F, -3.0F, 5.0F, 6.0F, 6.0F)
                .texOffs(204, 128).addBox(-1.5F, -9.0F, -1.0F, 3.0F, 4.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -7.0F, -14.0F,
                -1.0821F, 0.0F, 0.0F));
        part(made, "plate_2", "mantle_mid", CubeListBuilder.create()
                .texOffs(386, 114).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 6.0F, 5.0F)
                .texOffs(272, 128).addBox(-1.0F, -8.0F, 0.0F, 2.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -4.0F, -11.0F,
                -0.9774F, 0.0F, 0.0F));
        part(made, "plate_3", "mantle_top", CubeListBuilder.create()
                .texOffs(174, 128).addBox(-1.5F, -4.0F, -2.0F, 3.0F, 5.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -4.0F, -6.0F,
                -0.8727F, 0.0F, 0.0F));
        part(made, "barnacles_a", "mantle", CubeListBuilder.create()
                .texOffs(226, 128).addBox(-1.5F, -2.0F, -2.0F, 3.0F, 3.0F, 3.0F)
                .texOffs(366, 128).addBox(-1.0F, 1.0F, 2.0F, 2.0F, 2.0F, 2.0F)
                .texOffs(374, 128).addBox(-1.2F, -4.0F, 1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(-15.5F, -8.0F, 2.0F));
        part(made, "barnacles_b", "body", CubeListBuilder.create()
                .texOffs(238, 128).addBox(0.0F, -2.0F, -1.0F, 3.0F, 3.0F, 3.0F)
                .texOffs(250, 128).addBox(1.0F, 1.0F, 2.0F, 3.0F, 3.0F, 3.0F)
                .texOffs(0, 129).addBox(1.5F, 0.0F, -4.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(14.0F, -8.0F, 8.0F));
        part(made, "beak_top", "body", CubeListBuilder.create()
                .texOffs(278, 115).addBox(-4.0F, -3.0F, -7.0F, 8.0F, 5.0F, 8.0F)
                .texOffs(188, 128).addBox(-2.5F, -2.0F, -10.0F, 5.0F, 5.0F, 3.0F)
                .texOffs(218, 128).addBox(-1.0F, 1.0F, -11.0F, 2.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 4.0F, -15.0F,
                0.2443F, 0.0F, 0.0F));
        part(made, "beak_low", "body", CubeListBuilder.create()
                .texOffs(86, 126).addBox(-3.0F, -1.0F, -7.0F, 6.0F, 3.0F, 8.0F)
                .texOffs(282, 128).addBox(-2.0F, -2.0F, -9.0F, 4.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 7.0F, -14.0F,
                -0.1047F, 0.0F, 0.0F));
        part(made, "socket_l", "body", CubeListBuilder.create()
                .texOffs(456, 0).addBox(-2.0F, -6.0F, -6.0F, 5.0F, 12.0F, 12.0F),
                PartPose.offsetAndRotation(13.5F, -4.0F, -11.0F,
                0.0F, 0.6283F, 0.0F));
        part(made, "eye_l", "socket_l", CubeListBuilder.create()
                .texOffs(472, 94).addBox(-1.0F, -4.0F, -4.0F, 3.0F, 8.0F, 8.0F),
                PartPose.offset(3.0F, 0.0F, 0.0F));
        part(made, "lid_top_l", "socket_l", CubeListBuilder.create()
                .texOffs(326, 96).addBox(-1.5F, -1.5F, -5.0F, 3.0F, 5.0F, 10.0F,
                        new CubeDeformation(0.35F)),
                PartPose.offset(3.6F, -4.0F, 0.0F));
        part(made, "lid_low_l", "socket_l", CubeListBuilder.create()
                .texOffs(468, 124).addBox(-1.5F, -2.0F, -5.0F, 3.0F, 3.0F, 10.0F,
                        new CubeDeformation(0.3F)),
                PartPose.offset(3.6F, 4.0F, 0.0F));
        part(made, "frill_l", "mantle", CubeListBuilder.create()
                .texOffs(366, 76).addBox(0.0F, 0.0F, -8.0F, 14.0F, 1.0F, 18.0F),
                PartPose.offsetAndRotation(15.5F, -11.0F, 2.0F,
                0.0F, 0.0F, 0.3142F));
        part(made, "frill_top_l", "mantle_mid", CubeListBuilder.create()
                .texOffs(110, 98).addBox(0.0F, 0.0F, -6.0F, 10.0F, 1.0F, 13.0F),
                PartPose.offsetAndRotation(11.5F, -6.0F, 2.0F,
                0.0F, 0.0F, 0.1047F));
        part(made, "siphon_l", "body", CubeListBuilder.create()
                .texOffs(30, 115).addBox(-3.0F, -3.0F, 0.0F, 6.0F, 6.0F, 8.0F)
                .texOffs(294, 128).addBox(-2.0F, -2.0F, 7.6F, 4.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(14.0F, 2.0F, 10.0F,
                0.0F, 0.6981F, 0.0F));
        part(made, "socket_r", "body", CubeListBuilder.create()
                .texOffs(456, 24).addBox(-3.0F, -6.0F, -6.0F, 5.0F, 12.0F, 12.0F),
                PartPose.offsetAndRotation(-13.5F, -4.0F, -11.0F,
                0.0F, -0.6283F, 0.0F));
        part(made, "eye_r", "socket_r", CubeListBuilder.create()
                .texOffs(408, 95).addBox(-2.0F, -4.0F, -4.0F, 3.0F, 8.0F, 8.0F),
                PartPose.offset(-3.0F, 0.0F, 0.0F));
        part(made, "lid_top_r", "socket_r", CubeListBuilder.create()
                .texOffs(84, 98).addBox(-1.5F, -1.5F, -5.0F, 3.0F, 5.0F, 10.0F,
                        new CubeDeformation(0.35F)),
                PartPose.offset(-3.6F, -4.0F, 0.0F));
        part(made, "lid_low_r", "socket_r", CubeListBuilder.create()
                .texOffs(310, 125).addBox(-1.5F, -2.0F, -5.0F, 3.0F, 3.0F, 10.0F,
                        new CubeDeformation(0.3F)),
                PartPose.offset(-3.6F, 4.0F, 0.0F));
        part(made, "frill_r", "mantle", CubeListBuilder.create()
                .texOffs(200, 77).addBox(-14.0F, 0.0F, -8.0F, 14.0F, 1.0F, 18.0F),
                PartPose.offsetAndRotation(-15.5F, -11.0F, 2.0F,
                0.0F, 0.0F, -0.3142F));
        part(made, "frill_top_r", "mantle_mid", CubeListBuilder.create()
                .texOffs(110, 112).addBox(-10.0F, 0.0F, -6.0F, 10.0F, 1.0F, 13.0F),
                PartPose.offsetAndRotation(-11.5F, -6.0F, 2.0F,
                0.0F, 0.0F, -0.1047F));
        part(made, "siphon_r", "body", CubeListBuilder.create()
                .texOffs(58, 115).addBox(-3.0F, -3.0F, 0.0F, 6.0F, 6.0F, 8.0F)
                .texOffs(356, 128).addBox(-2.0F, -2.0F, 7.6F, 4.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(-14.0F, 2.0F, 10.0F,
                0.0F, -0.6981F, 0.0F));
        part(made, "stub_0", "body", CubeListBuilder.create()
                .texOffs(454, 48).addBox(-5.0F, -4.0F, -12.0F, 10.0F, 8.0F, 15.0F),
                PartPose.offsetAndRotation(4.975F, 8.0F, -11.087F,
                0.1396F, -0.3927F, 0.0F));
        part(made, "stub_mid_0", "stub_0", CubeListBuilder.create()
                .texOffs(264, 77).addBox(-4.0F, -3.0F, -11.0F, 8.0F, 6.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, -11.0F,
                0.2094F, 0.0F, 0.0F));
        part(made, "stub_tip_0", "stub_mid_0", CubeListBuilder.create()
                .texOffs(156, 98).addBox(-2.5F, -2.0F, -9.0F, 5.0F, 4.0F, 10.0F)
                .texOffs(336, 125).addBox(-1.5F, -1.5F, -15.0F, 3.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 0.3F, -10.0F,
                -0.4189F, 0.0F, 0.0F));
        part(made, "stub_1", "body", CubeListBuilder.create()
                .texOffs(0, 50).addBox(-5.0F, -4.0F, -12.0F, 10.0F, 8.0F, 15.0F),
                PartPose.offsetAndRotation(12.01F, 8.0F, -4.592F,
                0.1396F, -1.1781F, 0.0F));
        part(made, "stub_mid_1", "stub_1", CubeListBuilder.create()
                .texOffs(430, 94).addBox(-4.0F, -3.0F, -11.0F, 8.0F, 6.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, -11.0F,
                0.2094F, 0.0F, 0.0F));
        part(made, "stub_tip_1", "stub_mid_1", CubeListBuilder.create()
                .texOffs(472, 110).addBox(-2.5F, -2.0F, -9.0F, 5.0F, 4.0F, 10.0F)
                .texOffs(386, 125).addBox(-1.5F, -1.5F, -15.0F, 3.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 0.3F, -10.0F,
                -0.4189F, 0.0F, 0.0F));
        part(made, "stub_2", "body", CubeListBuilder.create()
                .texOffs(50, 50).addBox(-5.0F, -4.0F, -12.0F, 10.0F, 8.0F, 15.0F),
                PartPose.offsetAndRotation(12.01F, 8.0F, 4.592F,
                0.1396F, -1.9635F, 0.0F));
        part(made, "stub_mid_2", "stub_2", CubeListBuilder.create()
                .texOffs(366, 95).addBox(-4.0F, -3.0F, -11.0F, 8.0F, 6.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, -11.0F,
                0.2094F, 0.0F, 0.0F));
        part(made, "stub_tip_2", "stub_mid_2", CubeListBuilder.create()
                .texOffs(326, 111).addBox(-2.5F, -2.0F, -9.0F, 5.0F, 4.0F, 10.0F)
                .texOffs(114, 126).addBox(-1.5F, -1.5F, -15.0F, 3.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 0.3F, -10.0F,
                -0.4189F, 0.0F, 0.0F));
        part(made, "stub_3", "body", CubeListBuilder.create()
                .texOffs(454, 71).addBox(-5.0F, -4.0F, -12.0F, 10.0F, 8.0F, 15.0F),
                PartPose.offsetAndRotation(4.975F, 8.0F, 11.087F,
                0.1396F, -2.7489F, 0.0F));
        part(made, "stub_mid_3", "stub_3", CubeListBuilder.create()
                .texOffs(0, 96).addBox(-4.0F, -3.0F, -11.0F, 8.0F, 6.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, -11.0F,
                0.2094F, 0.0F, 0.0F));
        part(made, "stub_tip_3", "stub_mid_3", CubeListBuilder.create()
                .texOffs(156, 112).addBox(-2.5F, -2.0F, -9.0F, 5.0F, 4.0F, 10.0F)
                .texOffs(134, 126).addBox(-1.5F, -1.5F, -15.0F, 3.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 0.3F, -10.0F,
                -0.4189F, 0.0F, 0.0F));
        part(made, "stub_4", "body", CubeListBuilder.create()
                .texOffs(0, 73).addBox(-5.0F, -4.0F, -12.0F, 10.0F, 8.0F, 15.0F),
                PartPose.offsetAndRotation(-4.975F, 8.0F, 11.087F,
                0.1396F, -3.5343F, 0.0F));
        part(made, "stub_mid_4", "stub_4", CubeListBuilder.create()
                .texOffs(42, 96).addBox(-4.0F, -3.0F, -11.0F, 8.0F, 6.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, -11.0F,
                0.2094F, 0.0F, 0.0F));
        part(made, "stub_tip_4", "stub_mid_4", CubeListBuilder.create()
                .texOffs(408, 113).addBox(-2.5F, -2.0F, -9.0F, 5.0F, 4.0F, 10.0F)
                .texOffs(154, 126).addBox(-1.5F, -1.5F, -15.0F, 3.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 0.3F, -10.0F,
                -0.4189F, 0.0F, 0.0F));
        part(made, "stub_5", "body", CubeListBuilder.create()
                .texOffs(50, 73).addBox(-5.0F, -4.0F, -12.0F, 10.0F, 8.0F, 15.0F),
                PartPose.offsetAndRotation(-12.01F, 8.0F, 4.592F,
                0.1396F, -4.3197F, 0.0F));
        part(made, "stub_mid_5", "stub_5", CubeListBuilder.create()
                .texOffs(200, 96).addBox(-4.0F, -3.0F, -11.0F, 8.0F, 6.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, -11.0F,
                0.2094F, 0.0F, 0.0F));
        part(made, "stub_tip_5", "stub_mid_5", CubeListBuilder.create()
                .texOffs(438, 113).addBox(-2.5F, -2.0F, -9.0F, 5.0F, 4.0F, 10.0F)
                .texOffs(406, 127).addBox(-1.5F, -1.5F, -15.0F, 3.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 0.3F, -10.0F,
                -0.4189F, 0.0F, 0.0F));
        part(made, "stub_6", "body", CubeListBuilder.create()
                .texOffs(100, 75).addBox(-5.0F, -4.0F, -12.0F, 10.0F, 8.0F, 15.0F),
                PartPose.offsetAndRotation(-12.01F, 8.0F, -4.592F,
                0.1396F, -5.1051F, 0.0F));
        part(made, "stub_mid_6", "stub_6", CubeListBuilder.create()
                .texOffs(242, 96).addBox(-4.0F, -3.0F, -11.0F, 8.0F, 6.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, -11.0F,
                0.2094F, 0.0F, 0.0F));
        part(made, "stub_tip_6", "stub_mid_6", CubeListBuilder.create()
                .texOffs(356, 114).addBox(-2.5F, -2.0F, -9.0F, 5.0F, 4.0F, 10.0F)
                .texOffs(426, 127).addBox(-1.5F, -1.5F, -15.0F, 3.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 0.3F, -10.0F,
                -0.4189F, 0.0F, 0.0F));
        part(made, "stub_7", "body", CubeListBuilder.create()
                .texOffs(150, 75).addBox(-5.0F, -4.0F, -12.0F, 10.0F, 8.0F, 15.0F),
                PartPose.offsetAndRotation(-4.975F, 8.0F, -11.087F,
                0.1396F, -5.8905F, 0.0F));
        part(made, "stub_mid_7", "stub_7", CubeListBuilder.create()
                .texOffs(284, 96).addBox(-4.0F, -3.0F, -11.0F, 8.0F, 6.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, -11.0F,
                0.2094F, 0.0F, 0.0F));
        part(made, "stub_tip_7", "stub_mid_7", CubeListBuilder.create()
                .texOffs(0, 115).addBox(-2.5F, -2.0F, -9.0F, 5.0F, 4.0F, 10.0F)
                .texOffs(446, 127).addBox(-1.5F, -1.5F, -15.0F, 3.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 0.3F, -10.0F,
                -0.4189F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 512, 256);
    }

    /** Part names of {@link #grasperArm()}, each followed by its parent's (empty: the root). */
    static final String[] GRASPER_ARM_PARTS = {
            "seg_0", "",
            "seg_1", "",
            "seg_2", "",
            "seg_3", "",
            "seg_4", "",
            "seg_5", "",
            "seg_6", "",
            "seg_7", "",
            "seg_8", "",
            "seg_9", "",
            "seg_10", "",
            "seg_11", "",
            "seg_12", "",
            "seg_13", "",
            "seg_14", "",
            "seg_15", "",
    };

    /** One arm, foot to tip: every segment points along -z with its suckers down. */
    static LayerDefinition grasperArm() {
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> made = new HashMap<>();
        made.put("", mesh.getRoot());
        part(made, "seg_0", "", CubeListBuilder.create()
                .texOffs(0, 31).addBox(-7.5F, -4.5F, -15.0F, 15.0F, 9.0F, 18.0F)
                .texOffs(0, 0).addBox(-5.0F, -6.5F, -15.0F, 10.0F, 13.0F, 18.0F)
                .texOffs(98, 206).addBox(-4.4F, 5.9F, -12.4F, 4.0F, 2.0F, 4.0F)
                .texOffs(114, 206).addBox(0.4F, 5.9F, -11.6F, 4.0F, 2.0F, 4.0F)
                .texOffs(130, 206).addBox(-4.4F, 5.9F, -6.2F, 4.0F, 2.0F, 4.0F)
                .texOffs(146, 206).addBox(0.4F, 5.9F, -5.4F, 4.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        part(made, "seg_1", "", CubeListBuilder.create()
                .texOffs(0, 58).addBox(-7.5F, -4.5F, -15.0F, 15.0F, 9.0F, 18.0F)
                .texOffs(56, 0).addBox(-5.0F, -6.5F, -15.0F, 10.0F, 13.0F, 18.0F)
                .texOffs(162, 206).addBox(-4.4F, 5.9F, -12.4F, 4.0F, 2.0F, 4.0F)
                .texOffs(178, 206).addBox(0.4F, 5.9F, -11.6F, 4.0F, 2.0F, 4.0F)
                .texOffs(194, 206).addBox(-4.4F, 5.9F, -6.2F, 4.0F, 2.0F, 4.0F)
                .texOffs(0, 207).addBox(0.4F, 5.9F, -5.4F, 4.0F, 2.0F, 4.0F)
                .texOffs(212, 205).addBox(-1.5F, -9.5F, -9.0F, 3.0F, 4.0F, 4.0F)
                .texOffs(202, 229).addBox(-0.5F, -11.5F, -7.0F, 1.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        part(made, "seg_2", "", CubeListBuilder.create()
                .texOffs(0, 85).addBox(-7.0F, -4.0F, -15.0F, 14.0F, 8.0F, 18.0F)
                .texOffs(112, 0).addBox(-5.0F, -6.0F, -15.0F, 10.0F, 12.0F, 18.0F)
                .texOffs(16, 207).addBox(-4.4F, 5.4F, -12.4F, 4.0F, 2.0F, 4.0F)
                .texOffs(32, 207).addBox(0.4F, 5.4F, -11.6F, 4.0F, 2.0F, 4.0F)
                .texOffs(98, 212).addBox(-4.4F, 5.4F, -6.2F, 4.0F, 2.0F, 4.0F)
                .texOffs(114, 212).addBox(0.4F, 5.4F, -5.4F, 4.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        part(made, "seg_3", "", CubeListBuilder.create()
                .texOffs(166, 85).addBox(-7.0F, -4.0F, -15.0F, 14.0F, 8.0F, 18.0F)
                .texOffs(168, 0).addBox(-5.0F, -6.0F, -15.0F, 10.0F, 12.0F, 18.0F)
                .texOffs(130, 212).addBox(-4.4F, 5.4F, -12.4F, 4.0F, 2.0F, 4.0F)
                .texOffs(146, 212).addBox(0.4F, 5.4F, -11.6F, 4.0F, 2.0F, 4.0F)
                .texOffs(162, 212).addBox(-4.4F, 5.4F, -6.2F, 4.0F, 2.0F, 4.0F)
                .texOffs(178, 212).addBox(0.4F, 5.4F, -5.4F, 4.0F, 2.0F, 4.0F)
                .texOffs(226, 205).addBox(-1.5F, -9.0F, -9.0F, 3.0F, 4.0F, 4.0F)
                .texOffs(208, 229).addBox(-0.5F, -11.0F, -7.0F, 1.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        part(made, "seg_4", "", CubeListBuilder.create()
                .texOffs(0, 111).addBox(-6.5F, -3.5F, -15.0F, 13.0F, 7.0F, 18.0F)
                .texOffs(112, 30).addBox(-4.5F, -5.5F, -15.0F, 9.0F, 11.0F, 18.0F)
                .texOffs(194, 212).addBox(-4.4F, 4.9F, -12.4F, 4.0F, 2.0F, 4.0F)
                .texOffs(0, 213).addBox(0.4F, 4.9F, -11.6F, 4.0F, 2.0F, 4.0F)
                .texOffs(16, 213).addBox(-4.4F, 4.9F, -6.2F, 4.0F, 2.0F, 4.0F)
                .texOffs(32, 213).addBox(0.4F, 4.9F, -5.4F, 4.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        part(made, "seg_5", "", CubeListBuilder.create()
                .texOffs(160, 111).addBox(-6.0F, -3.5F, -15.0F, 12.0F, 7.0F, 18.0F)
                .texOffs(166, 30).addBox(-4.0F, -5.0F, -15.0F, 8.0F, 10.0F, 18.0F)
                .texOffs(210, 213).addBox(-4.4F, 4.4F, -12.4F, 4.0F, 2.0F, 4.0F)
                .texOffs(226, 213).addBox(0.4F, 4.4F, -11.6F, 4.0F, 2.0F, 4.0F)
                .texOffs(98, 218).addBox(-4.4F, 4.4F, -6.2F, 4.0F, 2.0F, 4.0F)
                .texOffs(114, 218).addBox(0.4F, 4.4F, -5.4F, 4.0F, 2.0F, 4.0F)
                .texOffs(240, 205).addBox(-1.5F, -8.0F, -9.0F, 3.0F, 4.0F, 4.0F)
                .texOffs(214, 229).addBox(-0.5F, -10.0F, -7.0F, 1.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        part(made, "seg_6", "", CubeListBuilder.create()
                .texOffs(0, 136).addBox(-5.5F, -3.0F, -15.0F, 11.0F, 6.0F, 18.0F)
                .texOffs(166, 58).addBox(-4.0F, -4.5F, -15.0F, 8.0F, 9.0F, 18.0F)
                .texOffs(176, 218).addBox(-3.4F, 3.9F, -12.4F, 3.0F, 2.0F, 3.0F)
                .texOffs(188, 218).addBox(0.4F, 3.9F, -11.6F, 3.0F, 2.0F, 3.0F)
                .texOffs(0, 219).addBox(-3.4F, 3.9F, -6.2F, 3.0F, 2.0F, 3.0F)
                .texOffs(12, 219).addBox(0.4F, 3.9F, -5.4F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        part(made, "seg_7", "", CubeListBuilder.create()
                .texOffs(158, 136).addBox(-5.0F, -3.0F, -15.0F, 10.0F, 6.0F, 18.0F)
                .texOffs(66, 59).addBox(-3.5F, -4.5F, -15.0F, 7.0F, 9.0F, 18.0F)
                .texOffs(24, 219).addBox(-3.4F, 3.9F, -12.4F, 3.0F, 2.0F, 3.0F)
                .texOffs(36, 219).addBox(0.4F, 3.9F, -11.6F, 3.0F, 2.0F, 3.0F)
                .texOffs(200, 219).addBox(-3.4F, 3.9F, -6.2F, 3.0F, 2.0F, 3.0F)
                .texOffs(212, 219).addBox(0.4F, 3.9F, -5.4F, 3.0F, 2.0F, 3.0F)
                .texOffs(242, 213).addBox(-1.0F, -6.5F, -9.0F, 2.0F, 3.0F, 3.0F)
                .texOffs(220, 229).addBox(-0.5F, -8.5F, -7.0F, 1.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        part(made, "seg_8", "", CubeListBuilder.create()
                .texOffs(160, 160).addBox(-4.5F, -2.5F, -15.0F, 9.0F, 5.0F, 18.0F)
                .texOffs(64, 86).addBox(-3.0F, -4.0F, -15.0F, 6.0F, 8.0F, 18.0F)
                .texOffs(224, 219).addBox(-3.4F, 3.4F, -12.4F, 3.0F, 2.0F, 3.0F)
                .texOffs(236, 219).addBox(0.4F, 3.4F, -11.6F, 3.0F, 2.0F, 3.0F)
                .texOffs(176, 223).addBox(-3.4F, 3.4F, -6.2F, 3.0F, 2.0F, 3.0F)
                .texOffs(188, 223).addBox(0.4F, 3.4F, -5.4F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        part(made, "seg_9", "", CubeListBuilder.create()
                .texOffs(160, 183).addBox(-4.0F, -2.5F, -15.0F, 8.0F, 5.0F, 18.0F)
                .texOffs(62, 112).addBox(-3.0F, -3.5F, -15.0F, 6.0F, 7.0F, 18.0F)
                .texOffs(0, 224).addBox(-3.4F, 2.9F, -12.4F, 3.0F, 2.0F, 3.0F)
                .texOffs(12, 224).addBox(0.4F, 2.9F, -11.6F, 3.0F, 2.0F, 3.0F)
                .texOffs(24, 224).addBox(-3.4F, 2.9F, -6.2F, 3.0F, 2.0F, 3.0F)
                .texOffs(36, 224).addBox(0.4F, 2.9F, -5.4F, 3.0F, 2.0F, 3.0F)
                .texOffs(130, 218).addBox(-1.0F, -5.5F, -9.0F, 2.0F, 3.0F, 3.0F)
                .texOffs(226, 229).addBox(-0.5F, -7.5F, -7.0F, 1.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        part(made, "seg_10", "", CubeListBuilder.create()
                .texOffs(52, 184).addBox(-3.5F, -2.0F, -15.0F, 7.0F, 4.0F, 18.0F)
                .texOffs(0, 160).addBox(-2.5F, -3.0F, -15.0F, 5.0F, 6.0F, 18.0F)
                .texOffs(98, 224).addBox(-3.4F, 2.4F, -12.4F, 3.0F, 2.0F, 3.0F)
                .texOffs(110, 224).addBox(0.4F, 2.4F, -11.6F, 3.0F, 2.0F, 3.0F)
                .texOffs(122, 224).addBox(-3.4F, 2.4F, -6.2F, 3.0F, 2.0F, 3.0F)
                .texOffs(134, 224).addBox(0.4F, 2.4F, -5.4F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        part(made, "seg_11", "", CubeListBuilder.create()
                .texOffs(102, 184).addBox(-3.5F, -2.0F, -15.0F, 7.0F, 4.0F, 18.0F)
                .texOffs(114, 160).addBox(-2.5F, -3.0F, -15.0F, 5.0F, 6.0F, 18.0F)
                .texOffs(146, 224).addBox(-3.4F, 2.4F, -12.4F, 3.0F, 2.0F, 3.0F)
                .texOffs(158, 224).addBox(0.4F, 2.4F, -11.6F, 3.0F, 2.0F, 3.0F)
                .texOffs(200, 224).addBox(-3.4F, 2.4F, -6.2F, 3.0F, 2.0F, 3.0F)
                .texOffs(212, 224).addBox(0.4F, 2.4F, -5.4F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        part(made, "seg_12", "", CubeListBuilder.create()
                .texOffs(46, 161).addBox(-4.5F, -2.5F, -15.0F, 9.0F, 5.0F, 18.0F)
                .texOffs(112, 86).addBox(-3.0F, -4.0F, -15.0F, 6.0F, 8.0F, 18.0F)
                .texOffs(224, 224).addBox(-3.4F, 3.4F, -12.4F, 3.0F, 2.0F, 3.0F)
                .texOffs(236, 224).addBox(0.4F, 3.4F, -11.6F, 3.0F, 2.0F, 3.0F)
                .texOffs(48, 227).addBox(-3.4F, 3.4F, -6.2F, 3.0F, 2.0F, 3.0F)
                .texOffs(60, 227).addBox(0.4F, 3.4F, -5.4F, 3.0F, 2.0F, 3.0F)
                .texOffs(72, 227).addBox(-6.5F, 0.0F, -9.0F, 3.0F, 2.0F, 3.0F)
                .texOffs(140, 218).addBox(-6.5F, 1.4F, -8.5F, 1.0F, 4.0F, 2.0F)
                .texOffs(84, 227).addBox(3.5F, 0.0F, -9.0F, 3.0F, 2.0F, 3.0F)
                .texOffs(146, 218).addBox(5.5F, 1.4F, -8.5F, 1.0F, 4.0F, 2.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        part(made, "seg_13", "", CubeListBuilder.create()
                .texOffs(58, 137).addBox(-5.0F, -3.0F, -15.0F, 10.0F, 6.0F, 18.0F)
                .texOffs(116, 59).addBox(-3.5F, -4.5F, -15.0F, 7.0F, 9.0F, 18.0F)
                .texOffs(170, 228).addBox(-3.4F, 3.9F, -12.4F, 3.0F, 2.0F, 3.0F)
                .texOffs(182, 228).addBox(0.4F, 3.9F, -11.6F, 3.0F, 2.0F, 3.0F)
                .texOffs(0, 229).addBox(-3.4F, 3.9F, -6.2F, 3.0F, 2.0F, 3.0F)
                .texOffs(12, 229).addBox(0.4F, 3.9F, -5.4F, 3.0F, 2.0F, 3.0F)
                .texOffs(24, 229).addBox(-7.0F, 0.0F, -9.0F, 3.0F, 2.0F, 3.0F)
                .texOffs(152, 218).addBox(-7.0F, 1.4F, -8.5F, 1.0F, 4.0F, 2.0F)
                .texOffs(36, 229).addBox(4.0F, 0.0F, -9.0F, 3.0F, 2.0F, 3.0F)
                .texOffs(158, 218).addBox(6.0F, 1.4F, -8.5F, 1.0F, 4.0F, 2.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        part(made, "seg_14", "", CubeListBuilder.create()
                .texOffs(0, 184).addBox(-4.0F, -2.5F, -15.0F, 8.0F, 5.0F, 18.0F)
                .texOffs(110, 112).addBox(-3.0F, -3.5F, -15.0F, 6.0F, 7.0F, 18.0F)
                .texOffs(96, 229).addBox(-3.4F, 2.9F, -12.4F, 3.0F, 2.0F, 3.0F)
                .texOffs(108, 229).addBox(0.4F, 2.9F, -11.6F, 3.0F, 2.0F, 3.0F)
                .texOffs(120, 229).addBox(-3.4F, 2.9F, -6.2F, 3.0F, 2.0F, 3.0F)
                .texOffs(132, 229).addBox(0.4F, 2.9F, -5.4F, 3.0F, 2.0F, 3.0F)
                .texOffs(144, 229).addBox(-6.0F, 0.0F, -9.0F, 3.0F, 2.0F, 3.0F)
                .texOffs(164, 218).addBox(-6.0F, 1.4F, -8.5F, 1.0F, 4.0F, 2.0F)
                .texOffs(156, 229).addBox(3.0F, 0.0F, -9.0F, 3.0F, 2.0F, 3.0F)
                .texOffs(170, 218).addBox(5.0F, 1.4F, -8.5F, 1.0F, 4.0F, 2.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        part(made, "seg_15", "", CubeListBuilder.create()
                .texOffs(52, 206).addBox(-2.5F, -1.5F, -15.0F, 5.0F, 3.0F, 18.0F)
                .texOffs(212, 183).addBox(-2.0F, -2.0F, -15.0F, 4.0F, 4.0F, 18.0F)
                .texOffs(248, 219).addBox(-2.4F, 1.4F, -12.4F, 2.0F, 2.0F, 2.0F)
                .texOffs(248, 223).addBox(0.4F, 1.4F, -11.6F, 2.0F, 2.0F, 2.0F)
                .texOffs(248, 227).addBox(-2.4F, 1.4F, -6.2F, 2.0F, 2.0F, 2.0F)
                .texOffs(194, 229).addBox(0.4F, 1.4F, -5.4F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    /** Part names of {@link #tidewyrm()}, each followed by its parent's (empty: the root). */
    static final String[] TIDEWYRM_PARTS = {
            "head", "",
            "jaw", "head",
            "beard_a", "jaw",
            "beard_b", "jaw",
            "brine", "head",
            "crest", "head",
            "crest_l", "head",
            "crest_r", "head",
            "eye_l", "head",
            "brow_l", "head",
            "horn_l", "head",
            "horn_mid_l", "horn_l",
            "horn_tip_l", "horn_mid_l",
            "tusk_l", "head",
            "frill_l", "head",
            "barbel_l", "head",
            "barbel_tip_l", "barbel_l",
            "eye_r", "head",
            "brow_r", "head",
            "horn_r", "head",
            "horn_mid_r", "horn_r",
            "horn_tip_r", "horn_mid_r",
            "tusk_r", "head",
            "frill_r", "head",
            "barbel_r", "head",
            "barbel_tip_r", "barbel_r",
            "piece_0", "",
            "piece_1", "",
            "piece_2", "",
            "piece_3", "",
            "piece_4", "",
            "piece_5", "",
            "piece_6", "",
            "piece_7", "",
            "piece_8", "",
            "piece_9", "",
            "piece_10", "",
            "piece_11", "",
            "piece_12", "",
            "piece_13", "",
            "piece_14", "",
            "piece_15", "",
            "piece_16", "",
            "piece_17", "",
            "piece_18", "",
            "piece_19", "",
            "piece_20", "",
            "piece_21", "",
            "piece_22", "",
            "piece_23", "",
            "piece_24", "",
            "piece_25", "",
            "piece_26", "",
            "piece_27", "",
            "piece_28", "",
            "piece_29", "",
            "piece_30", "",
            "piece_31", "",
            "flipper_l", "piece_5",
            "flipper_web_l", "flipper_l",
            "hind_l", "piece_17",
            "hind_web_l", "hind_l",
            "flipper_r", "piece_5",
            "flipper_web_r", "flipper_r",
            "hind_r", "piece_17",
            "hind_web_r", "hind_r",
            "tail", "piece_31",
            "tail_up", "tail",
            "tail_down", "tail",
    };

    /** The Tidewyrm: a head about its own middle, and a body in 32 pieces. */
    static LayerDefinition tidewyrm() {
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> made = new HashMap<>();
        made.put("", mesh.getRoot());
        part(made, "head", "", CubeListBuilder.create()
                .texOffs(718, 203).addBox(-11.0F, -8.0F, -8.0F, 22.0F, 15.0F, 17.0F)
                .texOffs(848, 168).addBox(-8.5F, -11.0F, -7.0F, 17.0F, 20.0F, 16.0F)
                .texOffs(886, 204).addBox(-12.0F, -9.0F, 6.0F, 24.0F, 18.0F, 10.0F)
                .texOffs(480, 169).addBox(-9.0F, -12.0F, 5.0F, 18.0F, 22.0F, 13.0F)
                .texOffs(194, 204).addBox(-8.0F, -7.0F, -29.0F, 16.0F, 9.0F, 22.0F)
                .texOffs(406, 234).addBox(-5.0F, -8.5F, -27.0F, 10.0F, 3.0F, 21.0F)
                .texOffs(354, 273).addBox(-6.0F, -5.5F, -34.0F, 12.0F, 7.0F, 6.0F)
                .texOffs(882, 286).addBox(-5.6F, -7.0F, -33.0F, 3.0F, 3.0F, 4.0F)
                .texOffs(896, 286).addBox(2.6F, -7.0F, -33.0F, 3.0F, 3.0F, 4.0F)
                .texOffs(0, 234).addBox(-7.5F, 1.6F, -28.6F, 15.0F, 4.0F, 21.0F)
                .texOffs(494, 285).addBox(-5.5F, 1.2F, -33.6F, 11.0F, 5.0F, 5.0F)
                .texOffs(468, 234).addBox(-6.5F, 1.2F, -28.0F, 13.0F, 1.0F, 22.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "jaw", "head", CubeListBuilder.create()
                .texOffs(542, 170).addBox(-7.0F, 0.0F, -26.0F, 14.0F, 5.0F, 28.0F)
                .texOffs(0, 286).addBox(-5.0F, 0.5F, -31.0F, 10.0F, 4.0F, 6.0F)
                .texOffs(340, 234).addBox(-6.5F, -3.6F, -25.6F, 13.0F, 4.0F, 20.0F)
                .texOffs(240, 286).addBox(-4.5F, -4.0F, -30.6F, 9.0F, 5.0F, 5.0F)
                .texOffs(284, 235).addBox(-3.0F, -1.0F, -23.0F, 6.0F, 1.0F, 20.0F)
                .texOffs(616, 233).addBox(-6.0F, -0.3F, -25.0F, 12.0F, 1.0F, 26.0F),
                PartPose.offset(0.0F, 4.0F, -2.0F));
        part(made, "beard_a", "jaw", CubeListBuilder.create()
                .texOffs(678, 260).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 8.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 5.0F, -24.0F,
                0.4887F, 0.0F, 0.0F));
        part(made, "beard_b", "jaw", CubeListBuilder.create()
                .texOffs(1006, 256).addBox(-0.5F, 0.0F, -1.0F, 1.0F, 6.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 5.0F, -12.0F,
                0.4887F, 0.0F, 0.0F));
        part(made, "brine", "head", CubeListBuilder.create()
                .texOffs(252, 257).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                .texOffs(330, 275).addBox(-3.0F, -3.0F, -3.0F, 6.0F, 6.0F, 6.0F,
                        new CubeDeformation(1.8F)),
                PartPose.offset(0.0F, 4.0F, -24.0F));
        part(made, "crest", "head", CubeListBuilder.create()
                .texOffs(822, 46).addBox(-0.5F, -19.0F, -2.0F, 1.0F, 20.0F, 26.0F),
                PartPose.offset(0.0F, -10.0F, -4.0F));
        part(made, "crest_l", "head", CubeListBuilder.create()
                .texOffs(680, 204).addBox(-0.5F, -11.0F, 0.0F, 1.0F, 12.0F, 17.0F),
                PartPose.offsetAndRotation(4.0F, -10.0F, -1.0F,
                0.0F, 0.0F, 0.4189F));
        part(made, "crest_r", "head", CubeListBuilder.create()
                .texOffs(850, 204).addBox(-0.5F, -11.0F, 0.0F, 1.0F, 12.0F, 17.0F),
                PartPose.offsetAndRotation(-4.0F, -10.0F, -1.0F,
                0.0F, 0.0F, -0.4189F));
        part(made, "eye_l", "head", CubeListBuilder.create()
                .texOffs(30, 259).addBox(-1.5F, -3.5F, -4.0F, 3.0F, 7.0F, 8.0F),
                PartPose.offsetAndRotation(9.8F, -4.0F, -7.5F,
                0.0F, 0.2443F, 0.0F));
        part(made, "brow_l", "head", CubeListBuilder.create()
                .texOffs(468, 257).addBox(-3.5F, -2.0F, -5.0F, 7.0F, 4.0F, 13.0F)
                .texOffs(910, 286).addBox(-1.5F, -3.6F, 1.0F, 3.0F, 3.0F, 4.0F),
                PartPose.offsetAndRotation(9.6F, -9.0F, -7.5F,
                0.2443F, 0.2443F, 0.1745F));
        part(made, "horn_l", "head", CubeListBuilder.create()
                .texOffs(508, 257).addBox(-2.5F, -2.5F, -1.0F, 5.0F, 5.0F, 10.0F),
                PartPose.offsetAndRotation(8.0F, -9.0F, 4.0F,
                0.5934F, 0.384F, 0.0F));
        part(made, "horn_mid_l", "horn_l", CubeListBuilder.create()
                .texOffs(804, 260).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 8.5F,
                -0.3491F, -0.1396F, 0.0F));
        part(made, "horn_tip_l", "horn_mid_l", CubeListBuilder.create()
                .texOffs(32, 286).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 7.0F)
                .texOffs(1014, 269).addBox(-0.5F, -0.5F, 7.0F, 1.0F, 1.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 9.5F,
                -0.384F, -0.1396F, 0.0F));
        part(made, "tusk_l", "head", CubeListBuilder.create()
                .texOffs(132, 276).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 8.0F)
                .texOffs(924, 286).addBox(-1.0F, -1.0F, 8.0F, 2.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(9.5F, 5.0F, -3.0F,
                -0.4189F, 0.5236F, 0.0F));
        part(made, "frill_l", "head", CubeListBuilder.create()
                .texOffs(978, 168).addBox(0.0F, -15.0F, -0.5F, 21.0F, 30.0F, 1.0F),
                PartPose.offsetAndRotation(11.0F, -1.0F, 10.0F,
                0.0F, -0.5934F, 0.0F));
        part(made, "barbel_l", "head", CubeListBuilder.create()
                .texOffs(884, 260).addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 13.0F),
                PartPose.offsetAndRotation(5.6F, -1.0F, -32.0F,
                -0.4189F, 0.5236F, 0.0F));
        part(made, "barbel_tip_l", "barbel_l", CubeListBuilder.create()
                .texOffs(508, 272).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 12.0F),
                PartPose.offset(0.0F, 0.0F, 12.0F));
        part(made, "eye_r", "head", CubeListBuilder.create()
                .texOffs(782, 260).addBox(-1.5F, -3.5F, -4.0F, 3.0F, 7.0F, 8.0F),
                PartPose.offsetAndRotation(-9.8F, -4.0F, -7.5F,
                0.0F, -0.2443F, 0.0F));
        part(made, "brow_r", "head", CubeListBuilder.create()
                .texOffs(314, 258).addBox(-3.5F, -2.0F, -5.0F, 7.0F, 4.0F, 13.0F)
                .texOffs(938, 286).addBox(-1.5F, -3.6F, 1.0F, 3.0F, 3.0F, 4.0F),
                PartPose.offsetAndRotation(-9.6F, -9.0F, -7.5F,
                0.2443F, -0.2443F, -0.1745F));
        part(made, "horn_r", "head", CubeListBuilder.create()
                .texOffs(434, 258).addBox(-2.5F, -2.5F, -1.0F, 5.0F, 5.0F, 10.0F),
                PartPose.offsetAndRotation(-8.0F, -9.0F, 4.0F,
                0.5934F, -0.384F, 0.0F));
        part(made, "horn_mid_r", "horn_r", CubeListBuilder.create()
                .texOffs(912, 260).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 8.5F,
                -0.3491F, 0.1396F, 0.0F));
        part(made, "horn_tip_r", "horn_mid_r", CubeListBuilder.create()
                .texOffs(804, 286).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 7.0F)
                .texOffs(1014, 274).addBox(-0.5F, -0.5F, 7.0F, 1.0F, 1.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 9.5F,
                -0.384F, 0.1396F, 0.0F));
        part(made, "tusk_r", "head", CubeListBuilder.create()
                .texOffs(52, 284).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 8.0F)
                .texOffs(952, 286).addBox(-1.0F, -1.0F, 8.0F, 2.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(-9.5F, 5.0F, -3.0F,
                -0.4189F, -0.5236F, 0.0F));
        part(made, "frill_r", "head", CubeListBuilder.create()
                .texOffs(796, 170).addBox(-21.0F, -15.0F, -0.5F, 21.0F, 30.0F, 1.0F),
                PartPose.offsetAndRotation(-11.0F, -1.0F, 10.0F,
                0.0F, 0.5934F, 0.0F));
        part(made, "barbel_r", "head", CubeListBuilder.create()
                .texOffs(52, 270).addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 13.0F),
                PartPose.offsetAndRotation(-5.6F, -1.0F, -32.0F,
                -0.4189F, -0.5236F, 0.0F));
        part(made, "barbel_tip_r", "barbel_r", CubeListBuilder.create()
                .texOffs(252, 273).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 12.0F),
                PartPose.offset(0.0F, 0.0F, 12.0F));
        part(made, "piece_0", "", CubeListBuilder.create()
                .texOffs(68, 132).addBox(-11.0F, -8.0F, -11.0F, 22.0F, 16.0F, 22.0F)
                .texOffs(662, 47).addBox(-8.0F, -11.0F, -11.0F, 16.0F, 22.0F, 22.0F)
                .texOffs(752, 256).addBox(-0.5F, -14.0F, -7.0F, 1.0F, 4.0F, 14.0F)
                .texOffs(390, 273).addBox(-1.5F, -12.0F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_1", "", CubeListBuilder.create()
                .texOffs(758, 92).addBox(-12.0F, -8.5F, -11.0F, 24.0F, 17.0F, 22.0F)
                .texOffs(822, 0).addBox(-8.5F, -12.0F, -11.0F, 17.0F, 24.0F, 22.0F)
                .texOffs(102, 236).addBox(-0.5F, -17.0F, -7.0F, 1.0F, 6.0F, 14.0F)
                .texOffs(416, 273).addBox(-1.5F, -13.0F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_2", "", CubeListBuilder.create()
                .texOffs(0, 92).addBox(-12.5F, -9.0F, -11.0F, 25.0F, 18.0F, 22.0F)
                .texOffs(662, 0).addBox(-9.0F, -12.5F, -11.0F, 18.0F, 25.0F, 22.0F)
                .texOffs(162, 256).addBox(-0.5F, -16.5F, -7.0F, 1.0F, 5.0F, 14.0F)
                .texOffs(442, 273).addBox(-1.5F, -13.5F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_3", "", CubeListBuilder.create()
                .texOffs(566, 90).addBox(-13.0F, -9.5F, -11.0F, 26.0F, 19.0F, 22.0F)
                .texOffs(416, 0).addBox(-9.5F, -13.0F, -11.0F, 19.0F, 26.0F, 22.0F)
                .texOffs(72, 228).addBox(-0.5F, -20.0F, -7.0F, 1.0F, 8.0F, 14.0F)
                .texOffs(0, 274).addBox(-1.5F, -14.0F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_4", "", CubeListBuilder.create()
                .texOffs(200, 91).addBox(-13.5F, -9.5F, -11.0F, 27.0F, 19.0F, 22.0F)
                .texOffs(252, 0).addBox(-9.5F, -13.5F, -11.0F, 19.0F, 27.0F, 22.0F)
                .texOffs(132, 236).addBox(-0.5F, -18.5F, -7.0F, 1.0F, 6.0F, 14.0F)
                .texOffs(26, 274).addBox(-1.5F, -14.5F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_5", "", CubeListBuilder.create()
                .texOffs(252, 49).addBox(-14.0F, -10.0F, -11.0F, 28.0F, 20.0F, 22.0F)
                .texOffs(0, 0).addBox(-10.0F, -14.0F, -11.0F, 20.0F, 28.0F, 22.0F)
                .texOffs(854, 233).addBox(-0.5F, -21.0F, -7.0F, 1.0F, 8.0F, 14.0F)
                .texOffs(468, 274).addBox(-1.5F, -15.0F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_6", "", CubeListBuilder.create()
                .texOffs(0, 50).addBox(-14.0F, -10.0F, -11.0F, 28.0F, 20.0F, 22.0F)
                .texOffs(84, 0).addBox(-10.0F, -14.0F, -11.0F, 20.0F, 28.0F, 22.0F)
                .texOffs(162, 236).addBox(-0.5F, -19.0F, -7.0F, 1.0F, 6.0F, 14.0F)
                .texOffs(752, 274).addBox(-1.5F, -15.0F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_7", "", CubeListBuilder.create()
                .texOffs(100, 50).addBox(-14.0F, -10.0F, -11.0F, 28.0F, 20.0F, 22.0F)
                .texOffs(168, 0).addBox(-10.0F, -14.0F, -11.0F, 20.0F, 28.0F, 22.0F)
                .texOffs(72, 205).addBox(-0.5F, -22.0F, -7.0F, 1.0F, 9.0F, 14.0F)
                .texOffs(804, 274).addBox(-1.5F, -15.0F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_8", "", CubeListBuilder.create()
                .texOffs(298, 91).addBox(-13.5F, -9.5F, -11.0F, 27.0F, 19.0F, 22.0F)
                .texOffs(334, 0).addBox(-9.5F, -13.5F, -11.0F, 19.0F, 27.0F, 22.0F)
                .texOffs(538, 236).addBox(-0.5F, -18.5F, -7.0F, 1.0F, 6.0F, 14.0F)
                .texOffs(884, 274).addBox(-1.5F, -14.5F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_9", "", CubeListBuilder.create()
                .texOffs(662, 91).addBox(-13.0F, -9.5F, -11.0F, 26.0F, 19.0F, 22.0F)
                .texOffs(498, 0).addBox(-9.5F, -13.0F, -11.0F, 19.0F, 26.0F, 22.0F)
                .texOffs(194, 235).addBox(-0.5F, -20.0F, -7.0F, 1.0F, 8.0F, 14.0F)
                .texOffs(910, 274).addBox(-1.5F, -14.0F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_10", "", CubeListBuilder.create()
                .texOffs(876, 91).addBox(-13.0F, -9.5F, -11.0F, 26.0F, 19.0F, 22.0F)
                .texOffs(580, 0).addBox(-9.5F, -13.0F, -11.0F, 19.0F, 26.0F, 22.0F)
                .texOffs(568, 236).addBox(-0.5F, -18.0F, -7.0F, 1.0F, 6.0F, 14.0F)
                .texOffs(936, 274).addBox(-1.5F, -14.0F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_11", "", CubeListBuilder.create()
                .texOffs(94, 92).addBox(-12.5F, -9.0F, -11.0F, 25.0F, 18.0F, 22.0F)
                .texOffs(742, 0).addBox(-9.0F, -12.5F, -11.0F, 18.0F, 25.0F, 22.0F)
                .texOffs(224, 235).addBox(-0.5F, -19.5F, -7.0F, 1.0F, 8.0F, 14.0F)
                .texOffs(962, 274).addBox(-1.5F, -13.5F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_12", "", CubeListBuilder.create()
                .texOffs(564, 131).addBox(-12.0F, -8.5F, -11.0F, 24.0F, 17.0F, 22.0F)
                .texOffs(900, 0).addBox(-8.5F, -12.0F, -11.0F, 17.0F, 24.0F, 22.0F)
                .texOffs(72, 250).addBox(-0.5F, -17.0F, -7.0F, 1.0F, 6.0F, 14.0F)
                .texOffs(988, 274).addBox(-1.5F, -13.0F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_13", "", CubeListBuilder.create()
                .texOffs(758, 131).addBox(-11.5F, -8.5F, -11.0F, 23.0F, 17.0F, 22.0F)
                .texOffs(876, 46).addBox(-8.5F, -11.5F, -11.0F, 17.0F, 23.0F, 22.0F)
                .texOffs(254, 235).addBox(-0.5F, -18.5F, -7.0F, 1.0F, 8.0F, 14.0F)
                .texOffs(162, 275).addBox(-1.5F, -12.5F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_14", "", CubeListBuilder.create()
                .texOffs(156, 132).addBox(-11.0F, -8.0F, -11.0F, 22.0F, 16.0F, 22.0F)
                .texOffs(738, 47).addBox(-8.0F, -11.0F, -11.0F, 16.0F, 22.0F, 22.0F)
                .texOffs(284, 256).addBox(-0.5F, -15.0F, -7.0F, 1.0F, 5.0F, 14.0F)
                .texOffs(188, 275).addBox(-1.5F, -12.0F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_15", "", CubeListBuilder.create()
                .texOffs(244, 132).addBox(-11.0F, -8.0F, -11.0F, 22.0F, 16.0F, 22.0F)
                .texOffs(416, 48).addBox(-8.0F, -11.0F, -11.0F, 16.0F, 22.0F, 22.0F)
                .texOffs(692, 235).addBox(-0.5F, -17.0F, -7.0F, 1.0F, 7.0F, 14.0F)
                .texOffs(214, 275).addBox(-1.5F, -12.0F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_16", "", CubeListBuilder.create()
                .texOffs(400, 132).addBox(-10.5F, -7.5F, -11.0F, 21.0F, 15.0F, 22.0F)
                .texOffs(492, 48).addBox(-7.5F, -10.5F, -11.0F, 15.0F, 21.0F, 22.0F)
                .texOffs(538, 256).addBox(-0.5F, -14.5F, -7.0F, 1.0F, 5.0F, 14.0F)
                .texOffs(278, 275).addBox(-1.5F, -11.5F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_17", "", CubeListBuilder.create()
                .texOffs(848, 132).addBox(-10.0F, -7.0F, -11.0F, 20.0F, 14.0F, 22.0F)
                .texOffs(566, 48).addBox(-7.0F, -10.0F, -11.0F, 14.0F, 20.0F, 22.0F)
                .texOffs(722, 235).addBox(-0.5F, -16.0F, -7.0F, 1.0F, 7.0F, 14.0F)
                .texOffs(304, 275).addBox(-1.5F, -11.0F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_18", "", CubeListBuilder.create()
                .texOffs(932, 132).addBox(-9.5F, -7.0F, -11.0F, 19.0F, 14.0F, 22.0F)
                .texOffs(492, 91).addBox(-7.0F, -9.5F, -11.0F, 14.0F, 19.0F, 22.0F)
                .texOffs(568, 256).addBox(-0.5F, -13.5F, -7.0F, 1.0F, 5.0F, 14.0F)
                .texOffs(534, 275).addBox(-1.5F, -10.5F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_19", "", CubeListBuilder.create()
                .texOffs(400, 169).addBox(-9.0F, -6.5F, -11.0F, 18.0F, 13.0F, 22.0F)
                .texOffs(396, 92).addBox(-6.5F, -9.0F, -11.0F, 13.0F, 18.0F, 22.0F)
                .texOffs(752, 235).addBox(-0.5F, -15.0F, -7.0F, 1.0F, 7.0F, 14.0F)
                .texOffs(560, 275).addBox(-1.5F, -10.0F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_20", "", CubeListBuilder.create()
                .texOffs(122, 170).addBox(-8.5F, -6.0F, -11.0F, 17.0F, 12.0F, 22.0F)
                .texOffs(0, 132).addBox(-6.0F, -8.5F, -11.0F, 12.0F, 17.0F, 22.0F)
                .texOffs(692, 256).addBox(-0.5F, -12.5F, -7.0F, 1.0F, 5.0F, 14.0F)
                .texOffs(586, 275).addBox(-1.5F, -9.5F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_21", "", CubeListBuilder.create()
                .texOffs(200, 170).addBox(-8.0F, -6.0F, -11.0F, 16.0F, 12.0F, 22.0F)
                .texOffs(332, 132).addBox(-6.0F, -8.0F, -11.0F, 12.0F, 16.0F, 22.0F)
                .texOffs(854, 255).addBox(-0.5F, -13.0F, -7.0F, 1.0F, 6.0F, 14.0F)
                .texOffs(612, 275).addBox(-1.5F, -9.0F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_22", "", CubeListBuilder.create()
                .texOffs(718, 170).addBox(-7.5F, -5.5F, -11.0F, 15.0F, 11.0F, 22.0F)
                .texOffs(486, 132).addBox(-5.5F, -7.5F, -11.0F, 11.0F, 15.0F, 22.0F)
                .texOffs(946, 256).addBox(-0.5F, -10.5F, -7.0F, 1.0F, 4.0F, 14.0F)
                .texOffs(638, 275).addBox(-1.5F, -8.5F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_23", "", CubeListBuilder.create()
                .texOffs(542, 203).addBox(-7.5F, -5.5F, -11.0F, 15.0F, 11.0F, 22.0F)
                .texOffs(656, 132).addBox(-5.5F, -7.5F, -11.0F, 11.0F, 15.0F, 22.0F)
                .texOffs(102, 256).addBox(-0.5F, -12.5F, -7.0F, 1.0F, 6.0F, 14.0F)
                .texOffs(664, 275).addBox(-1.5F, -8.5F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_24", "", CubeListBuilder.create()
                .texOffs(122, 204).addBox(-7.0F, -5.0F, -11.0F, 14.0F, 10.0F, 22.0F)
                .texOffs(914, 168).addBox(-5.0F, -7.0F, -11.0F, 10.0F, 14.0F, 22.0F)
                .texOffs(976, 256).addBox(-0.5F, -10.0F, -7.0F, 1.0F, 4.0F, 14.0F)
                .texOffs(690, 275).addBox(-1.5F, -8.0F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_25", "", CubeListBuilder.create()
                .texOffs(270, 204).addBox(-6.5F, -4.5F, -11.0F, 13.0F, 9.0F, 22.0F)
                .texOffs(656, 169).addBox(-4.5F, -6.5F, -11.0F, 9.0F, 13.0F, 22.0F)
                .texOffs(132, 256).addBox(-0.5F, -11.5F, -7.0F, 1.0F, 6.0F, 14.0F)
                .texOffs(716, 275).addBox(-1.5F, -7.5F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_26", "", CubeListBuilder.create()
                .texOffs(0, 203).addBox(-6.0F, -4.5F, -11.0F, 12.0F, 9.0F, 22.0F)
                .texOffs(276, 170).addBox(-4.5F, -6.0F, -11.0F, 9.0F, 12.0F, 22.0F)
                .texOffs(192, 257).addBox(-0.5F, -9.0F, -7.0F, 1.0F, 4.0F, 14.0F)
                .texOffs(778, 275).addBox(-1.5F, -7.0F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_27", "", CubeListBuilder.create()
                .texOffs(396, 204).addBox(-5.5F, -4.0F, -11.0F, 11.0F, 8.0F, 22.0F)
                .texOffs(338, 170).addBox(-4.0F, -5.5F, -11.0F, 8.0F, 11.0F, 22.0F)
                .texOffs(722, 256).addBox(-0.5F, -9.5F, -7.0F, 1.0F, 5.0F, 14.0F)
                .texOffs(830, 275).addBox(-1.5F, -6.5F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_28", "", CubeListBuilder.create()
                .texOffs(616, 204).addBox(-5.0F, -3.5F, -11.0F, 10.0F, 7.0F, 22.0F)
                .texOffs(0, 171).addBox(-3.5F, -5.0F, -11.0F, 7.0F, 10.0F, 22.0F)
                .texOffs(222, 257).addBox(-0.5F, -8.0F, -7.0F, 1.0F, 4.0F, 14.0F)
                .texOffs(856, 275).addBox(-1.5F, -6.0F, -5.0F, 3.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_29", "", CubeListBuilder.create()
                .texOffs(954, 228).addBox(-4.5F, -3.0F, -11.0F, 9.0F, 6.0F, 22.0F)
                .texOffs(340, 203).addBox(-3.0F, -4.5F, -11.0F, 6.0F, 9.0F, 22.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_30", "", CubeListBuilder.create()
                .texOffs(886, 232).addBox(-4.0F, -3.0F, -11.0F, 8.0F, 6.0F, 22.0F)
                .texOffs(462, 204).addBox(-3.0F, -4.0F, -11.0F, 6.0F, 8.0F, 22.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "piece_31", "", CubeListBuilder.create()
                .texOffs(796, 233).addBox(-3.5F, -2.5F, -11.0F, 7.0F, 5.0F, 22.0F)
                .texOffs(796, 204).addBox(-2.5F, -3.5F, -11.0F, 5.0F, 7.0F, 22.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        part(made, "flipper_l", "piece_5", CubeListBuilder.create()
                .texOffs(442, 285).addBox(0.0F, -1.5F, -5.0F, 6.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(12.5F, 4.2F, 0.0F,
                0.0F, -0.5236F, 0.384F));
        part(made, "flipper_web_l", "flipper_l", CubeListBuilder.create()
                .texOffs(354, 258).addBox(0.0F, -0.5F, -2.0F, 26.0F, 1.0F, 14.0F),
                PartPose.offsetAndRotation(5.0F, 0.0F, -3.0F,
                0.0F, -0.1396F, 0.0F));
        part(made, "hind_l", "piece_17", CubeListBuilder.create()
                .texOffs(354, 286).addBox(0.0F, -1.5F, -5.0F, 6.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(8.5F, 3.0F, 0.0F,
                0.0F, -0.5236F, 0.384F));
        part(made, "hind_web_l", "hind_l", CubeListBuilder.create()
                .texOffs(80, 276).addBox(0.0F, -0.5F, -2.0F, 16.0F, 1.0F, 10.0F),
                PartPose.offsetAndRotation(5.0F, 0.0F, -3.0F,
                0.0F, -0.1396F, 0.0F));
        part(made, "flipper_r", "piece_5", CubeListBuilder.create()
                .texOffs(468, 286).addBox(-6.0F, -1.5F, -5.0F, 6.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(-12.5F, 4.2F, 0.0F,
                0.0F, 0.5236F, -0.384F));
        part(made, "flipper_web_r", "flipper_r", CubeListBuilder.create()
                .texOffs(598, 260).addBox(-26.0F, -0.5F, -2.0F, 26.0F, 1.0F, 14.0F),
                PartPose.offsetAndRotation(-5.0F, 0.0F, -3.0F,
                0.0F, 0.1396F, 0.0F));
        part(made, "hind_r", "piece_17", CubeListBuilder.create()
                .texOffs(742, 286).addBox(-6.0F, -1.5F, -5.0F, 6.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(-8.5F, 3.0F, 0.0F,
                0.0F, 0.5236F, -0.384F));
        part(made, "hind_web_r", "hind_r", CubeListBuilder.create()
                .texOffs(390, 285).addBox(-16.0F, -0.5F, -2.0F, 16.0F, 1.0F, 10.0F),
                PartPose.offsetAndRotation(-5.0F, 0.0F, -3.0F,
                0.0F, 0.1396F, 0.0F));
        part(made, "tail", "piece_31", CubeListBuilder.create()
                .texOffs(0, 259).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 12.0F)
                .texOffs(966, 286).addBox(-0.5F, -0.5F, 12.0F, 1.0F, 1.0F, 6.0F),
                PartPose.offset(0.0F, 0.0F, 6.0F));
        part(made, "tail_up", "tail", CubeListBuilder.create()
                .texOffs(68, 170).addBox(-0.5F, -7.0F, 0.0F, 1.0F, 9.0F, 26.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F,
                0.5236F, 0.0F, 0.0F));
        part(made, "tail_down", "tail", CubeListBuilder.create()
                .texOffs(978, 199).addBox(-0.5F, -2.0F, 0.0F, 1.0F, 9.0F, 20.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F,
                -0.5236F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 1024, 512);
    }
    // gen:end
}
