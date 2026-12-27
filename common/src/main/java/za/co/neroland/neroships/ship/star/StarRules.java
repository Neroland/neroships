package za.co.neroland.neroships.ship.star;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import za.co.neroland.neroships.ship.pose.ShipPose;

/**
 * How an airship with a Star Drive leaves one world for another: where she may set off, what it costs, how long the
 * warning is and where she comes out. Pure; {@code server.StarTravel} applies it.
 */
public final class StarRules {

    /** Ticks between the order and the departure, for everyone aboard to get to their feet or off. */
    public static final int COUNTDOWN = 200;
    /** Ticks more she waits for the far side to load before the journey is called off. */
    public static final int ARRIVAL_WAIT = 600;
    /** A ship sets off within this many blocks of the airship ceiling. */
    public static final int DOOR = 24;
    /** She comes out this far below the ceiling, so she may set off again at once. */
    public static final int ARRIVAL_DROP = 8;
    /** The least a journey costs, however light the ship. */
    public static final int LEAST_COST = 50_000;
    /** Open space left between a station's middle and the ship beside it. */
    public static final int BERTHING = 32;
    /** How far past the first choice she looks for room, a step at a time. */
    private static final int STEP = 24;

    private StarRules() {
    }

    /** The energy one journey takes a ship of {@code tonnes}, at {@code perTonne}; 0 where travel is free. */
    public static long cost(double tonnes, double perTonne) {
        if (!(perTonne > 0)) {
            return 0;
        }
        return Math.max(LEAST_COST, Math.round(Math.max(0, tonnes) * perTonne));
    }

    /**
     * How many blocks a ship with her keel at {@code keel} still climbs before she can set off; 0 when she is there.
     * In the void between worlds ({@code open}) there is no sky to climb.
     */
    public static int climb(double keel, double ceiling, boolean open) {
        return open ? 0 : (int) Math.max(0, Math.ceil(ceiling - DOOR - keel - 1.0e-6));
    }

    /**
     * Where a ship may come out over a world, best first: straight above the place she left ({@code x}, {@code z}),
     * her keel just under {@code ceiling}, then higher, lower and to each side. {@code keelToHelm} is the height of her
     * helm over her keel; {@code limit} the farthest a helm may be from the middle of the world on either axis.
     */
    public static List<ShipPose> overWorld(double x, double z, double yaw, double ceiling, double keelToHelm,
            double limit) {
        double px = Math.max(-limit, Math.min(limit, x));
        double pz = Math.max(-limit, Math.min(limit, z));
        List<ShipPose> out = new ArrayList<>();
        for (int drop : new int[] {ARRIVAL_DROP, 0, DOOR}) {
            double y = ceiling - drop + keelToHelm;
            out.add(new ShipPose(px, y, pz, yaw));
            for (int[] side : SIDES) {
                double sx = px + side[0] * STEP;
                double sz = pz + side[1] * STEP;
                if (Math.abs(sx) <= limit && Math.abs(sz) <= limit) {
                    out.add(new ShipPose(sx, y, sz, yaw));
                }
            }
        }
        return out;
    }

    /**
     * Where a ship may come out beside a station whose middle is ({@code x}, {@code y}, {@code z}), best first: on each
     * side of it, {@link #BERTHING} blocks clear of the middle, then farther off. {@code reach} is the farthest any
     * part of the ship lies from her helm. With a berth to make for ({@code towardX}, {@code towardZ}), the side
     * nearest it comes first.
     */
    public static List<ShipPose> besideStation(double x, double y, double z, double yaw, double reach,
            double towardX, double towardZ) {
        List<int[]> sides = new ArrayList<>(List.of(SIDES));
        // The way to the berth and a side point the same way when their product is large.
        sides.sort(Comparator.comparingDouble(side -> -(side[0] * (towardX - x) + side[1] * (towardZ - z))));
        List<ShipPose> out = new ArrayList<>();
        for (int more = 0; more <= 2; more++) {
            double off = BERTHING + reach + more * STEP;
            for (int[] side : sides) {
                out.add(new ShipPose(x + side[0] * off, y, z + side[1] * off, yaw));
            }
        }
        return out;
    }

    /** The chunks around a place that must be loaded to look for room there: the ship and every side step. */
    public static int chunkRadius(double reach) {
        return (int) Math.min(10, Math.ceil((reach + STEP) / 16) + 1);
    }

    /** Whether two ships, each reaching {@code reachA} and {@code reachB} from their helms, may touch. */
    public static boolean near(ShipPose a, double reachA, ShipPose b, double reachB) {
        double room = reachA + reachB + 2;
        return Math.abs(a.x() - b.x()) < room && Math.abs(a.y() - b.y()) < room && Math.abs(a.z() - b.z()) < room;
    }

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
}
