package za.co.neroland.neroships.server;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.entity.Corsair;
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
