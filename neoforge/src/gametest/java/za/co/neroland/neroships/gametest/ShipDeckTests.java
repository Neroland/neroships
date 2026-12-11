package za.co.neroland.neroships.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import za.co.neroland.neroships.command.Workboat;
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
 * Standing on the deck, through the server tick, on the {@code sailing_basin} structure. Two armour stands ride the
 * workboat: one placed on the deck, one dropped onto it from above (it must land on the deck, not fall through it). The
 * ship then sails ahead while turning right, then ahead, then coasts to rest; both stands must still be where they
 * were on the deck (ship-local, within a small tolerance), at the deck's height, and turned with the ship. Mooring
 * then carries them to the moored deck.
 */
final class ShipDeckTests {

    /** The deck's north-west corner inside the basin (as in the sailing test). */
    private static final BlockPos DECK_IN_BASIN = new BlockPos(2, 4, 6);
    /** Ticks to let the dropped stand land before the ship sails. */
    private static final int SETTLE_TICKS = 30;
    /** Ticks the right turn is held, from the start of sailing. */
    private static final int TURN_TICKS = 14;
    /** Ticks at full ahead, from the start of sailing, before the telegraph is rung to stop. */
    private static final int AHEAD_TICKS = 50;
    /** When the stands are checked: the ship has coasted to rest by then. */
    private static final int CHECK_AT = SETTLE_TICKS + AHEAD_TICKS + Steering.COAST_TICKS + 30;
    /** How far a rider may be from its place on deck, horizontally, in blocks. */
    private static final double PLACE_TOLERANCE = 0.02;
    /** How far a rider may be from the deck's height, in blocks. */
    private static final double HEIGHT_TOLERANCE = 1.0e-6;

    private ShipDeckTests() {
    }

