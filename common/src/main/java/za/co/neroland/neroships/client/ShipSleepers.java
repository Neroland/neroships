package za.co.neroland.neroships.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.deck.SleepAboard;

/**
 * Players asleep aboard the tracked ships, as this client shows them: kept in their hammock as the ship moves, and
 * turned with it (body and view).
 */
public final class ShipSleepers {

    /** What {@code LivingEntityRenderStateMixin} adds to a living entity's render state. */
    public interface State {
        float neroships$shipYaw();

        void neroships$setShipYaw(float yaw);
    }

    private ShipSleepers() {
    }

    /** At the end of the client tick, once the ships stand where this tick put them. */
    static void tick(ClientLevel level) {
        for (Player player : level.players()) {
            if (player.isSleeping()) {
                SleepAboard.follow(player);
            }
        }
    }

    /** The yaw of the ship {@code entity} sleeps aboard as it is drawn now, or 0. */
    public static float yaw(LivingEntity entity, float partialTick) {
        if (!entity.isSleeping()) {
            return 0;
        }
        ShipBodies.Body body = SleepAboard.shipOf(entity);
        ClientShips.Ship ship = body == null ? null : ClientShips.ship(body.shipId());
        return ship == null ? 0 : (float) ship.pose(partialTick).yaw();
    }

    /** As {@link #yaw(LivingEntity, float)}, at this frame's partial tick (for the camera). */
    public static float yaw(Entity entity) {
        return entity instanceof LivingEntity living
                ? yaw(living, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)) : 0;
    }
}
