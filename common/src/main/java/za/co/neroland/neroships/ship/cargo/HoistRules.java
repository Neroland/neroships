package za.co.neroland.neroships.ship.cargo;

import za.co.neroland.neroships.ship.berth.Berth;

/** Where a Cargo Hoist reaches and how long a cargo handoff goes on. Pure. */
public final class HoistRules {

    /** How far from a berth's water, over the ground, a hoist still serves it. */
    public static final int REACH = 8;
    /** How far above or below the Berth Marker a hoist may stand. */
    public static final int REACH_UP = 12;
    /** Ticks between two lifts. */
    public static final int LIFT_TICKS = 20;
    /** Lifts in a row that move nothing before the handoff is over. */
    public static final int PATIENCE = 5;

    private HoistRules() {
    }

    /** Whether a hoist at {@code (x, y, z)} serves the berth {@code r} whose marker stands at height {@code markerY}. */
    public static boolean serves(Berth.Rect r, int markerY, int x, int y, int z) {
        int dx = Math.max(0, Math.max(r.minX() - x, x - r.maxX()));
        int dz = Math.max(0, Math.max(r.minZ() - z, z - r.maxZ()));
        return Math.max(dx, dz) <= REACH && Math.abs(y - markerY) <= REACH_UP;
    }

    /** How many lifts in a row have moved nothing; a hoist held by redstone keeps the count where it was. */
    public static int idle(int before, long moved, boolean held) {
        return moved > 0 ? 0 : held ? before : before + 1;
    }

    /** Whether the handoff is over: nothing has moved for {@link #PATIENCE} lifts. */
    public static boolean done(int idle) {
        return idle >= PATIENCE;
    }
}
