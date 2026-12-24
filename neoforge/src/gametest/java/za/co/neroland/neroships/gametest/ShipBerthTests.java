package za.co.neroland.neroships.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import za.co.neroland.neroships.block.BerthMarkerBlockEntity;
import za.co.neroland.neroships.block.FittingBlock;
import za.co.neroland.neroships.command.Workboat;
import za.co.neroland.neroships.menu.BerthMenu;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.server.Berths;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.server.ShipServer;
import za.co.neroland.neroships.server.Voyages;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.berth.BerthPlan;
import za.co.neroland.neroships.ship.berth.Lie;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.motion.Throttle;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;
import za.co.neroland.neroships.ship.voyage.Stop;
import za.co.neroland.neroships.ship.voyage.Voyage;

/**
 * Docking against the real server, on the {@code sailing_basin} structure. A Berth Marker in the wall across the basin
 * is set through its own screen; a workboat sails a little ahead, is stopped, eased two blocks sideways and on against
 * the wall, and lies at anchor there, exactly on the grid. The berth is on the ship's route, so the course moves on to
 * the next stop; it is saved as her home berth at the helm; and she moors from it, which forgets the route.
 */
final class ShipBerthTests {

    private static final BlockPos DECK_IN_BASIN = new BlockPos(2, 4, 6);
    /** In the wall across the basin, facing the ship. */
    private static final BlockPos MARKER = new BlockPos(22, 4, 9);
    private static final BerthPlan PLAN = new BerthPlan(Lie.BOW_IN, 17, 6, 1);
    /** Where the helm ends up: the bow one block off the wall, two blocks south of where the ship was launched. */
    private static final BlockPos BERTHED_DECK = new BlockPos(10, 4, 8);

    private ShipBerthTests() {
    }

    static void shipDocksInABerth(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        if (!ShipTransferTests.preflight(helper, server)) {
            return;
        }
        BlockPos origin = helper.absolutePos(DECK_IN_BASIN);
        BlockPos post = helper.absolutePos(MARKER);
        Workboat.build(level, origin);
        level.setBlock(post, ModBlocks.block("berth_marker").defaultBlockState()
                .setValue(FittingBlock.FACING, Direction.WEST), Block.UPDATE_CLIENTS);
        ServerPlayer pilot = helper.makeMockServerPlayerInLevel();
        int[] id = {0};
        int[] waited = {0};
        Steps.of(helper).cleanup(() -> {
            ShipPilots.release(pilot);
            server.getPlayerList().remove(pilot);
            level.setBlock(post, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }).then(() -> {
            BerthMarkerBlockEntity marker = (BerthMarkerBlockEntity) level.getBlockEntity(post);
            pilot.snapTo(post.getX() - 1.5, post.getY() + 1, post.getZ() + 0.5, 0.0F, 0.0F);
            Berths.use(level, post, pilot);
            helper.assertTrue(pilot.containerMenu instanceof BerthMenu, "the marker should open its screen");
            BerthMenu menu = (BerthMenu) pilot.containerMenu;
            for (int button : new int[] {Lie.BOW_IN.ordinal(), BerthMenu.stepButton(BerthMenu.LENGTH, 2),
                    BerthMenu.stepButton(BerthMenu.BEAM, 1), BerthMenu.stepButton(BerthMenu.BEAM, 1),
                    BerthMenu.stepButton(BerthMenu.OFFSET, 2)}) {
                helper.assertTrue(menu.clickMenuButton(pilot, button), "button " + button + " should work");
            }
            helper.assertTrue(marker.plan().equals(PLAN), "the buttons should set the berth: " + marker.plan());
            pilot.closeContainer();

            ShipTransfer.Result launched = ShipTransfer.launch(level, origin.offset(Workboat.HELM));
            helper.assertTrue(launched.ok(), "launch refused: " + launched.message().getString());
            id[0] = launched.shipId();
            ShipRecord ship = ShipStore.get(server).ship(id[0]).orElseThrow();
            pilot.snapTo(origin.getX() + 4.5, origin.getY() + 1, origin.getZ() + 2.5, 0.0F, 0.0F);
            helper.assertTrue(!Voyages.edit(pilot, ship, ShipPayloads.HelmEdit.ADD_STOP, 0).ok(),
                    "a berth the ship does not lie in should not be saved");
            String dimension = level.dimension().identifier().toString();
            ShipStore.get(server).setVoyage(id[0], Voyage.EMPTY
                    .with(new Stop(dimension, new Cell(post.getX(), post.getY(), post.getZ()), ""))
                    .with(new Stop(dimension, new Cell(post.getX() + 500, post.getY(), post.getZ()), "Far Pier"))
                    .headingFor(0));
            ShipPilots.take(pilot, ship);
            ShipSailing.weigh(server, id[0]);
            return true;
        }).then(() -> {
            // A ship that has not been under way stays where it is, however near the berth.
            helper.assertTrue(!ShipSailing.docking(id[0]), "a ship should not dock before it has sailed");
            return ++waited[0] > 20;
        }).then(() -> {
            ShipSailing.setThrottle(server, id[0], Throttle.FULL_AHEAD);
            return pose(server, id[0]).x() > origin.getX() + Workboat.HELM.getX() + 1.5;
        }).then(() -> {
            ShipSailing.setThrottle(server, id[0], Throttle.STOP);
            return ShipSailing.docking(id[0]);
        }).then(() -> ShipStore.get(server).ship(id[0]).orElseThrow().anchored()).then(() -> {
            BlockPos helm = helper.absolutePos(BERTHED_DECK).offset(Workboat.HELM);
            ShipPose at = pose(server, id[0]);
            helper.assertTrue(at.x() == helm.getX() + 0.5 && at.z() == helm.getZ() + 0.5 && at.yaw() == 0,
                    "the ship should lie exactly in its berth, not at " + at.x() + " " + at.z() + " " + at.yaw());
            helper.assertTrue(!ShipSailing.docking(id[0]) && !ShipSailing.underWay(id[0]), "docking should be over");
            ShipStore store = ShipStore.get(server);
            ShipRecord ship = store.ship(id[0]).orElseThrow();
            helper.assertTrue(store.voyage(id[0]).course() == 1, "the course should move on to the next stop");
            helper.assertTrue(!Voyages.edit(pilot, ship, ShipPayloads.HelmEdit.ADD_STOP, 0).ok(),
                    "a berth should be on the route only once");
            helper.assertTrue(!Voyages.edit(pilot, ship, ShipPayloads.HelmEdit.SET_COURSE, 0).ok(),
                    "no course should be set for the berth she lies in");
            helper.assertTrue(Voyages.edit(pilot, ship, ShipPayloads.HelmEdit.SET_HOME, 0).ok()
                    && store.voyage(id[0]).home().isPresent(), "the berth should become her home");
            ShipPayloads.HelmRoute seen = Voyages.view(server, ship, 0);
            helper.assertTrue(seen.docked() && seen.stops().size() == 2 && seen.stops().get(1).distance() > 400
                    && !seen.stops().get(0).gone(), "the route page should list both stops: " + seen);
            ShipPilots.release(pilot);
            ShipTransfer.Result moored = ShipServer.moor(server, id[0]);
            helper.assertTrue(moored.ok(), "mooring refused: " + moored.message().getString());
            helper.assertTrue(store.voyage(id[0]).isEmpty(), "a moored ship should leave no route behind");
            Workboat.clear(level, helm.subtract(Workboat.HELM));
            return true;
        }).start();
    }

    private static ShipPose pose(MinecraftServer server, int id) {
        return ShipSailing.pose(ShipStore.get(server).ship(id).orElseThrow());
    }
}
