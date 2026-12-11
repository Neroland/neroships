package za.co.neroland.neroships.client;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.neroships.block.FunnelBlock;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipTransform;
import za.co.neroland.neroships.ship.use.PlotSpace;

/**
 * Smoke from the funnels of ships under way: every few client ticks, each tracked ship whose pose moved this tick puffs
 * smoke from the mouth of each funnel aboard, at the ship's place in the world (risen or fallen with its bob; a ship
 * that only bobs at anchor is not under way and does not smoke). Uses the drawable blocks
 * {@link ClientShips} already holds; nothing is sent or stored.
 */
final class ShipFunnels {

    private static final int EVERY_TICKS = 3;
    private static final RandomSource RANDOM = RandomSource.create();
    private static int clock;

    private ShipFunnels() {
    }

    static void tick() {
        if (++clock % EVERY_TICKS != 0) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        for (ClientShips.Ship ship : ClientShips.ships()) {
            if (!underWay(ship)) {
                continue;
            }
            List<BlockPos> positions = ship.blockPositions;
            List<BlockState> states = ship.blockStates;
            ShipTransform transform = null;
            for (int i = 0; i < positions.size(); i++) {
                if (!(states.get(i).getBlock() instanceof FunnelBlock)) {
                    continue;
                }
                if (transform == null) {
                    transform = new ShipTransform(ship.heaved(ship.current, level.getGameTime()), ship.pivot());
                }
                BlockPos pos = positions.get(i);
                Point3 mouth = PlotSpace.toWorld(transform, ship.plotOrigin(),
                        new Point3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5));
                FunnelBlock.puff(level, mouth.x(), mouth.y(), mouth.z(), RANDOM);
            }
        }
    }

    private static boolean underWay(ClientShips.Ship ship) {
        return ship.previous.x() != ship.current.x() || ship.previous.z() != ship.current.z()
                || ship.previous.yaw() != ship.current.yaw();
    }
}
