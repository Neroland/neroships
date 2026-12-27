package za.co.neroland.neroships.client.sea;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import org.joml.Matrix3f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import net.minecraft.client.model.geom.ModelPart;

import za.co.neroland.neroships.entity.Corsair;
import za.co.neroland.neroships.entity.GrasperArm;
import za.co.neroland.neroships.entity.Tidewyrm;

/**
 * Poses every sea creature without a game. The poses are also written to {@code build/sea-poses} for
 * {@code tools/preview_sea_models.py}, which draws them.
 */
class SeaRigTest {

    /** A part's rotation and place in model space, and whether it is drawn. */
    private record Placed(Matrix3f turn, Vector3f at, boolean shown) {
    }

    private final StringBuilder out = new StringBuilder();

    private static String[] names(SeaKind kind) {
        return switch (kind) {
            case CORSAIR -> SeaModels.CORSAIR_PARTS;
            case RAZORFIN -> SeaModels.RAZORFIN_PARTS;
            case GRASPER -> SeaModels.GRASPER_PARTS;
            case GRASPER_ARM -> SeaModels.GRASPER_ARM_PARTS;
            case TIDEWYRM -> SeaModels.TIDEWYRM_PARTS;
        };
    }

    private Map<String, Placed> pose(SeaKind kind, String title, String view, String water, Consumer<SeaPose> how) {
        SeaRig rig = kind.bake();
        SeaPose p = new SeaPose();
        p.age = 37;
        how.accept(p);
        rig.pose(p);
        String model = kind.name().toLowerCase(Locale.ROOT);
        String sheet = kind == SeaKind.GRASPER && p.roused ? "grasper_angry" : model;
        out.append("pose ").append(model).append('/').append(title).append(' ').append(model).append(' ').append(sheet)
                .append(' ').append(view).append(' ').append(water).append('\n');
        Map<String, Placed> placed = new HashMap<>();
        placed.put("", new Placed(new Matrix3f(), new Vector3f(), true));
        String[] names = names(kind);
        for (int i = 0; i < names.length; i += 2) {
            ModelPart part = rig.part(names[i]);
            Placed on = placed.get(names[i + 1]);
            Vector3f at = on.turn().transform(new Vector3f(part.x, part.y, part.z)).add(on.at());
            Matrix3f turn = new Matrix3f(on.turn()).rotateZYX(part.zRot, part.yRot, part.xRot)
                    .scale(part.xScale, part.yScale, part.zScale);
            assertTrue(at.isFinite() && turn.isFinite(), title + ": " + names[i] + " is nowhere");
            Placed here = new Placed(turn, at, on.shown() && part.visible);
            placed.put(names[i], here);
            out.append("part ").append(names[i]);
            for (int row = 0; row < 3; row++) {
                for (int column = 0; column < 3; column++) {
                    out.append(' ').append(turn.get(column, row));
                }
            }
            out.append(' ').append(at.x).append(' ').append(at.y).append(' ').append(at.z).append(' ')
                    .append(here.shown() ? 1 : 0).append('\n');
        }
        return placed;
    }

    private static double[] world(Vector3f model) {
        return new double[] {-model.x / 16, (24.016 - model.y) / 16, model.z / 16};
    }

    @Test
    void everyCreatureTakesEveryPose() throws IOException {
        for (Corsair.Role role : Corsair.Role.values()) {
            String name = role.name().toLowerCase(Locale.ROOT);
            Map<String, Placed> placed = pose(SeaKind.CORSAIR, name, "front", "-", p -> p.role = role);
            for (Corsair.Role other : Corsair.Role.values()) {
                assertEquals(other == role, placed.get(other.name().toLowerCase(Locale.ROOT) + "_cutlass_tip").shown());
            }
            pose(SeaKind.CORSAIR, name + "-walk", "side", "-", p -> {
                p.role = role;
                p.walkPos = 2.4;
                p.walkSpeed = 0.9;
            });
            pose(SeaKind.CORSAIR, name + "-ready", "front", "-", p -> {
                p.role = role;
                p.roused = true;
                p.headYaw = -0.3;
            });
            pose(SeaKind.CORSAIR, name + "-raise", "front", "-", p -> {
                p.role = role;
                p.roused = true;
                p.attack = 0.26;
            });
            pose(SeaKind.CORSAIR, name + "-strike", "side", "-", p -> {
                p.role = role;
                p.roused = true;
                p.attack = 0.55;
            });
            pose(SeaKind.CORSAIR, name + "-back", "back", "-", p -> p.role = role);
        }
        for (String view : new String[] {"front", "side", "back"}) {
            pose(SeaKind.RAZORFIN, "swim-" + view, view, "-", p -> p.inWater = true);
            pose(SeaKind.RAZORFIN, "charge-" + view, view, "-", p -> {
                p.inWater = true;
                p.roused = true;
                p.age = 39;
            });
        }
        pose(SeaKind.RAZORFIN, "stranded", "front", "-", p -> { });
        for (String view : new String[] {"front", "side", "back", "face"}) {
            pose(SeaKind.GRASPER, "calm-" + view, view, "-", p -> { });
            pose(SeaKind.GRASPER, "angry-" + view, view, "-", p -> p.roused = true);
        }
        pose(SeaKind.GRASPER, "afloat", "far", "0", p -> p.roused = true);
        write("creatures");
    }

    private void write(String name) throws IOException {
        Path file = Path.of("build", "sea-poses", name + ".txt");
        Files.createDirectories(file.getParent());
        Files.writeString(file, out);
    }

