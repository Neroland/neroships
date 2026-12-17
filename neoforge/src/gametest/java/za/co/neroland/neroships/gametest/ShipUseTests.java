package za.co.neroland.neroships.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.block.ShipHelmBlock;
import za.co.neroland.neroships.command.Workboat;
import za.co.neroland.neroships.entity.SeatEntity;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.server.ServerShipBodies;
import za.co.neroland.neroships.server.ShipServer;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;
import za.co.neroland.neroships.ship.use.PlotSpace;

/**
 * Using a ship's blocks aboard, on the {@code sailing_basin} structure. The workboat is launched, then moved and turned
 * 60 degrees (a pose off the block grid). A player standing on its deck reaches the chest through the one reach rule,
 * opens it through the game mode exactly as the use-item packet would, and the open menu stays valid; a player far
 * away does not reach it, and once the ship has moved away the open menu is no longer valid. The player then pulls the
 * lever, places a furnace (which lands in the plot, facing the way the player looks on board), is refused a block
 * that would stand outside the ship, breaks the placed furnace in creative, and is refused breaking the helm; the far
 * player is refused a break. Right-clicking the afloat helm does not launch it again, and a captain's chair set
 * aboard seats the player on the ship afloat. The ship then moors.
 */
final class ShipUseTests {

    /** The deck's north-west corner inside the basin (as in the sailing test). */
    private static final BlockPos DECK_IN_BASIN = new BlockPos(2, 4, 6);
    /** The ship's yaw for the test: off the grid on purpose. */
    private static final double SHIP_YAW = 60.0;
    /** The plot-space yaw the player looks along while aboard: east. A furnace placed then faces west. */
    private static final float PLOT_LOOK = -90.0F;

    private ShipUseTests() {
    }

