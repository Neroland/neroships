package za.co.neroland.neroships.client.sea;

import net.minecraft.client.model.geom.ModelPart;

/**
 * Puts a model part at a place in the world and points it somewhere: for the long creatures, whose parts lie along a
 * curve. Vectors are {@code double[3]} in blocks from the entity's feet, along the world's axes.
 */
final class Aim {

    /** Where vanilla puts the entity's feet in model space (24 texels, and its own nudge of 0.001 blocks). */
    private static final double FEET = 24.016;

    private Aim() {
    }

    /** Sets {@code part}'s place and turns it so that its front (-z) looks along {@code front} and its top along {@code up}. */
    static void place(ModelPart part, double[] at, double[] front, double[] up) {
        part.setPos((float) (-at[0] * 16), (float) (FEET - at[1] * 16), (float) (at[2] * 16));
        // Model space is the world turned half round its z axis; the columns below are the part's own x, y and z.
        double[] z = {front[0], front[1], -front[2]};
        double[] y = {up[0], up[1], -up[2]};
        z = unit(z);
        y = unit(minus(y, z, dot(y, z)));
        double[] x = cross(y, z);
        // The part turns by x, then y, then z: read the three angles back out of the matrix.
        double sin = Math.max(-1, Math.min(1, -x[2]));
        part.yRot = (float) Math.asin(sin);
        if (Math.abs(sin) < 0.999999) {
            part.xRot = (float) Math.atan2(y[2], z[2]);
            part.zRot = (float) Math.atan2(x[1], x[0]);
        } else {
            part.xRot = (float) Math.atan2(-z[1], y[1]);
            part.zRot = 0;
        }
    }

    static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    static double[] cross(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    /** {@code a - b * by}. */
    static double[] minus(double[] a, double[] b, double by) {
        return new double[] {a[0] - b[0] * by, a[1] - b[1] * by, a[2] - b[2] * by};
    }

    static double[] mix(double[] a, double[] b, double t) {
        return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
    }

    static double length(double[] a) {
        return Math.sqrt(dot(a, a));
    }

    /** {@code a} at length 1; straight up when it has no length. */
    static double[] unit(double[] a) {
        double l = length(a);
        return l < 1.0e-9 ? new double[] {0, 1, 0} : new double[] {a[0] / l, a[1] / l, a[2] / l};
    }

    /** 0 to 1, starting and ending gently. */
    static double ease(double t) {
        double k = Math.max(0, Math.min(1, t));
        return k * k * (3 - 2 * k);
    }
}
