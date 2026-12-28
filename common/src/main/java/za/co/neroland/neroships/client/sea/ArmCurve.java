package za.co.neroland.neroships.client.sea;

import za.co.neroland.neroships.entity.GrasperArm;

/**
 * The line a Grasper's arm lies along: {@value #JOINTS} evenly spaced points from below the water to the tip, in
 * blocks from the arm's foot along the world's axes. The arm never stretches: every act bends the same length.
 */
final class ArmCurve {

    static final int JOINTS = 17;
    /** How much of the arm always stays under water. */
    static final double ROOT = 1.5;
    static final double STEP = (GrasperArm.LENGTH + ROOT) / (JOINTS - 1);
    /** Ticks an arm takes to come up, and to go under. */
    static final double RISE_TICKS = 24;
    static final double SINK_TICKS = 24;
    /** Ticks into the slam at which the raised arm starts down. */
    private static final double WHIP = GrasperArm.SLAM_TICKS - 7;

    private ArmCurve() {
    }

    /**
     * @param ticks since the act began
     * @param age   in ticks, for the endless swaying
     * @param own   0 to 1, different for every arm, so that no two sway in step
     * @param reach from the foot to where the tip goes
     */
    static double[][] at(GrasperArm.Act act, double ticks, double age, double own, double[] reach) {
        return switch (act) {
            case RISE -> sunk(sway(age, own, reach, 1 - Aim.ease(ticks / RISE_TICKS)), 1 - Aim.ease(ticks / RISE_TICKS));
            case SWAY -> sway(age, own, reach, 0);
            case HOLD -> squeeze(over(reach, own, 0), age, own);
            case SLAM -> slam(ticks, age, own, reach);
            case SINK -> sunk(sway(age, own, reach, Aim.ease(ticks / SINK_TICKS)), Aim.ease(ticks / SINK_TICKS));
        };
    }

    /** {@code to} as it takes over from {@code from}: {@code t} runs from 0 to 1. */
    static double[][] blend(double[][] from, double[][] to, double t) {
        double[][] out = new double[JOINTS][];
        for (int i = 0; i < JOINTS; i++) {
            out[i] = Aim.mix(from[i], to[i], t);
        }
        return even(out);
    }

    /** Level, from the foot towards {@code reach}; an arm with nothing to reach for looks its own way. */
    static double[] towards(double[] reach, double own) {
        double[] level = {reach[0], 0, reach[2]};
        double turn = own * Math.PI * 2;
        return Aim.length(level) < 0.05 ? new double[] {Math.cos(turn), 0, Math.sin(turn)} : Aim.unit(level);
    }

    /** Standing in the water, leaning and curling this way and that; {@code curl} 1 rolls the tip right in. */
    private static double[][] sway(double age, double own, double[] reach, double curl) {
        double[] h = towards(reach, own);
        double[] side = {-h[2], 0, h[0]};
        double phase = own * 40;
        double[][] out = new double[JOINTS][];
        out[0] = new double[] {0, -ROOT, 0};
        for (int i = 1; i < JOINTS; i++) {
            double u = i / (JOINTS - 1.0);
            double lean = 0.30 * Math.sin(age * 0.045 + phase) * u - 0.16 + 0.85 * Math.sin(age * 0.07 + phase - u * 3.4) * u
                    + (0.95 + 0.5 * Math.sin(age * 0.05 + phase * 2)) * Math.pow(u, 3) * 2.1 + curl * 3.0 * u * u;
            double roll = 0.62 * Math.sin(age * 0.055 + phase * 1.7 - u * 2.6) * u;
            double up = Math.cos(lean) * Math.cos(roll);
            double on = Math.sin(lean) * Math.cos(roll);
            double off = Math.sin(roll);
            out[i] = new double[] {out[i - 1][0] + STEP * (h[0] * on + side[0] * off), out[i - 1][1] + STEP * up,
                out[i - 1][2] + STEP * (h[2] * on + side[2] * off)};
        }
        return out;
    }

    /** Up out of the water and over, coming down with the tip at {@code reach}; {@code flat} 1 comes in level. */
    private static double[][] over(double[] reach, double own, double flat) {
        double[] foot = {0, -ROOT, 0};
        double whole = STEP * (JOINTS - 1);
        double[] h = {reach[0], 0, reach[2]};
        // Over a tip near its foot the arm opens into a loop, or it would fold flat.
        double[] way = towards(reach, own);
        double loop = 0.3 * Math.max(0, 1 - Aim.length(h) / 4);
        double lo = 0;
        double hi = whole * 2;
        double[][] dense = null;
        for (int turn = 0; turn < 24; turn++) {
            double arch = (lo + hi) / 2;
            dense = bend(foot, new double[] {h[0] * 0.05 - way[0] * loop * arch, foot[1] + arch, h[2] * 0.05 - way[2] * loop * arch},
                    new double[] {reach[0] - h[0] * 0.3 * flat + way[0] * loop * arch, reach[1] + arch * (1 - 0.45 * flat),
                        reach[2] - h[2] * 0.3 * flat + way[2] * loop * arch},
                    reach);
            double length = 0;
            for (int i = 1; i < dense.length; i++) {
                length += Aim.length(Aim.minus(dense[i], dense[i - 1], 1));
            }
            if (length < whole) {
                lo = arch;
            } else {
                hi = arch;
            }
        }
        return pull(along(dense), reach);
    }