    /** Riders stay put on a sailing, turning deck; a dropped rider lands on it; mooring brings them along. */
    static void deckCarriesRiders(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        BlockPos origin = helper.absolutePos(DECK_IN_BASIN);
        BlockPos helm = origin.offset(Workboat.HELM);
        if (!ShipTransferTests.preflight(helper, server)) {
            return;
        }
        // The deck's bob would move the riders a little each tick; hold it still to measure them to a micrometre.
        ShipBuoyancy.setBobbingForTests(0);
        Workboat.build(level, origin);
        if (level.getBlockEntity(origin.offset(Workboat.FURNACE)) instanceof Container furnace) {
            furnace.setItem(0, ItemStack.EMPTY);
        }
        ShipTransfer.Result launched = ShipTransfer.launch(level, helm);
        if (!launched.ok()) {
            helper.fail("launch refused: " + launched.message().getString());
            return;
        }
        int id = launched.shipId();
        ShipRecord ship = ShipStore.get(server).ship(id).orElseThrow();
        ShipPose start = ship.pose();
        // Ship-local places on the open deck between the helm and the chest: the deck top is the helm cell's floor.
        Point3 standPlace = new Point3(ship.helm().x() + 4.5, ship.helm().y(), ship.helm().z() + 0.5);
        Point3 dropPlace = new Point3(ship.helm().x() + 4.5, ship.helm().y(), ship.helm().z() - 0.5);
        ShipTransform launchedAt = ship.transform();
        Point3 standAt = launchedAt.toWorld(standPlace);
        Point3 dropFrom = launchedAt.toWorld(dropPlace);
        ArmorStand standing = new ArmorStand(level, standAt.x(), standAt.y(), standAt.z());
        ArmorStand dropped = new ArmorStand(level, dropFrom.x(), dropFrom.y() + 2.5, dropFrom.z());
        // A new living entity faces a random way; face both along the launch heading (ship yaw 0), so after sailing
        // their yaw must equal the ship's.
        standing.snapTo(standAt.x(), standAt.y(), standAt.z(), 0.0F, 0.0F);
        dropped.snapTo(dropFrom.x(), dropFrom.y() + 2.5, dropFrom.z(), 0.0F, 0.0F);
        level.addFreshEntity(standing);
        level.addFreshEntity(dropped);
        ServerPlayer pilot = helper.makeMockServerPlayerInLevel();

        helper.runAfterDelay(SETTLE_TICKS, () -> {
            ShipTransform now = new ShipTransform(ShipSailing.pose(ShipStore.get(server).ship(id).orElseThrow()),
                    ship.pivot());
            assertOnDeck(helper, now, standing, standPlace, "the standing stand before sailing");
            assertOnDeck(helper, now, dropped, dropPlace, "the dropped stand (it should land on the deck)");
            // A launched ship lies at anchor: weigh it, then ring full ahead and hold the right turn.
            ShipPilots.take(pilot, ShipStore.get(server).ship(id).orElseThrow());
            ShipSailing.weigh(server, id);
            ShipSailing.setThrottle(server, id, Throttle.FULL_AHEAD);
            ShipPilots.setFlags(pilot, Steering.RIGHT);
        });
        helper.runAfterDelay(SETTLE_TICKS + TURN_TICKS, () -> ShipPilots.setFlags(pilot, 0));
        helper.runAfterDelay(SETTLE_TICKS + AHEAD_TICKS, () -> ShipSailing.setThrottle(server, id, Throttle.STOP));

        helper.runAfterDelay(CHECK_AT, () -> {
            ShipRecord now = ShipStore.get(server).ship(id).orElse(null);
            if (now == null) {
                helper.fail("the ship should still be afloat");
                return;
            }
            ShipPose pose = ShipSailing.pose(now);
            helper.assertTrue(!ShipSailing.underWay(id), "the ship should have come to rest");
            helper.assertTrue(pose.x() > start.x() + 2, "the ship should have sailed ahead (" + (pose.x() - start.x())
                    + ")");
            helper.assertTrue(pose.yaw() > 5, "the ship should have turned right (" + pose.yaw() + ")");
            ShipTransform at = new ShipTransform(pose, ship.pivot());
            assertOnDeck(helper, at, standing, standPlace, "the standing stand after sailing");
            assertOnDeck(helper, at, dropped, dropPlace, "the dropped stand after sailing");
            for (ArmorStand stand : new ArmorStand[] {standing, dropped}) {
                float turned = Mth.wrapDegrees(stand.getYRot());
                helper.assertTrue(Math.abs(Mth.wrapDegrees(turned - (float) pose.yaw())) < 0.01f,
                        "a rider should turn with the ship (" + turned + " against " + pose.yaw() + ")");
            }

            ShipPilots.release(pilot);
            ShipTransfer.Result moored = ShipServer.moor(server, id);
            if (!moored.ok()) {
                helper.fail("mooring refused: " + moored.message().getString());
                return;
            }
            BlockPos newHelm = BlockPos.containing(pose.x(), pose.y(), pose.z());
            ShipTransform mooredAt = new ShipTransform(ShipPose.atCellCentre(newHelm.getX(), newHelm.getY(),
                    newHelm.getZ(), pose.nearestQuarterTurns()), ship.pivot());
            Point3 expected = mooredAt.toWorld(standPlace);
            helper.assertTrue(new Point3(standing.getX(), standing.getY(), standing.getZ()).near(expected, 1.0e-6),
                    "mooring should carry a rider to the moored deck");
            helper.assertTrue(level.getBlockState(standing.blockPosition().below()).is(Blocks.OAK_PLANKS),
                    "a carried rider should stand on the moored deck");
            standing.discard();
            dropped.discard();
            Workboat.clear(level, newHelm.subtract(Workboat.HELM));
            server.getPlayerList().remove(pilot);
            ShipBuoyancy.setBobbingForTests(Double.NaN);
            helper.succeed();
        });
    }

    private static void assertOnDeck(GameTestHelper helper, ShipTransform at, ArmorStand stand, Point3 place,
            String what) {
        helper.assertTrue(stand.isAlive(), what + " is gone");
        Point3 local = at.toShip(new Point3(stand.getX(), stand.getY(), stand.getZ()));
        double off = Math.hypot(local.x() - place.x(), local.z() - place.z());
        helper.assertTrue(off <= PLACE_TOLERANCE, what + " slid " + off + " blocks on the deck");
        helper.assertTrue(Math.abs(local.y() - place.y()) <= HEIGHT_TOLERANCE,
                what + " is " + (local.y() - place.y()) + " blocks off the deck's height");
        helper.assertTrue(stand.onGround(), what + " is not standing");
    }
}
