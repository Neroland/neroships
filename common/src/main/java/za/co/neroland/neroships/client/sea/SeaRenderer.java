package za.co.neroland.neroships.client.sea;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

//? if <1.21.2 {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
*///?}
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.entity.Corsair;
import za.co.neroland.neroships.entity.Grasper;
import za.co.neroland.neroships.entity.GrasperArm;
import za.co.neroland.neroships.entity.Razorfin;
import za.co.neroland.neroships.entity.Tidewyrm;

/**
 * Draws the corsair and the sea monsters. It reads a {@link SeaPose} off the entity each frame; the arm and the
 * wyrm reach far outside their hitboxes, so what is culled is a box round what is really drawn.
 */
//? if >=1.21.2 {
public final class SeaRenderer extends MobRenderer<Mob, SeaRenderState, SeaModel> {
//?} else {
/*public final class SeaRenderer extends MobRenderer<Mob, SeaModel> {
*///?}

    /** Ticks an arm takes to pass from the bends of one act into those of the next. */
    private static final double TAKE_OVER = 8;

    private final SeaKind kind;
    private final Identifier sheet;
    private final Identifier glow;
    private final Identifier angry = sheet("grasper_angry");
    private final Identifier angryGlow = sheet("grasper_angry_glow");
    /** How each arm lay when it was last drawn. Render thread only; an entry goes with its arm. */
    private final Map<GrasperArm, ArmMemory> arms = new WeakHashMap<>();

    private static final class ArmMemory {
        private GrasperArm.Act act;
        private double[][] last;
        private double[][] from;
    }

    public SeaRenderer(EntityRendererProvider.Context context, SeaKind kind) {
        super(context, new SeaModel(kind.bake()), kind.shadow);
        this.kind = kind;
        String name = kind.name().toLowerCase(Locale.ROOT);
        this.sheet = sheet(name);
        this.glow = sheet(name + "_glow");
        if (kind.glows) {
            addLayer(new SeaGlowLayer(this, sea -> kind == SeaKind.GRASPER && sea.roused ? angryGlow : glow));
        }
    }