    /** A deck player reaches, uses, places and breaks ship blocks; a far player does not; the rules hold. */
    static void useShipBlocksAboard(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        BlockPos origin = helper.absolutePos(DECK_IN_BASIN);
        if (!ShipTransferTests.preflight(helper, server)) {
            return;
        }
        Workboat.build(level, origin);
        ShipTransfer.Result launched = ShipTransfer.launch(level, origin.offset(Workboat.HELM));
        if (!launched.ok()) {
            helper.fail("launch refused: " + launched.message().getString());
            return;
        }
        int id = launched.shipId();
        ShipStore store = ShipStore.get(server);
        ShipRecord ship = store.ship(id).orElseThrow();
        ShipPose launchPose = ship.pose();
        ShipPose turned = new ShipPose(launchPose.x() + 1.25, launchPose.y(), launchPose.z() + 0.5, SHIP_YAW);
        store.put(ship.withPose(turned));
        ServerShipBodies.refresh(server);
        ShipTransform at = new ShipTransform(turned, ship.pivot());

        BlockPos plotChest = plot(ship, Workboat.CHEST);
        BlockPos plotHelm = plot(ship, Workboat.HELM);
        BlockPos plotLever = plot(ship, Workboat.LEVER);
        BlockPos plotLamp = plot(ship, Workboat.LAMP);
        BlockPos plotDeckUnderNewFurnace = plot(ship, new BlockPos(4, 0, 3));
        BlockPos plotNewFurnace = plotDeckUnderNewFurnace.above();

        // Aboard: on the open deck beside the chest, the deck top under the feet.
        Point3 standLocal = local(ship, new BlockPos(4, 1, 2)).plus(new Point3(0.5, 0.0, 0.5));
        Point3 stand = at.toWorld(standLocal);
        ServerPlayer aboard = helper.makeMockServerPlayerInLevel();
        aboard.setGameMode(GameType.CREATIVE);
        // A new living entity faces a random way: set the look explicitly (world yaw = plot yaw + ship yaw).
        float worldLook = PlotSpace.yawToWorld(PLOT_LOOK, SHIP_YAW);
        aboard.snapTo(stand.x(), stand.y(), stand.z(), worldLook, 30.0F);
        ServerPlayer far = helper.makeMockServerPlayerInLevel();
        far.setGameMode(GameType.CREATIVE);
        far.snapTo(stand.x() + 14.0, stand.y(), stand.z(), 90.0F, 0.0F);
        try {
            // The reach rule: the deck player reaches the plot chest, the far one does not.
            helper.assertTrue(aboard.isWithinBlockInteractionRange(plotChest, 1.0),
                    "a player on deck should reach the ship's chest");
            helper.assertFalse(far.isWithinBlockInteractionRange(plotChest, 1.0),
                    "a player far from the ship should not reach its chest");

            // Use: open the chest as the use-item packet would.
            aboard.gameMode.useItemOn(aboard, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit(plotChest,
                    Direction.UP));
            helper.assertTrue(aboard.containerMenu instanceof ChestMenu, "the ship's chest should open");
            helper.assertTrue(aboard.containerMenu.stillValid(aboard), "the open chest should stay valid aboard");
            helper.assertTrue(aboard.containerMenu.getSlot(13).getItem().is(Items.DIAMOND),
                    "the chest should show its contents");
            // The ship moves away: the menu is no longer valid.
            store.put(ship.withPose(turned.at(turned.x() + 40.0, turned.y(), turned.z())));
            ServerShipBodies.refresh(server);
            helper.assertFalse(aboard.containerMenu.stillValid(aboard),
                    "the open chest should not stay valid once the ship has moved away");
            store.put(ship.withPose(turned));
            ServerShipBodies.refresh(server);
            aboard.closeContainer();

            // Use: the lever.
            boolean wasPowered = level.getBlockState(plotLever).getValue(LeverBlock.POWERED);
            aboard.gameMode.useItemOn(aboard, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit(plotLever,
                    Direction.UP));
            helper.assertTrue(level.getBlockState(plotLever).getValue(LeverBlock.POWERED) != wasPowered,
                    "the ship's lever should toggle");

            // Place: a furnace on the deck lands in the plot, facing the player as seen on board.
            ItemStack furnace = new ItemStack(Items.FURNACE);
            aboard.setItemInHand(InteractionHand.MAIN_HAND, furnace);
            aboard.gameMode.useItemOn(aboard, level, furnace, InteractionHand.MAIN_HAND, hit(plotDeckUnderNewFurnace,
                    Direction.UP));
            BlockState placed = level.getBlockState(plotNewFurnace);
            helper.assertTrue(placed.is(Blocks.FURNACE), "a furnace placed on deck should land in the ship");
            helper.assertTrue(placed.is(Blocks.FURNACE) && placed.getValue(FurnaceBlock.FACING) == Direction.WEST,
                    "the placed furnace should face the player on board");
            helper.assertTrue(Math.abs(aboard.getYRot() - worldLook) < 1.0e-4F,
                    "the player's yaw should be back in world space after the use");

            // Place: a block on top of the lamp would stand outside the ship's size, and is refused.
            ItemStack planks = new ItemStack(Items.OAK_PLANKS);
            aboard.setItemInHand(InteractionHand.MAIN_HAND, planks);
            aboard.gameMode.useItemOn(aboard, level, planks, InteractionHand.MAIN_HAND, hit(plotLamp, Direction.UP));
            helper.assertTrue(level.getBlockState(plotLamp.above()).isAir(),
                    "a block outside the ship's size should be refused");
            aboard.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

            // Break: the placed furnace (creative), the helm (refused), and from afar (refused).
            int maxY = level.getMaxY();
            far.gameMode.handleBlockBreakAction(plotNewFurnace,
                    ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, Direction.UP, maxY, 1);
            helper.assertTrue(level.getBlockState(plotNewFurnace).is(Blocks.FURNACE),
                    "a player far from the ship should not break its blocks");
            aboard.gameMode.handleBlockBreakAction(plotNewFurnace,
                    ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, Direction.UP, maxY, 2);
            helper.assertTrue(level.getBlockState(plotNewFurnace).isAir(), "a block aboard should break");
            aboard.gameMode.handleBlockBreakAction(plotHelm, ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK,
                    Direction.UP, maxY, 3);
            helper.assertTrue(level.getBlockState(plotHelm).getBlock() instanceof ShipHelmBlock,
                    "the helm of an afloat ship should not break");

            // The afloat helm does not launch its ship a second time. Other tests in the batch have ships afloat too,
            // so count the records around the call rather than expecting exactly one.
            int shipsBefore = store.snapshot().size();
            ShipTransfer.Result again = ShipTransfer.launch(level, plotHelm);
            helper.assertFalse(again.ok(), "an afloat ship's helm should not launch again");
            helper.assertTrue(store.ship(id).isPresent() && store.snapshot().size() == shipsBefore,
                    "a refused launch should not add a ship");

            // Sit: a captain's chair aboard seats the player on the ship afloat; the seat goes with the chair.
            BlockPos plotChair = plot(ship, new BlockPos(6, 1, 2));
            level.setBlock(plotChair, ModBlocks.block("captains_chair").defaultBlockState(), Block.UPDATE_ALL);
            aboard.gameMode.useItemOn(aboard, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit(plotChair,
                    Direction.UP));
            helper.assertTrue(aboard.getVehicle() instanceof SeatEntity, "a chair aboard should seat the player");
            Entity seat = aboard.getVehicle();
            aboard.stopRiding();
            if (seat != null) {
                seat.discard();
            }
            level.setBlock(plotChair, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        } finally {
            if (aboard.getVehicle() != null) {
                aboard.getVehicle().discard();
            }
            server.getPlayerList().remove(aboard);
            server.getPlayerList().remove(far);
        }

        // Back where it was launched, at the launch heading, then moor.
        store.put(store.ship(id).orElseThrow().withPose(launchPose));
        ServerShipBodies.refresh(server);
        ShipTransfer.Result moored = ShipServer.moor(server, id);
        if (!moored.ok()) {
            helper.fail("mooring refused: " + moored.message().getString());
            return;
        }
        helper.assertTrue(level.getBlockState(origin.offset(Workboat.CHEST)).is(Blocks.CHEST),
                "the chest should moor with the ship");
        Workboat.clear(level, origin);
        helper.succeed();
    }

    /** The ship-space point of workboat cell {@code rel}. */
    private static Point3 local(ShipRecord ship, BlockPos rel) {
        return new Point3(ship.helm().x() + rel.getX() - Workboat.HELM.getX(),
                ship.helm().y() + rel.getY() - Workboat.HELM.getY(),
                ship.helm().z() + rel.getZ() - Workboat.HELM.getZ());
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
