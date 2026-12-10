package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.motion.MoveRule;
import za.co.neroland.neroships.ship.motion.Steering;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * Moves ships. Each server tick, a ship that is piloted or still under way gets one {@link Steering} step and one
 * {@link MoveRule} test against the world (loaded chunks only), its live pose is updated, and whatever rides it is
 * carried along ({@link ShipCarry}). The live pose is written
 * to the ship's record at a low rate: when the ship comes to rest, every {@value #SAVE_INTERVAL} ticks while it moves,
 * and before it moors or the server stops.
 */
public final class ShipSailing {

    /** Ticks between pose writes while a ship is under way. */
    public static final int SAVE_INTERVAL = 100;

    private static final class Live {
        ShipPose pose;
        Steering.State state = Steering.State.REST;
        final MoveRule.Hull hull;
        int sinceSave;
        boolean unsaved;

        Live(ShipPose pose, MoveRule.Hull hull) {
            this.pose = pose;
            this.hull = hull;
        }
    }

    private static final Map<Integer, Live> LIVE = new HashMap<>();

    private ShipSailing() {
    }

    /** Where {@code ship} is now: its live pose while it is under way, else the pose in its record. */
    public static ShipPose pose(ShipRecord ship) {
        Live live = LIVE.get(ship.id());
        return live == null ? ship.pose() : live.pose;
    }

    /** Whether ship {@code shipId} is under way (has live motion). */
    public static boolean underWay(int shipId) {
        return LIVE.containsKey(shipId);
    }

    /** One tick of motion for every piloted or moving ship. */
    static void tick(MinecraftServer server) {
        ShipStore store = ShipStore.get(server);
        double top = NeroShipsConfig.shipTopSpeed();
        double rate = NeroShipsConfig.shipTurnRate();
        int depth = NeroShipsConfig.minWaterDepth();
        for (ShipRecord ship : store.snapshot()) {
            if (ship.state() != ShipLifecycle.AFLOAT) {
                LIVE.remove(ship.id());
                continue;
            }
            int flags = ShipPilots.flagsFor(ship.id());
            Live live = LIVE.get(ship.id());
            if (live == null && (flags == 0 || !ShipPilots.piloted(ship.id()))) {
                continue;
            }
            ServerLevel level = ShipTransfer.levelOf(server, ship.dimension());
            if (level == null) {
                continue;
            }
            if (live == null) {
                live = new Live(ship.pose(), hullOf(level, ship));
                LIVE.put(ship.id(), live);
            }
            live.state = Steering.step(live.state, flags, top, rate);
            if (!live.state.atRest()) {
                ShipPose desired = Steering.advance(live.pose, ship.bow().stepX(), ship.bow().stepZ(), live.state);
                MoveRule.Outcome out = MoveRule.resolve(live.hull, ship.pivot(), live.pose, desired, depth,
                        new LevelMoveProbe(level));
                if (!out.translated()) {
                    live.state = live.state.withSpeed(0);
                }
                if (!out.rotated()) {
                    live.state = live.state.withTurn(0);
                }
                if (out.kind() != MoveRule.Kind.NONE) {
                    ShipPose before = live.pose;
                    live.pose = out.pose();
                    live.unsaved = true;
                    ShipCarry.carry(level, ship, before, live.pose);
                }
            }
            live.sinceSave++;
            if (live.state.atRest() && flags == 0) {
                settle(server, ship.id());
            } else if (live.unsaved && live.sinceSave >= SAVE_INTERVAL) {
                write(store, ship.id(), live);
            }
        }
    }

    /** Writes ship {@code shipId}'s live pose to its record and stops tracking its motion. */
    public static void settle(MinecraftServer server, int shipId) {
        Live live = LIVE.remove(shipId);
        if (live != null && live.unsaved) {
            write(ShipStore.get(server), shipId, live);
        }
    }

    /** Settles every ship (server stopping). */
    static void settleAll(MinecraftServer server) {
        for (Integer id : new ArrayList<>(LIVE.keySet())) {
            settle(server, id);
        }
    }

    /** Forgets all live motion without writing it. */
    static void clear() {
        LIVE.clear();
    }

    private static void write(ShipStore store, int shipId, Live live) {
        store.ship(shipId).ifPresent(r -> store.put(r.withPose(live.pose)));
        live.unsaved = false;
        live.sinceSave = 0;
    }

    /** The hull's blocks in ship space, read from the ship's plot. */
    private static MoveRule.Hull hullOf(ServerLevel level, ShipRecord ship) {
        List<Cell> cells = new ArrayList<>();
        Cell o = ship.plotOrigin();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = 0; y < ship.size().y(); y++) {
            for (int x = 0; x < ship.size().x(); x++) {
                for (int z = 0; z < ship.size().z(); z++) {
                    if (!level.getBlockState(cursor.set(o.x() + x, o.y() + y, o.z() + z)).isAir()) {
                        cells.add(new Cell(x, y, z));
                    }
                }
            }
        }
        return MoveRule.Hull.of(cells);
    }

    /** Drops the live motion of ships that no longer exist. */
    static void prune(ShipStore store) {
        Iterator<Integer> it = LIVE.keySet().iterator();
        while (it.hasNext()) {
            if (store.ship(it.next()).isEmpty()) {
                it.remove();
            }
        }
    }
}
