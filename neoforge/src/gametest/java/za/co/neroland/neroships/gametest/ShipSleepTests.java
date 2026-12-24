package za.co.neroland.neroships.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.command.Workboat;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.server.ShipBuoyancy;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.server.ShipServer;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.motion.Steering;
import za.co.neroland.neroships.ship.motion.Throttle;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * Sleeping in a hammock on a workboat afloat, at night, on the {@code sailing_basin} structure. The player uses the
 * hammock and lies in it at the ship, not in the plot; stays in it every tick while the ship sails and turns; keeps
 * their respawn point; wakes standing on the deck beside it with the hammock free again. Asleep again when the ship
 * moors, they are woken and stand on the moored deck.
 */
final class ShipSleepTests {

    private static final BlockPos DECK_IN_BASIN = new BlockPos(2, 4, 6);
    /** The hammock's two halves on the open deck, facing (foot to head) along the bow. */
    private static final BlockPos FOOT = new BlockPos(6, 1, 2);
    private static final BlockPos HEAD = new BlockPos(7, 1, 2);
    private static final int MIDNIGHT = 18000;
    private static final int SLEEP_AT = 2;
    private static final int TURN_TICKS = 14;
    private static final int AHEAD_TICKS = 40;
    private static final int CHECK_AT = AHEAD_TICKS + Steering.COAST_TICKS + 30;
    private static final double TOLERANCE = 1.0e-4;

    private ShipSleepTests() {
    }

    static void sleeperSailsInHammock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        BlockPos origin = helper.absolutePos(DECK_IN_BASIN);
        if (!ShipTransferTests.preflight(helper, server)) {
            return;
        }
        ShipBuoyancy.setBobbingForTests(0);
        // The environment sets the clock when its batch starts, but thousands of ticks can pass while the structure's
        // chunks load: set it again here, or the night may be over before the test begins. The environment restores it.
        level.dimensionType().defaultClock().ifPresent(clock -> server.clockManager().setTotalTicks(clock, MIDNIGHT));
        Workboat.build(level, origin);
        BlockState hammock = ModBlocks.block("hammock").defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
        int quiet = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        level.setBlock(origin.offset(FOOT), hammock.setValue(BedBlock.PART, BedPart.FOOT), quiet);
        level.setBlock(origin.offset(HEAD), hammock.setValue(BedBlock.PART, BedPart.HEAD), quiet);
        ShipTransfer.Result launched = ShipTransfer.launch(level, origin.offset(Workboat.HELM));
        if (!launched.ok()) {
            helper.fail("launch refused: " + launched.message().getString());
            return;
        }
        int id = launched.shipId();
        ShipRecord ship = ShipStore.get(server).ship(id).orElseThrow();
        ShipPose start = ship.pose();
        Point3 bed = local(ship, HEAD);
        BlockPos plotHead = plot(ship, HEAD);
        BlockPos plotFoot = plot(ship, FOOT);
        ServerPlayer pilot = helper.makeMockServerPlayerInLevel();
        ServerPlayer sleeper = helper.makeMockServerPlayerInLevel();
        Point3 beside = ship.transform().toWorld(bed.plus(new Point3(-0.5, 0, 1.5)));
        sleeper.snapTo(beside.x(), beside.y(), beside.z(), 0.0F, 0.0F);

