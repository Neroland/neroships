package za.co.neroland.neroships.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.neroships.command.Workboat;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.server.ShipServer;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.motion.Throttle;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * Sailing against the real world, through the server tick: the workboat is launched on the {@code sailing_basin}
 * structure (a stone basin of water three deep, crossed by a stone wall at x 22), piloted by a mock player with the
 * anchor weighed and the telegraph at full ahead, and sails east under the mod's own server tick until the wall stops
 * it. It is then moored, and every block and item must come back.
 */
final class ShipSailingTests {

    /** The deck's north-west corner inside the basin: on the water, its bow 9 blocks short of the wall. */
    private static final BlockPos DECK_IN_BASIN = new BlockPos(2, 4, 6);
    /** The wall's west face, in structure X. */
    private static final int WALL_X = 22;
    /** Ticks at full ahead: enough to reach the wall from rest at the default top speed. */
    private static final int SAIL_TICKS = 220;

    private ShipSailingTests() {
    }

    /** Forward input moves the ship, the wall stops it, and mooring afterwards conserves every block and item. */
    static void sailStopsAtWallThenMoors(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        BlockPos origin = helper.absolutePos(DECK_IN_BASIN);
        BlockPos helm = origin.offset(Workboat.HELM);
        double wallFace = helper.absolutePos(new BlockPos(WALL_X, 0, 0)).getX();
        if (!ShipTransferTests.preflight(helper, server)) {
            return;
        }
        Workboat.build(level, origin);
        // Take the ore out of the furnace: a furnace with nothing to smelt stays as it is while the ship sails.
        if (level.getBlockEntity(origin.offset(Workboat.FURNACE)) instanceof Container furnace) {
            furnace.setItem(0, ItemStack.EMPTY);
        }
        ShipTransferTests.Snapshot original = ShipTransferTests.Snapshot.around(level, helm);
        ShipTransfer.Result launched = ShipTransfer.launch(level, helm);
        if (!launched.ok()) {
            helper.fail("launch refused: " + launched.message().getString());
            return;
        }
        int id = launched.shipId();
        ShipRecord ship = ShipStore.get(server).ship(id).orElseThrow();
        double startX = ship.pose().x();
        // The bow face is the pivot (the helm cell's centre) plus half a block plus the deck east of the helm.
        double bowReach = 0.5 + (Workboat.LENGTH - 1 - Workboat.HELM.getX());

        ServerPlayer pilot = helper.makeMockServerPlayerInLevel();
        ShipPilots.take(pilot, ship);
        // A launched ship lies at anchor: weigh it and ring full ahead.
        helper.assertTrue(ship.anchored(), "a launched ship should lie at anchor");
        ShipSailing.weigh(server, id);
        ShipSailing.setThrottle(server, id, Throttle.FULL_AHEAD);

        helper.runAfterDelay(40, () -> {
            ShipPose underWay = ShipSailing.pose(ShipStore.get(server).ship(id).orElseThrow());
            helper.assertTrue(underWay.x() > startX + 1, "the ship should be under way after 40 ticks");
            helper.assertTrue(underWay.z() == ship.pose().z() && underWay.yaw() == 0,
                    "the ship should hold its course");
        });

        helper.runAfterDelay(SAIL_TICKS, () -> {
            ShipRecord now = ShipStore.get(server).ship(id).orElse(null);
            if (now == null || now.state() != ShipLifecycle.AFLOAT) {
                helper.fail("the ship should still be afloat");
                return;
            }
            ShipPose pose = ShipSailing.pose(now);
            double bow = pose.x() + bowReach;
            helper.assertTrue(bow <= wallFace + 1.0e-6, "the bow went into the wall (" + (bow - wallFace) + ")");
            helper.assertTrue(bow > wallFace - 0.16, "the ship stopped short of the wall (" + (wallFace - bow) + ")");

            ShipSailing.setThrottle(server, id, Throttle.STOP);
            ShipPilots.release(pilot);
            ShipTransfer.Result moored = ShipServer.moor(server, id);
            if (!moored.ok()) {
                helper.fail("mooring refused: " + moored.message().getString());
                return;
            }
            BlockPos newHelm = BlockPos.containing(pose.x(), pose.y(), pose.z());
            helper.assertTrue(newHelm.getX() > helm.getX() + 5, "the ship should moor where it sailed to");
            original.assertTurned(helper, level, newHelm, 0);
            ShipTransferTests.assertIdle(helper, server, id);
            ShipTransferTests.assertNoDrops(helper, level);
            Workboat.clear(level, newHelm.subtract(Workboat.HELM));
            server.getPlayerList().remove(pilot);
            helper.succeed();
        });
    }
}
