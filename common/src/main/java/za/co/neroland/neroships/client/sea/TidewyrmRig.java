package za.co.neroland.neroships.client.sea;

import net.minecraft.client.model.geom.ModelPart;

import za.co.neroland.neroships.entity.Tidewyrm;

/** The Tidewyrm: a head that looks where it is going, and a body drawn along the way the head went. */
final class TidewyrmRig extends SeaRig {

    /** Pieces of body, two to each of the entity's segments, so that it bends smoothly. */
    static final int PIECES = Tidewyrm.SEGMENTS * 2;

    private final ModelPart head = part("head");
    private final ModelPart jaw = part("jaw");
    private final ModelPart brine = part("brine");

    TidewyrmRig(ModelPart root) {
        super(root, SeaModels.TIDEWYRM_PARTS);
    }

    @Override
    void pose(SeaPose p) {
        if (p.line.length <= Tidewyrm.SEGMENTS) {
            return;
        }
        boolean slain = p.wyrm == Tidewyrm.Act.SLAIN;
        double limp = slain ? Aim.ease(p.actTicks / 40) : p.death;
        double[] sky = {0, 1, 0};
        double[] on = Aim.unit(Aim.minus(p.line[0], point(p, 0.5), 1));
        double heed = slain ? 0 : p.wyrm == Tidewyrm.Act.SPIT ? 0.85 : 0.5;
        double[] front = Aim.dot(on, p.look) < -0.4 ? on : Aim.unit(Aim.mix(on, Aim.unit(p.look), heed));
        double[] up = over(front, sky, sky);
        Aim.place(head, p.line[0], front, rolled(up, front, limp * 2.4));
        for (int n = 0; n < PIECES; n++) {
            double at = (n + 1) * 0.5;
            double[] way = Aim.unit(Aim.minus(point(p, at - 0.25), point(p, at + 0.25), 1));
            up = over(way, up, sky);
            Aim.place(part("piece_" + n), point(p, at), way, rolled(up, way, limp * (2.4 + n * 0.05)));
        }
        double spit = p.wyrm == Tidewyrm.Act.SPIT ? spit(p.actTicks) : 0;
        double rush = p.wyrm == Tidewyrm.Act.RAM || p.wyrm == Tidewyrm.Act.BREACH ? Aim.ease(p.actTicks / 8) : 0;
        double idle = Math.sin(p.age * 0.06);
        double gape = 0.10 + 0.05 * idle + 0.75 * spit + 0.42 * rush + 0.5 * limp;
        jaw.xRot += (float) gape;
        // The skull tips back as the jaw drops, so the mouth opens both ways.
        head.xRot += (float) (Math.cos(head.zRot) * -0.25 * spit);

        double ball = p.wyrm == Tidewyrm.Act.SPIT && p.actTicks < Tidewyrm.SPIT_TICKS
                ? Aim.ease((p.actTicks - 4) / (Tidewyrm.SPIT_TICKS - 5)) : 0;
        brine.visible = ball > 0.02;
        brine.xScale = brine.yScale = brine.zScale = (float) Math.max(0.02, ball);
        brine.y += (float) (gape * 5);
        turn(brine, p.age * 0.31, p.age * 0.47, 0);

        // Crest and frills: up and wide when it spits, laid back when it rushes or lies dead.
        double show = 0.25 * idle * (1 - spit) * 0.4 + 0.30 * spit - 0.75 * rush - 0.85 * limp;
        part("crest").xRot += (float) (show > 0 ? show : show * 0.8);
        for (int k = -1; k <= 1; k += 2) {
            String s = k > 0 ? "l" : "r";
            turn(part("crest_" + s), show * 0.8, 0, k * (0.25 * spit + 0.08 * idle));
            turn(part("frill_" + s), 0, k * (0.55 * show + 0.06 * Math.sin(p.age * 0.11)), 0);
            turn(part("barbel_" + s), 0.15 * Math.sin(p.age * 0.08 + k), k * 0.12 * Math.sin(p.age * 0.06), 0);
            turn(part("barbel_tip_" + s), 0.3 * Math.sin(p.age * 0.08 + k - 1), k * 0.25 * Math.sin(p.age * 0.06 - 1), 0);
            double row = Math.sin(p.age * 0.10 + (k > 0 ? 0 : 0.5)) * (1 - limp);
            fin(part("flipper_" + s), part("flipper_web_" + s), k, row, rush);
            fin(part("hind_" + s), part("hind_web_" + s), k, Math.sin(p.age * 0.10 - 1.4), rush);
        }
        double fan = Math.sin(p.age * 0.13);
        turn(part("tail"), 0.12 * fan, 0.10 * Math.sin(p.age * 0.09), 0);
        turn(part("tail_up"), 0.10 * fan, 0, 0);
        turn(part("tail_down"), 0.10 * fan, 0, 0);
    }

    /** How far the mouth is open for a spit: wide at {@link Tidewyrm#SPIT_TICKS}, then closing. */
    private static double spit(double ticks) {
        return Aim.ease(ticks / (Tidewyrm.SPIT_TICKS - 4)) * (1 - Aim.ease((ticks - Tidewyrm.SPIT_TICKS - 4) / 14));
    }

    private static void fin(ModelPart arm, ModelPart web, int k, double row, double back) {
        turn(arm, 0.15 * row, k * (0.12 * row - 0.55 * back), k * 0.30 * row);
        turn(web, 0, 0, k * 0.22 * row);
    }

    /** The last piece's top carried on to a piece that points {@code way}, drawn back to the sky where it can be. */
    private static double[] over(double[] way, double[] last, double[] sky) {
        double[] up = Aim.mix(last, sky, 0.35 * (1 - Math.abs(way[1])));
        double[] flat = Aim.minus(up, way, Aim.dot(up, way));
        if (Aim.length(flat) < 0.05) {
            flat = new double[] {-way[0], 0.01, -way[2]};
            flat = Aim.length(flat) < 0.05 ? new double[] {0, 0, 1} : Aim.minus(flat, way, Aim.dot(flat, way));
        }
        return Aim.unit(flat);
    }

    private static double[] rolled(double[] up, double[] way, double by) {
        return Aim.minus(Aim.mix(new double[3], up, Math.cos(by)), Aim.cross(way, up), -Math.sin(by));
    }

    /** A smooth line through the segments' middles, {@code at} segments behind the head, with a swimmer's sway. */
    private static double[] point(SeaPose p, double at) {
        int last = p.line.length - 1;
        int i = (int) Math.max(0, Math.min(last - 1, Math.floor(at)));
        double t = at - i;
        double[] a = p.line[Math.max(0, i - 1)];
        double[] b = p.line[i];
        double[] c = p.line[i + 1];
        double[] d = p.line[Math.min(last, i + 2)];
        double[] out = new double[3];
        for (int k = 0; k < 3; k++) {
            out[k] = 0.5 * (2 * b[k] + (c[k] - a[k]) * t + (2 * a[k] - 5 * b[k] + 4 * c[k] - d[k]) * t * t
                    + (3 * b[k] - a[k] - 3 * c[k] + d[k]) * t * t * t);
        }
        double[] side = Aim.unit(new double[] {c[2] - b[2], 0, b[0] - c[0]});
        double sway = p.wyrm == Tidewyrm.Act.SLAIN ? 0 : 0.28 * Math.min(1, at / 5) * Math.sin(p.age * 0.13 - at * 0.75);
        return Aim.minus(out, side, -sway * (1 - Math.abs(side[1])));
    }
}
