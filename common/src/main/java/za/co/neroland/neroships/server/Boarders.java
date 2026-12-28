package za.co.neroland.neroships.server;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.command.fixture.PirateShip;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.entity.Corsair;
import za.co.neroland.neroships.ship.combat.PirateKind;
import za.co.neroland.neroships.ship.combat.SeaLife;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.storage.ShipStore;

/** When a corsair leaps to another deck. */
public final class Boarders {

    /** The widest gap between two hulls that is leapt without a grapple line. */
    private static final double GAP = 5;

    private Boarders() {
    }

    /** Whether pirate ship {@code shipId} is still there. */
    public static boolean sails(ServerLevel level, int shipId) {
        return ShipStore.get(level.getServer()).ship(shipId).isPresent();
    }

    /**
     * Whether {@code one} may leap at {@code target}: they stand on different ships that are grappled or lie close, or
     * on the same ship with a step between them that can't be walked.
     */
    public static boolean mayLeap(ServerLevel level, Corsair one, Entity target) {
        ShipBodies.Body from = under(level, one);
        ShipBodies.Body to = under(level, target);
        if (to == null) {
            return false;
        }
        if (from == null) {
            return true;
        }
        if (from.shipId() == to.shipId()) {
            return Math.abs(target.getY() - one.getY()) > 1.5;
        }
        return Grapples.joined(from.shipId(), to.shipId()) || Grapples.gap(from, to) < GAP;
    }

    /** A place on the deck of pirate ship {@code shipId} for one who climbs back aboard; null when she can't be reached. */
    public static Vec3 backAboard(ServerLevel level, int shipId) {
        SeaLife life = ShipCombat.sea(level, shipId);
        ShipBodies.Body body = life.hostile() ? Guns.body(level, shipId) : null;
        ShipBuoyancy.State buoy = ShipBuoyancy.known(shipId);
        if (body == null || buoy == null || buoy.sinking()) {
            return null;
        }
        List<Cell> stations = PirateShip.stations(PirateKind.byId(life.pirate().orElseThrow().kind()));
        Cell c = stations.get(1 + level.getRandom().nextInt(stations.size() - 1));
        Point3 p = body.transform().toWorld(new Point3(c.x() + 0.5, c.y() + 0.1, c.z() + 0.5));
        return new Vec3(p.x(), p.y(), p.z());
    }

    /** The ship whose deck {@code entity} stands on or just jumped from; null for none. */
    private static ShipBodies.Body under(ServerLevel level, Entity entity) {
        for (double down = 0.3; down < 3; down += 0.9) {
            BlockPos plot = ShipBodies.plotCellAt(level, entity.getX(), entity.getY() - down, entity.getZ());
            if (plot != null && !level.getBlockState(plot).isAir()) {
                return ShipBodies.hullAt(level, plot);
            }
        }
        return null;
    }
}