    @Test
    void theArmKeepsItsLengthAndItsTipGetsThere() throws IOException {
        double[][] reaches = {{5, 1.5, 2}, {-7, 3, 0}, {2, 0.5, -1}, {0, 6, 0}, {30, 0, 0}};
        for (GrasperArm.Act act : GrasperArm.Act.values()) {
            for (double[] reach : reaches) {
                for (double ticks = 0; ticks < 60; ticks += 0.5) {
                    double[][] line = ArmCurve.at(act, ticks, 100 + ticks, 0.37, reach);
                    assertEquals(ArmCurve.JOINTS, line.length);
                    for (int i = 1; i < line.length; i++) {
                        assertEquals(ArmCurve.STEP, Aim.length(Aim.minus(line[i], line[i - 1], 1)), 0.03,
                                act + " at " + ticks + " joint " + i);
                    }
                    boolean there = act == GrasperArm.Act.HOLD || act == GrasperArm.Act.SLAM && ticks >= GrasperArm.SLAM_TICKS;
                    if (there && reach[0] < 20) {
                        double off = Aim.length(Aim.minus(line[ArmCurve.JOINTS - 1], reach, 1));
                        assertTrue(off < 0.3, act + " misses by " + off);
                    }
                    if (act == GrasperArm.Act.SINK && ticks >= ArmCurve.SINK_TICKS) {
                        for (double[] p : line) {
                            assertTrue(p[1] < 0, "a sunk arm shows");
                        }
                    }
                }
            }
        }
        double[] reach = {6, 1.2, -1.5};
        for (GrasperArm.Act act : GrasperArm.Act.values()) {
            for (double ticks : act == GrasperArm.Act.SLAM ? new double[] {14, 21, 24} : new double[] {12, 50}) {
                if (act == GrasperArm.Act.SINK && ticks > 20) {
                    continue;
                }
                Map<String, Placed> placed = pose(SeaKind.GRASPER_ARM, act.name().toLowerCase(Locale.ROOT) + "-" + (int) ticks, "far", "24", p -> {
                    p.age = 100 + ticks;
                    p.line = ArmCurve.at(act, ticks, p.age, 0.37, reach);
                    p.towards = ArmCurve.towards(reach, 0.37);
                });
                if (act == GrasperArm.Act.HOLD) {                          // its suckers face the ship, under the arch
                    Vector3f suckers = placed.get("seg_2").turn().transform(new Vector3f(0, 1, 0));
                    assertTrue(-suckers.x * reach[0] + suckers.z * reach[2] > 0, "the suckers face away");
                }
            }
        }
        write("arm");
    }

    /** A wyrm that swam a rising curve, ended in {@code act}. */
    private static void swim(SeaPose p, Tidewyrm.Act act, double ticks, double height, double rear) {
        p.wyrm = act;
        p.actTicks = ticks;
        p.line = new double[Tidewyrm.SEGMENTS + 1][];
        double x = 0;
        double z = 0;
        double way = 0;
        for (int n = 0; n < p.line.length; n++) {
            double lift = height * Math.pow(Math.max(0, 1 - n / 7.0), 2) + Math.sin(n * 0.9) * rear;
            double[] at = {x, 1.75 + lift, z};
            if (n > 0) {                                                   // as far apart as the entity's own segments
                at = Aim.minus(p.line[n - 1], Aim.unit(Aim.minus(at, p.line[n - 1], 1)), -Tidewyrm.SPACING);
            }
            p.line[n] = at;
            x = at[0] + Math.sin(way);
            z = at[2] + Math.cos(way);
            way += 0.13;
        }
    }

    @Test
    void theWyrmFollowsItsLine() throws IOException {
        for (Tidewyrm.Act act : Tidewyrm.Act.values()) {
            double ticks = act == Tidewyrm.Act.SPIT ? 18 : 40;
            double height = act == Tidewyrm.Act.SPIT ? 6 : act == Tidewyrm.Act.BREACH ? 9 : act == Tidewyrm.Act.DIVE ? -6 : 1;
            String name = act.name().toLowerCase(Locale.ROOT);
            Map<String, Placed> placed = pose(SeaKind.TIDEWYRM, name, "far", "10", p -> {
                swim(p, act, ticks, height, 1.0);
                p.look = act == Tidewyrm.Act.BREACH ? new double[] {0, 0.8, -0.6} : new double[] {0, 0, -1};
            });
            assertEquals(0, Aim.length(Aim.minus(world(placed.get("head").at()), new double[] {0, 1.75 + height, 0}, 1)), 0.02);
            Vector3f nose = placed.get("head").turn().transform(new Vector3f(0, 0, -1));
            assertTrue(-nose.z < 0.99 || act != Tidewyrm.Act.BREACH);
            assertTrue(nose.z < 0, name + ": the head looks back");
            assertEquals(act == Tidewyrm.Act.SPIT, placed.get("brine").shown());
            if (act == Tidewyrm.Act.CIRCLE) {
                Vector3f top = placed.get("head").turn().transform(new Vector3f(0, -1, 0));
                assertTrue(top.y < -0.8, "the head is not upright");
            }
        }
        for (String view : new String[] {"front", "side", "back"}) {        // the head and neck from close by
            pose(SeaKind.TIDEWYRM, "head-" + view, view, "-", p -> swim(p, Tidewyrm.Act.SPIT, 12, 3, 0));
        }
        write("wyrm");
    }
}
