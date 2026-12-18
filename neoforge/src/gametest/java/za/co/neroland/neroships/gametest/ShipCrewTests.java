package za.co.neroland.neroships.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.command.Workboat;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.server.ServerShipBodies;
import za.co.neroland.neroships.server.ShipHelm;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.server.ShipServer;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.crew.Role;
import za.co.neroland.neroships.ship.motion.Throttle;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipTransform;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;
import za.co.neroland.neroships.use.ShipUse;

/**
 * Ownership and roles against the real server, on the {@code sailing_basin} structure: a mock player launches the
 * workboat (and so owns it), and the helm, the anchor (also the Anchor block set aboard) and the chest answer each
 * player by their role. Every check goes
 * through the same calls the helm block, the helm screen and vanilla's use packet make. Mock players are not
 * operators. Each test removes its mock players before it ends, and never counts the world's ships.
 */
final class ShipCrewTests {

    /** The deck's north-west corner inside the basin (as in the sailing test). */
    private static final BlockPos DECK_IN_BASIN = new BlockPos(2, 4, 6);
    /** Ticks at full ahead before the owner drops anchor. */
    private static final int SAIL_TICKS = 30;
    /** Ticks after asking for the anchor by which it must be down (brake, then drop). */
    private static final int ANCHOR_TICKS = 40;

    private ShipCrewTests() {
    }

    /** The owner takes the wheel, weighs anchor, sails, and drops anchor; the anchored ship then holds still. */
    static void ownerPilotsAndAnchors(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        if (!ShipTransferTests.preflight(helper, server)) {
            return;
        }
        BlockPos origin = helper.absolutePos(DECK_IN_BASIN);
        Workboat.build(level, origin);
        ServerPlayer owner = helper.makeMockServerPlayerInLevel();
        owner.snapTo(origin.getX() + 4.5, origin.getY() + 1, origin.getZ() + 2.5, 0.0F, 0.0F);
        int id;
        try {
            ShipTransfer.Result launched = ShipTransfer.launch(level, origin.offset(Workboat.HELM),
                    ShipTransfer.StopAt.NONE, owner);
            if (!launched.ok()) {
                server.getPlayerList().remove(owner);
                helper.fail("launch refused: " + launched.message().getString());
                return;
            }
            id = launched.shipId();
            ShipRecord ship = ShipStore.get(server).ship(id).orElseThrow();
            helper.assertTrue(ship.crew().roleOf(owner.getUUID()) == Role.OWNER, "the launcher should own the ship");
            helper.assertTrue(ship.anchored(), "a launched ship should lie at anchor");

            helper.assertTrue(ShipHelm.wheel(owner, ship).ok(), "the owner should take the wheel");
            helper.assertTrue(ShipPilots.shipOf(owner).filter(s -> s == id).isPresent(), "the owner is at the wheel");
            helper.assertTrue(ShipHelm.weigh(owner, ShipStore.get(server).ship(id).orElseThrow()).ok(),
                    "the owner should weigh anchor");
            helper.assertTrue(!ShipStore.get(server).ship(id).orElseThrow().anchored(), "the anchor is up");
            ShipSailing.setThrottle(server, id, Throttle.FULL_AHEAD);
        } catch (RuntimeException e) {
            server.getPlayerList().remove(owner);
            throw e;
        }
        double startX = ShipStore.get(server).ship(id).orElseThrow().pose().x();

        helper.runAfterDelay(SAIL_TICKS, () -> {
            try {
                ShipRecord now = ShipStore.get(server).ship(id).orElseThrow();
                helper.assertTrue(ShipSailing.underWay(id), "the ship should be under way");
                helper.assertTrue(ShipHelm.anchor(owner, now).ok(), "the owner should drop anchor");
            } catch (RuntimeException e) {
                ShipPilots.release(owner);
                server.getPlayerList().remove(owner);
                throw e;
            }
        });
        helper.runAfterDelay(SAIL_TICKS + ANCHOR_TICKS, () -> {
            try {
                ShipRecord now = ShipStore.get(server).ship(id).orElseThrow();
                helper.assertTrue(now.anchored(), "the anchor should be down once the ship stopped");
                helper.assertTrue(!ShipSailing.underWay(id), "an anchored ship is at rest");
                helper.assertTrue(ShipSailing.pose(now).x() > startX + 0.5, "the ship should have sailed ahead");
                // At anchor, the telegraph does nothing.
                ShipSailing.setThrottle(server, id, Throttle.FULL_AHEAD);
            } catch (RuntimeException e) {
                ShipPilots.release(owner);
                server.getPlayerList().remove(owner);
                throw e;
            }
        });
        helper.runAfterDelay(SAIL_TICKS + ANCHOR_TICKS + 20, () -> {
            try {
                ShipRecord now = ShipStore.get(server).ship(id).orElseThrow();
                helper.assertTrue(!ShipSailing.underWay(id), "an anchored ship should not answer the telegraph");
                ShipPilots.release(owner);
                ShipTransfer.Result moored = ShipServer.moor(server, id);
                helper.assertTrue(moored.ok(), "mooring refused: " + moored.message().getString());
                BlockPos helm = BlockPos.containing(now.pose().x(), now.pose().y(), now.pose().z());
                Workboat.clear(level, helm.subtract(Workboat.HELM));
                helper.succeed();
            } finally {
                ShipPilots.release(owner);
                server.getPlayerList().remove(owner);
            }
        });
    }

