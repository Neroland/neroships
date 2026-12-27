package za.co.neroland.neroships.server;

import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import za.co.neroland.neroships.deck.LevelDeckShapes;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.deck.DeckHold;
import za.co.neroland.neroships.ship.deck.DeckRule;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;

/**
 * The server's half of {@link DeckHold}: finds a player's place on a ship they are about to be sent, and puts them back
 * there, wherever the ship is by then, while they fall through a deck their game does not have yet. Session memory only,
 * held by {@link ShipTracking} for a few seconds.
 */
final class DeckPlaces {

    private DeckPlaces() {
    }

    /** A hold for {@code player} when they are aboard {@code ship} at {@code pose}, else null. */
    static DeckHold begin(ServerPlayer player, ShipRecord ship, ShipPose pose) {
        if (!walks(player)) {
            return null;
        }
        ShipTransform t = new ShipTransform(pose, ship.pivot());
        if (!DeckRule.onBoard(player.onGround(), t, ship.size(), ShipBodies.box3(player.getBoundingBox()),
                shapes(player, ship))) {
            return null;
        }
        return new DeckHold(t.toShip(new Point3(player.getX(), player.getY(), player.getZ())));
    }

    /** One tick of {@code hold}; {@code sent} once every part of the ship has gone out. Returns whether it goes on. */
    static boolean tick(ServerPlayer player, ShipRecord ship, ShipPose pose, DeckHold hold, boolean sent) {
        if (!walks(player)) {
            return false;
        }
        ShipTransform t = new ShipTransform(pose, ship.pivot());
        Point3 at = t.toWorld(hold.place());
        DeckHold.Step step = hold.tick(at.y() - player.getY(), player.onGround(), DeckRule.aboard(player.onGround(), t,
                ship.size(), ShipBodies.box3(player.getBoundingBox()), shapes(player, ship)), sent);
        if (step == DeckHold.Step.LIFT) {
            player.teleportTo(at.x(), at.y(), at.z());
            player.setDeltaMovement(Vec3.ZERO);
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
            player.resetFallDistance();
        }
        return step != DeckHold.Step.DONE;
    }

    private static boolean walks(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isPassenger() && !player.isSleeping()
                && !player.isFallFlying() && !player.getAbilities().flying;
    }

    private static LevelDeckShapes shapes(ServerPlayer player, ShipRecord ship) {
        return new LevelDeckShapes(player.level(), ship.plotOrigin(), CollisionContext.empty());
    }
}
