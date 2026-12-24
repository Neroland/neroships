package za.co.neroland.neroships.gametest;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import za.co.neroland.neroships.command.Workboat;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.server.LaunchSurvey;
import za.co.neroland.neroships.server.ShipServer;
import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.ShipBlocks;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.hull.HullOptions;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.HullPairs;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * The launch preview's report and the launch it leads to, on the {@code sailing_basin} structure: a workboat joined to a
 * short pier that carries another helm.
 */
final class LaunchPreviewTests {

    private static final BlockPos DECK_IN_BASIN = new BlockPos(2, 4, 6);
    /** The pier's first block, touching the bow, and the helm on its second. */
    private static final BlockPos JOINT = new BlockPos(Workboat.LENGTH, 0, 2);
    private static final BlockPos PIER = JOINT.east();

    private LaunchPreviewTests() {
    }

    /** The survey sees the pier and its helm; cutting the joining block leaves both behind, in the report and at launch. */
    static void cutLeavesThePier(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        if (!ShipTransferTests.preflight(helper, server)) {
            return;
        }
        BlockPos origin = helper.absolutePos(DECK_IN_BASIN);
        int boat = Workboat.build(level, origin).size();
        BlockPos helm = origin.offset(Workboat.HELM);
        BlockPos joint = origin.offset(JOINT);
        BlockPos pier = origin.offset(PIER);
        level.setBlock(joint, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(pier, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(pier.above(), level.getBlockState(helm), Block.UPDATE_CLIENTS);

        ShipPayloads.LaunchView all = LaunchSurvey.of(level, helm, HullOptions.NONE, null).view();
        helper.assertTrue(all.ready(), "nothing should stop the whole hull");
        helper.assertTrue(all.blocks() == boat + 3, "the pier should count: " + all.blocks());
        helper.assertTrue(marked(all, pier.above(), LaunchSurvey.Mark.WARNING), "the second helm should be marked");
        helper.assertTrue(!Double.isNaN(all.waterline()) && all.under() > 0, "she lies in water deeper than her draft");
        helper.assertTrue(level.getBlockState(joint).is(Blocks.STONE), "a survey changes nothing");

        HullOptions cut = HullOptions.NONE.withCut(Set.of(ShipBlocks.cell(joint)), true).withBowTurned();
        ShipPayloads.LaunchView boatOnly = LaunchSurvey.of(level, helm, cut, null).view();
        helper.assertTrue(boatOnly.ready() && boatOnly.changed(), "the cut hull should be ready");
        helper.assertTrue(boatOnly.blocks() == boat, "only the boat should be left: " + boatOnly.blocks());
        helper.assertTrue(marked(boatOnly, joint, LaunchSurvey.Mark.CUT), "the cut block should be marked");
        helper.assertTrue(boatOnly.bow() == Heading.SOUTH.ordinal(), "the bow should have turned from east to south");

        ShipTransfer.Result launched = ShipTransfer.launch(level, helm, cut, ShipTransfer.StopAt.NONE, null, null);
        helper.assertTrue(launched.ok(), "launch refused: " + launched.message().getString());
        ShipRecord ship = ShipStore.get(server).ship(launched.shipId()).orElseThrow();
        helper.assertTrue(ship.bow() == Heading.SOUTH, "the ship should keep the chosen bow");
        helper.assertTrue(level.getBlockState(joint).is(Blocks.STONE) && level.getBlockState(pier).is(Blocks.STONE)
                && !level.getBlockState(pier.above()).isAir(), "the pier should stay behind");
        helper.assertTrue(level.getBlockState(helm).isAir(), "the boat should have left the world grid");
        helper.assertTrue(ShipServer.moor(server, launched.shipId()).ok(), "mooring refused");
        Workboat.clear(level, origin);
        for (BlockPos p : new BlockPos[] {pier.above(), pier, joint}) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        helper.succeed();
    }

    /** A trimmed side that runs through a door stops the launch; cutting takes both halves of it. */
    static void trimNeverSplitsADoor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (!ShipTransferTests.preflight(helper, level.getServer())) {
            return;
        }
        BlockPos origin = helper.absolutePos(DECK_IN_BASIN);
        int boat = Workboat.build(level, origin).size();
        BlockPos helm = origin.offset(Workboat.HELM);
        BlockPos door = origin.offset(0, 1, 0);
        int quiet = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        level.setBlock(door, Blocks.OAK_DOOR.defaultBlockState(), quiet);
        level.setBlock(door.above(), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF,
                DoubleBlockHalf.UPPER), quiet);

        ShipPayloads.LaunchView all = LaunchSurvey.of(level, helm, HullOptions.NONE, null).view();
        helper.assertTrue(all.ready() && all.blocks() == boat + 2, "the door should sail: " + all.blocks());
        HullOptions trimmed = HullOptions.NONE.trimmed(HullOptions.Side.TOP.outward(Heading.EAST), 1,
                ShipBlocks.cell(helm), all.min(), all.min().plus(all.size()).offset(-1, -1, -1));
        ShipPayloads.LaunchView half = LaunchSurvey.of(level, helm, trimmed, null).view();
        helper.assertTrue(!half.ready() && marked(half, door, LaunchSurvey.Mark.BLOCKER), "half a door should stop it");
        helper.assertTrue(!ShipTransfer.launch(level, helm, trimmed, ShipTransfer.StopAt.NONE, null, null).ok(),
                "the launch itself should refuse it too");

        HullOptions cut = HullOptions.NONE.withCut(HullPairs.with(level, ShipBlocks.cell(door)), true);
        helper.assertTrue(cut.cuts().size() == 2, "both halves should be cut");
        ShipPayloads.LaunchView without = LaunchSurvey.of(level, helm, cut, null).view();
        helper.assertTrue(without.ready() && without.blocks() == boat, "the boat sails without the door");
        level.setBlock(door.above(), Blocks.AIR.defaultBlockState(), quiet);
        level.setBlock(door, Blocks.AIR.defaultBlockState(), quiet);
        Workboat.clear(level, origin);
        helper.succeed();
    }

    private static boolean marked(ShipPayloads.LaunchView view, BlockPos pos, LaunchSurvey.Mark mark) {
        return view.marks().contains(new ShipPayloads.MarkedCell(ShipBlocks.cell(pos), mark.ordinal()));
    }
}