    /** A stranger aboard an owned ship reaches its chest but may not open it, take the wheel or drop anchor. */
    static void strangerCannotPilotOrOpen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        if (!ShipTransferTests.preflight(helper, server)) {
            return;
        }
        BlockPos origin = helper.absolutePos(DECK_IN_BASIN);
        Workboat.build(level, origin);
        ServerPlayer owner = helper.makeMockServerPlayerInLevel();
        ServerPlayer stranger = helper.makeMockServerPlayerInLevel();
        try {
            int id = launchOwned(helper, level, origin, owner);
            if (id < 0) {
                return;
            }
            ShipRecord ship = ShipStore.get(server).ship(id).orElseThrow();
            standBesideChest(stranger, ship);
            BlockPos chest = plot(ship, Workboat.CHEST);
            helper.assertTrue(stranger.isWithinBlockInteractionRange(chest, 1.0), "the stranger reaches the chest");

            helper.assertTrue(!ShipHelm.wheel(stranger, ship).ok(), "a stranger may not take the wheel");
            helper.assertTrue(ShipPilots.shipOf(stranger).isEmpty(), "the stranger is not at the wheel");
            helper.assertTrue(!ShipHelm.weigh(stranger, ship).ok(), "a stranger may not weigh anchor");
            helper.assertTrue(!ShipHelm.moor(stranger, ship).ok(), "a stranger may not moor the ship");
            helper.assertTrue(ShipUse.refusesUse(stranger, level, chest) != null, "the chest refuses a stranger");
            helper.assertTrue(ShipUse.refusesBreak(stranger, level, chest) != null, "a stranger may not break blocks");
            stranger.gameMode.useItemOn(stranger, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                    hit(chest, Direction.UP));
            helper.assertFalse(stranger.containerMenu instanceof ChestMenu, "the chest should not open for a stranger");
            helper.assertTrue(!ShipHelm.claim(stranger, ship).ok(), "an owned ship cannot be claimed");
            // The anchor block aboard answers like the capstan: a stranger is refused and the ship stays anchored.
            BlockPos anchor = plot(ship, new BlockPos(6, 1, 1));
            level.setBlock(anchor, ModBlocks.block("anchor").defaultBlockState(), Block.UPDATE_ALL);
            helper.assertTrue(stranger.gameMode.useItemOn(stranger, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                    hit(anchor, Direction.UP)).consumesAction(), "the anchor block aboard should answer");
            helper.assertTrue(ShipStore.get(server).ship(id).orElseThrow().anchored(),
                    "a stranger at the anchor block should not weigh anchor");
            level.setBlock(anchor, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);

            mooredAndCleared(helper, level, server, id, origin);
        } finally {
            server.getPlayerList().remove(owner);
            server.getPlayerList().remove(stranger);
        }
    }

    /** A crew member opens the chest but may not take the wheel; made captain, they may. */
    static void crewOpensContainers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        if (!ShipTransferTests.preflight(helper, server)) {
            return;
        }
        BlockPos origin = helper.absolutePos(DECK_IN_BASIN);
        Workboat.build(level, origin);
        ServerPlayer owner = helper.makeMockServerPlayerInLevel();
        ServerPlayer hand = helper.makeMockServerPlayerInLevel();
        try {
            int id = launchOwned(helper, level, origin, owner);
            if (id < 0) {
                return;
            }
            ShipStore store = ShipStore.get(server);
            ShipRecord ship = store.ship(id).orElseThrow();
            store.put(ship.withCrew(ship.crew().with(hand.getUUID(), Role.CREW).crew()));
            ship = store.ship(id).orElseThrow();
            standBesideChest(hand, ship);
            BlockPos chest = plot(ship, Workboat.CHEST);

            hand.gameMode.useItemOn(hand, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit(chest, Direction.UP));
            helper.assertTrue(hand.containerMenu instanceof ChestMenu, "the chest should open for the crew");
            hand.closeContainer();
            helper.assertTrue(!ShipHelm.wheel(hand, ship).ok(), "crew may not take the wheel");

            store.put(ship.withCrew(ship.crew().with(hand.getUUID(), Role.CAPTAIN).crew()));
            ship = store.ship(id).orElseThrow();
            helper.assertTrue(ShipHelm.wheel(hand, ship).ok(), "a captain may take the wheel");
            ShipPilots.release(hand);

            mooredAndCleared(helper, level, server, id, origin);
        } finally {
            ShipPilots.release(hand);
            server.getPlayerList().remove(owner);
            server.getPlayerList().remove(hand);
        }
    }

    /** Launches the workboat at {@code origin} as {@code owner}; the ship id, or -1 after failing the test. */
    private static int launchOwned(GameTestHelper helper, ServerLevel level, BlockPos origin, ServerPlayer owner) {
        owner.snapTo(origin.getX() + 4.5, origin.getY() + 1, origin.getZ() + 2.5, 0.0F, 0.0F);
        ShipTransfer.Result launched = ShipTransfer.launch(level, origin.offset(Workboat.HELM),
                ShipTransfer.StopAt.NONE, owner);
        if (!launched.ok()) {
            helper.fail("launch refused: " + launched.message().getString());
            return -1;
        }
        ServerShipBodies.refresh(level.getServer());
        return launched.shipId();
    }

    /** Puts {@code player} on the deck beside the chest, looking along the launch heading. */
    private static void standBesideChest(ServerPlayer player, ShipRecord ship) {
        ShipTransform at = ship.transform();
        Point3 local = new Point3(ship.helm().x() + 4 - Workboat.HELM.getX() + 0.5,
                ship.helm().y() + 1 - Workboat.HELM.getY(), ship.helm().z() + 2 - Workboat.HELM.getZ() + 0.5);
        Point3 stand = at.toWorld(local);
        // A new player faces a random way: set the look explicitly.
        player.snapTo(stand.x(), stand.y(), stand.z(), -90.0F, 30.0F);
    }

    /** Moors ship {@code id} where it was launched and clears the workboat, then succeeds. */
    private static void mooredAndCleared(GameTestHelper helper, ServerLevel level, MinecraftServer server, int id,
            BlockPos origin) {
        ShipTransfer.Result moored = ShipServer.moor(server, id);
        if (!moored.ok()) {
            helper.fail("mooring refused: " + moored.message().getString());
            return;
        }
        Workboat.clear(level, origin);
        helper.succeed();
    }

    /** The plot position of workboat cell {@code rel}. */
    private static BlockPos plot(ShipRecord ship, BlockPos rel) {
        return new BlockPos(ship.plotOrigin().x() + ship.helm().x() + rel.getX() - Workboat.HELM.getX(),
                ship.plotOrigin().y() + ship.helm().y() + rel.getY() - Workboat.HELM.getY(),
                ship.plotOrigin().z() + ship.helm().z() + rel.getZ() - Workboat.HELM.getZ());
    }

    /** A hit on {@code face} of plot block {@code pos}, at the face's centre, as the client sends it. */
    private static BlockHitResult hit(BlockPos pos, Direction face) {
        Vec3 centre = Vec3.atCenterOf(pos).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        return new BlockHitResult(centre, face, pos, false);
    }
}
