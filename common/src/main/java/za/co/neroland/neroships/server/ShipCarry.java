package za.co.neroland.neroships.server;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;

import za.co.neroland.neroships.deck.DeckCarry;
import za.co.neroland.neroships.deck.LevelDeckShapes;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.entity.SeaMonster;
import za.co.neroland.neroships.entity.SeatEntity;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.deck.DeckGeometry;
import za.co.neroland.neroships.ship.deck.DeckRule;
import za.co.neroland.neroships.ship.pose.Box3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;
import za.co.neroland.neroships.ship.use.PlotSpace;

/**
 * The server's half of riding a ship: when a ship moves, every entity aboard it ({@link DeckRule#aboard}) is carried
 * with it ({@link DeckCarry}). Players are not: each player's own client carries them, so that what they see and what
 * they stand on agree, and the server takes the result as ordinary movement. Passengers go with their vehicle. Seats
 * ({@link SeatEntity}) put themselves at their seat block every tick, so they are left out too,
 * and so are other mods' seats, which {@link SeatsAboard} keeps in place.
 */
final class ShipCarry {

    private ShipCarry() {
    }

    /** The entities aboard {@code ship} at {@code pose}, players and passengers left out. */
    static List<Entity> aboard(ServerLevel level, ShipRecord ship, ShipPose pose) {
        ShipTransform t = new ShipTransform(pose, ship.pivot());
        Box3 b = DeckGeometry.worldBounds(t, ship.size());
        AABB area = new AABB(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()).inflate(1.0)
                .expandTowards(0, DeckRule.AIR_REACH, 0);
        LevelDeckShapes shapes = new LevelDeckShapes(level, ship.plotOrigin(), CollisionContext.empty());
        return level.getEntities((Entity) null, area, e -> !(e instanceof Player) && !(e instanceof SeatEntity)
                && !(e instanceof SeaMonster) && !SeatsAboard.holds(e)
                && !e.isPassenger() && e.isAlive()
                && DeckRule.aboard(e.onGround(), t, ship.size(), ShipBodies.box3(e.getBoundingBox()), shapes));
    }

    /** The seats of {@code ship} (their seat block is one of its cells), seen at {@code pose}. */
    static List<SeatEntity> seats(ServerLevel level, ShipRecord ship, ShipPose pose) {
        ShipTransform t = new ShipTransform(pose, ship.pivot());
        Box3 b = DeckGeometry.worldBounds(t, ship.size());
        AABB area = new AABB(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()).inflate(2.0);
        return level.getEntitiesOfClass(SeatEntity.class, area, seat -> {
            BlockPos at = seat.seatPos();
            return at != null && PlotSpace.inHull(ship.plotOrigin(), ship.size(), at.getX(), at.getY(), at.getZ());
        });
    }

    /** Where the plot cell {@code plot} of {@code ship} stands in the world at whole-cell pose {@code pose}. */
    static BlockPos worldCell(ShipRecord ship, ShipPose pose, BlockPos plot) {
        ShipTransform t = new ShipTransform(pose, ship.pivot());
        var w = PlotSpace.toWorld(t, ship.plotOrigin(),
                new za.co.neroland.neroships.ship.pose.Point3(plot.getX() + 0.5, plot.getY() + 0.5, plot.getZ() + 0.5));
        return BlockPos.containing(w.x(), w.y(), w.z());
    }

    /** Carries every entity aboard {@code ship} from {@code from} to {@code to}. Returns how many were carried. */
    static int carry(ServerLevel level, ShipRecord ship, ShipPose from, ShipPose to) {
        return move(aboard(level, ship, from), ship, from, to);
    }

    /** Carries {@code riders} (found at {@code from}) to {@code to}. */
    static int move(List<Entity> riders, ShipRecord ship, ShipPose from, ShipPose to) {
        if (riders.isEmpty()) {
            return 0;
        }
        ShipTransform t0 = new ShipTransform(from, ship.pivot());
        ShipTransform t1 = new ShipTransform(to, ship.pivot());
        for (Entity e : riders) {
            DeckCarry.carry(e, t0, t1);
        }
        return riders.size();
    }
}