    private static Identifier sheet(String name) {
        return Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, "textures/entity/" + name + ".png");
    }

    private Identifier sheetOf(SeaPose sea) {
        return kind == SeaKind.GRASPER && sea.roused ? angry : sheet;
    }

    private SeaPose read(Mob entity, float partial) {
        SeaPose p = new SeaPose();
        p.age = entity.tickCount + partial;
        p.walkPos = entity.walkAnimation.position(partial);
        p.walkSpeed = entity.walkAnimation.speed(partial);
        double turned = Mth.wrapDegrees(Mth.rotLerp(partial, entity.yHeadRotO, entity.yHeadRot)
                - Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot));
        p.headYaw = Math.toRadians(Math.max(-75, Math.min(75, turned)));
        p.headPitch = Math.toRadians(entity.getViewXRot(partial));
        //? if >=26.3 {
        p.attack = entity.getSwingAnimation(partial);
        //?} else {
        /*p.attack = entity.getAttackAnim(partial);
        *///?}
        p.death = entity.deathTime > 0 ? Math.min(1, (entity.deathTime + partial) / 20) : 0;
        p.inWater = entity.isInWater();
        p.roused = entity.isAggressive();
        if (entity instanceof Corsair corsair) {
            p.role = corsair.role();
        } else if (entity instanceof Razorfin fish) {
            p.roused = fish.charging();
        } else if (entity instanceof Grasper grasper) {
            p.roused = grasper.angry();
        } else if (entity instanceof GrasperArm arm) {
            read(p, arm, partial);
        } else if (entity instanceof Tidewyrm wyrm) {
            p.wyrm = wyrm.act();
            p.actTicks = wyrm.actTicks(partial);
            p.look = array(wyrm.getViewVector(partial));
            Vec3 feet = wyrm.getPosition(partial);
            p.line = new double[Tidewyrm.SEGMENTS + 1][];
            for (int n = 0; n < p.line.length; n++) {
                p.line[n] = array(wyrm.part(n, partial).subtract(feet));
            }
        }
        return p;
    }

    private void read(SeaPose p, GrasperArm arm, float partial) {
        double own = Math.floorMod(arm.getUUID().hashCode(), 1000) / 1000.0;
        double[] reach = array(arm.reach());
        GrasperArm.Act act = arm.act();
        double ticks = arm.actTicks(partial);
        ArmMemory memory = arms.computeIfAbsent(arm, a -> new ArmMemory());
        if (memory.act != act) {
            // The entity's own clock may still count the act before this one for a tick.
            memory.from = memory.last;
            memory.act = act;
        }
        double[][] line = ArmCurve.at(act, ticks, p.age, own, reach);
        if (memory.from != null && ticks < TAKE_OVER) {
            line = ArmCurve.blend(memory.from, line, Aim.ease(ticks / TAKE_OVER));
        } else {
            memory.from = null;
        }
        memory.last = line;
        p.line = new double[line.length][];
        for (int i = 0; i < line.length; i++) {                             // a dead arm slides under
            p.line[i] = new double[] {line[i][0], line[i][1] - p.death * p.death * (GrasperArm.LENGTH + 2), line[i][2]};
        }
        p.towards = ArmCurve.towards(reach, own);
    }

    private static double[] array(Vec3 v) {
        return new double[] {v.x, v.y, v.z};
    }

    /** A box round everything that is drawn. */
    private AABB drawn(Mob entity, float partial, AABB box) {
        if (entity instanceof GrasperArm) {
            double reach = GrasperArm.LENGTH + 2;
            Vec3 foot = entity.getPosition(partial);
            return new AABB(foot.x - reach, foot.y - reach, foot.z - reach, foot.x + reach, foot.y + reach, foot.z + reach);
        }
        if (entity instanceof Tidewyrm wyrm) {
            AABB all = box;
            for (int n = 0; n <= Tidewyrm.SEGMENTS; n++) {
                Vec3 at = wyrm.part(n, partial);
                all = all.minmax(new AABB(at, at));
            }
            return all.inflate(3);
        }
        return kind == SeaKind.CORSAIR ? box.inflate(1) : kind == SeaKind.RAZORFIN ? box.inflate(1.2) : box.inflate(2);
    }

    /** The arm and the wyrm lie along the world's axes; the Grasper sinks when it dies and does not tip over. */
    private boolean turnedHere(PoseStack poseStack, float yaw) {
        if (kind == SeaKind.GRASPER) {
            poseStack.rotateDegrees(Axis.YP, 180 - yaw);
        }
        return kind.laidOut || kind == SeaKind.GRASPER;
    }

    //? if >=26.3 {
    @Override
    protected AABB getBoundingBoxForCulling(Mob entity, float partialTick) {
        return drawn(entity, partialTick, super.getBoundingBoxForCulling(entity, partialTick));
    }
    //?} else if >=1.21.2 {
    /*@Override
    protected AABB getBoundingBoxForCulling(Mob entity) {
        return drawn(entity, 1, super.getBoundingBoxForCulling(entity));
    }
    *///?} else {
    /*@Override
    public boolean shouldRender(Mob entity, Frustum frustum, double camX, double camY, double camZ) {
        return super.shouldRender(entity, frustum, camX, camY, camZ) || entity.shouldRender(camX, camY, camZ)
                && frustum.isVisible(drawn(entity, 1, entity.getBoundingBox()));
    }
    *///?}

    //? if >=1.21.2 {
    @Override
    public SeaRenderState createRenderState() {
        return new SeaRenderState();
    }

    @Override
    public void extractRenderState(Mob entity, SeaRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.sea = read(entity, partialTick);
    }

    @Override
    protected void setupRotations(SeaRenderState state, PoseStack poseStack, float bodyRot, float scale) {
        if (!turnedHere(poseStack, bodyRot)) {
            super.setupRotations(state, poseStack, bodyRot, scale);
        }
    }

    @Override
    public Identifier getTextureLocation(SeaRenderState state) {
        return sheetOf(state.sea);
    }
    //?} else {
    /*@Override
    public void render(Mob entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
            int light) {
        getModel().sea = read(entity, partialTick);
        super.render(entity, entityYaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public Identifier getTextureLocation(Mob entity) {
        return sheetOf(getModel().sea);
    }
    *///?}
    //? if >=1.20.5 && <1.21.2 {
    /*@Override
    protected void setupRotations(Mob entity, PoseStack poseStack, float bob, float bodyRot, float partialTick,
            float scale) {
        if (!turnedHere(poseStack, bodyRot)) {
            super.setupRotations(entity, poseStack, bob, bodyRot, partialTick, scale);
        }
    }
    *///?}
    //? if <1.20.5 {
    /*@Override
    protected void setupRotations(Mob entity, PoseStack poseStack, float bob, float bodyRot, float partialTick) {
        if (!turnedHere(poseStack, bodyRot)) {
            super.setupRotations(entity, poseStack, bob, bodyRot, partialTick);
        }
    }
    *///?}
}