        helper.runAfterDelay(SLEEP_AT, () -> {
            use(sleeper, level, plotFoot);
            helper.assertTrue(sleeper.isSleeping(), "the player should sleep in the hammock of a ship afloat");
            helper.assertTrue(sleeper.getSleepingPos().filter(plotHead::equals).isPresent(),
                    "the sleeper's bed should be the hammock's head");
            helper.assertTrue(level.getBlockState(plotHead).getValue(BedBlock.OCCUPIED), "the hammock should be taken");
            helper.assertTrue(sleeper.getRespawnConfig() == null, "sleeping aboard should not move the respawn point");
            assertInBed(helper, server, id, sleeper, bed);
            ShipPilots.take(pilot, ShipStore.get(server).ship(id).orElseThrow());
            ShipSailing.weigh(server, id);
            ShipSailing.setThrottle(server, id, Throttle.FULL_AHEAD);
            ShipPilots.setFlags(pilot, Steering.RIGHT);
        });
        // Everything is scheduled here: a delay added while the test framework runs its delays can crash it.
        for (int tick = 1; tick < CHECK_AT; tick += 5) {
            helper.runAfterDelay(SLEEP_AT + tick, () -> assertInBed(helper, server, id, sleeper, bed));
        }
        helper.runAfterDelay(SLEEP_AT + TURN_TICKS, () -> ShipPilots.setFlags(pilot, 0));
        helper.runAfterDelay(SLEEP_AT + AHEAD_TICKS, () -> ShipSailing.setThrottle(server, id, Throttle.STOP));
        helper.runAfterDelay(SLEEP_AT + CHECK_AT, () -> {
            ShipPose pose = ShipSailing.pose(ShipStore.get(server).ship(id).orElseThrow());
            helper.assertTrue(pose.x() > start.x() + 2 && pose.yaw() > 5, "the ship should have sailed and turned");

            sleeper.stopSleepInBed(true, true);
            helper.assertTrue(!sleeper.isSleeping(), "the sleeper should wake");
            helper.assertFalse(level.getBlockState(plotHead).getValue(BedBlock.OCCUPIED),
                    "the hammock should be free again");
            Point3 up = new ShipTransform(pose, ship.pivot()).toShip(at(sleeper));
            helper.assertTrue(Math.abs(up.y() - bed.y()) < TOLERANCE, "the woken player should stand on the deck ("
                    + (up.y() - bed.y()) + ")");
            helper.assertTrue(Math.hypot(up.x() - bed.x(), up.z() - bed.z()) < 3,
                    "the woken player should stand beside the hammock");

            use(sleeper, level, plotHead);
            helper.assertTrue(sleeper.isSleeping(), "the player should sleep again");
            ShipPilots.release(pilot);
            ShipTransfer.Result moored = ShipServer.moor(server, id);
            if (!moored.ok()) {
                helper.fail("mooring refused: " + moored.message().getString());
                return;
            }
            helper.assertTrue(!sleeper.isSleeping(), "mooring should wake the sleeper");
            BlockPos helm = BlockPos.containing(pose.x(), pose.y(), pose.z());
            helper.assertTrue(sleeper.position().distanceTo(Vec3.atCenterOf(helm)) < Workboat.LENGTH,
                    "the woken player should be on the moored ship");
            Workboat.clear(level, helm.subtract(Workboat.HELM));
            server.getPlayerList().remove(pilot);
            server.getPlayerList().remove(sleeper);
            ShipBuoyancy.setBobbingForTests(Double.NaN);
            helper.succeed();
        });
    }

    private static void use(ServerPlayer player, ServerLevel level, BlockPos pos) {
        player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static void assertInBed(GameTestHelper helper, MinecraftServer server, int id, ServerPlayer sleeper,
            Point3 bed) {
        helper.assertTrue(sleeper.isSleeping(), "the player should stay asleep");
        ShipRecord ship = ShipStore.get(server).ship(id).orElseThrow();
        ShipPose pose = ShipSailing.presented(ship, helper.getLevel().getGameTime());
        Point3 local = new ShipTransform(pose, ship.pivot()).toShip(at(sleeper));
        double off = Math.hypot(local.x() - bed.x(), local.z() - bed.z());
        helper.assertTrue(off < TOLERANCE, "the sleeper is " + off + " blocks out of the hammock");
        helper.assertTrue(local.y() > bed.y() && local.y() < bed.y() + 1, "the sleeper lies "
                + (local.y() - bed.y()) + " above the deck");
    }

    private static Point3 at(ServerPlayer player) {
        return new Point3(player.getX(), player.getY(), player.getZ());
    }

    /** Ship-local centre of the floor of a workboat cell. */
    private static Point3 local(ShipRecord ship, BlockPos cell) {
        BlockPos fromHelm = cell.subtract(Workboat.HELM);
        return new Point3(ship.helm().x() + fromHelm.getX() + 0.5, ship.helm().y() + fromHelm.getY(),
                ship.helm().z() + fromHelm.getZ() + 0.5);
    }

    private static BlockPos plot(ShipRecord ship, BlockPos cell) {
        BlockPos fromHelm = cell.subtract(Workboat.HELM);
        return new BlockPos(ship.plotOrigin().x() + ship.helm().x() + fromHelm.getX(),
                ship.plotOrigin().y() + ship.helm().y() + fromHelm.getY(),
                ship.plotOrigin().z() + ship.helm().z() + fromHelm.getZ());
    }
}