    private static double[][] bend(double[] a, double[] b, double[] c, double[] d) {
        double[][] out = new double[65][3];
        for (int i = 0; i < out.length; i++) {
            double t = i / (out.length - 1.0);
            double s = 1 - t;
            for (int k = 0; k < 3; k++) {
                out[i][k] = s * s * s * a[k] + 3 * s * s * t * b[k] + 3 * s * t * t * c[k] + t * t * t * d[k];
            }
        }
        return out;
    }

    /** The joints, set out one {@link #STEP} apart along {@code line}, going straight on past its end. */
    private static double[][] along(double[][] line) {
        double[][] out = new double[JOINTS][];
        out[0] = line[0];
        int at = 1;
        double[] from = line[0];
        for (int i = 1; i < JOINTS; i++) {
            double left = STEP;
            while (at < line.length && Aim.length(Aim.minus(line[at], from, 1)) < left) {
                left -= Aim.length(Aim.minus(line[at], from, 1));
                from = line[at++];
            }
            double[] on = at < line.length ? Aim.minus(line[at], from, 1)
                    : Aim.minus(line[line.length - 1], line[line.length - 2], 1);
            from = Aim.minus(from, Aim.unit(on), -left);
            out[i] = from;
        }
        return out;
    }

    /** A holding arm works its grip: a slow ripple that leaves the foot and the tip where they are. */
    private static double[][] squeeze(double[][] arm, double age, double own) {
        double[] tip = arm[JOINTS - 1];
        double[] h = towards(tip, own);
        for (int i = 1; i < JOINTS - 1; i++) {
            double u = i / (JOINTS - 1.0);
            double off = 0.32 * Math.sin(Math.PI * u) * Math.sin(age * 0.09 + own * 40 - u * 7);
            arm[i] = new double[] {arm[i][0] - h[2] * off, arm[i][1], arm[i][2] + h[0] * off};
        }
        return pull(even(arm), tip);
    }

    private static double[][] slam(double ticks, double age, double own, double[] reach) {
        double[] h = towards(reach, own);
        // Drawn up and back, the tip trailing behind, shaking with the strain.
        double wind = Aim.ease(ticks / (WHIP - 3));
        double[][] back = new double[JOINTS][];
        back[0] = new double[] {0, -ROOT, 0};
        for (int i = 1; i < JOINTS; i++) {
            double u = i / (JOINTS - 1.0);
            double lean = -wind * (0.12 + 0.95 * u * u) + (1 - wind) * 0.3 * u + 0.03 * wind * Math.sin(age * 1.3 + u * 5);
            back[i] = new double[] {back[i - 1][0] + STEP * h[0] * Math.sin(lean), back[i - 1][1] + STEP * Math.cos(lean),
                back[i - 1][2] + STEP * h[2] * Math.sin(lean)};
        }
        double t = (ticks - WHIP) / (GrasperArm.SLAM_TICKS - WHIP);
        if (t <= 0) {
            return back;
        }
        double[][] down = over(reach, own, 1);
        if (t >= 1) {
            return down;
        }
        double[][] out = new double[JOINTS][];
        for (int i = 0; i < JOINTS; i++) {                                 // the foot leads and the tip follows
            double u = i / (JOINTS - 1.0);
            double k = Math.max(0, Math.min(1, t * 1.5 - 0.5 * u));
            out[i] = Aim.mix(back[i], down[i], Math.pow(k, 1.6));
            out[i][1] += Math.sin(Math.PI * k) * 2.5 * u;                  // over the top, not through the foot
        }
        return even(out);
    }

    private static double[][] sunk(double[][] arm, double by) {
        double depth = by * (GrasperArm.LENGTH + 2);
        for (double[] p : arm) {
            p[1] -= depth;
        }
        return arm;
    }

    /** The same bends with every joint one {@link #STEP} from the last. */
    private static double[][] even(double[][] arm) {
        double[][] out = new double[JOINTS][];
        out[0] = arm[0];
        for (int i = 1; i < JOINTS; i++) {
            out[i] = Aim.minus(out[i - 1], Aim.unit(Aim.minus(arm[i], arm[i - 1], 1)), -STEP);
        }
        return out;
    }

    /** Draws the tip to {@code tip}, as near as it reaches, with every joint one {@link #STEP} from the last. */
    private static double[][] pull(double[][] arm, double[] tip) {
        double[] foot = arm[0];
        for (int turn = 0; turn < 12; turn++) {
            arm[JOINTS - 1] = tip;
            for (int i = JOINTS - 2; i >= 0; i--) {
                arm[i] = Aim.minus(arm[i + 1], Aim.unit(Aim.minus(arm[i], arm[i + 1], 1)), -STEP);
            }
            arm[0] = foot;
            for (int i = 1; i < JOINTS; i++) {
                arm[i] = Aim.minus(arm[i - 1], Aim.unit(Aim.minus(arm[i], arm[i - 1], 1)), -STEP);
            }
        }
        return arm;
    }
}
