package za.co.neroland.neroships.deck;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.ship.deck.DeckGeometry;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipTransform;

/**
 * Moves one entity that rides a ship along with the ship, from the ship's pose {@code from} to its pose {@code to}: its
 * position follows the rigid transform about the ship's pivot, its facing (yaw, head and body) and its horizontal
 * velocity turn by the ship's turn. Height is never changed (yaw only). The same step serves the server (every entity
 * but players) and the client (its own player).
 */
public final class DeckCarry {

    private DeckCarry() {
    }

    /** Carries {@code entity} from {@code from} to {@code to}. */
    public static void carry(Entity entity, ShipTransform from, ShipTransform to) {
        Point3 at = DeckGeometry.carry(from, to, new Point3(entity.getX(), entity.getY(), entity.getZ()));
        entity.setPos(at.x(), at.y(), at.z());
        float turn = (float) DeckGeometry.yawDelta(from.pose(), to.pose());
        if (turn == 0) {
            return;
        }
        // Ship yaw and entity yaw both turn clockwise as seen from above, so the two add.
        entity.setYRot(entity.getYRot() + turn);
        entity.setYHeadRot(entity.getYHeadRot() + turn);
        if (entity instanceof LivingEntity living) {
            living.setYBodyRot(living.yBodyRot + turn);
        }
        Vec3 v = entity.getDeltaMovement();
        if (v.x != 0 || v.z != 0) {
            Point3 turned = to.vectorToWorld(from.vectorToShip(new Point3(v.x, v.y, v.z)));
            entity.setDeltaMovement(turned.x(), v.y, turned.z());
        }
    }
}
