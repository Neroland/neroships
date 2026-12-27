package za.co.neroland.neroships.gametest;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import za.co.neroland.nerolandcore.freight.Freight;
import za.co.neroland.nerolandcore.freight.FreightConformance;
import za.co.neroland.nerolandcore.freight.FreightPlace;
import za.co.neroland.nerolandcore.freight.FreightState;
import za.co.neroland.nerolandcore.freight.FreightTicket;
import za.co.neroland.neroships.block.BerthMarkerBlockEntity;
import za.co.neroland.neroships.block.FittingBlock;
import za.co.neroland.neroships.command.Workboat;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.server.ShipFreight;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.server.ShipServer;
import za.co.neroland.neroships.server.Voyages;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.berth.BerthPlan;
import za.co.neroland.neroships.ship.berth.Lie;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.motion.Throttle;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;
import za.co.neroland.neroships.ship.voyage.Stop;
import za.co.neroland.neroships.ship.voyage.Voyage;

/**
 * Colony freight on a real ship, on the {@code sailing_basin} structure. A workboat calls at a berth across the basin
 * and at one far away. The provider passes Core's {@link FreightConformance}; then the boat sails to the near berth
 * with goods for it aboard, which arrive when she docks and can be collected exactly once, and goods waiting there
 * come aboard. Mooring her sends those back to their sender.
 */
final class ShipFreightTests {

    private static final BlockPos DECK_IN_BASIN = new BlockPos(2, 4, 6);
    private static final BlockPos MARKER = new BlockPos(22, 4, 9);
    private static final int FAR = 5_000;

    private ShipFreightTests() {
    }

    private static List<ItemStack> goods() {
        ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
        worn.setDamageValue(7);
        return List.of(new ItemStack(Items.BREAD, 64), worn);
    }

    static void shipCarriesColonyFreight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        if (!ShipTransferTests.preflight(helper, server)) {
            return;
        }
        BlockPos origin = helper.absolutePos(DECK_IN_BASIN);
        BlockPos post = helper.absolutePos(MARKER);
        BlockPos away = post.offset(FAR, 0, 0);
        FreightPlace near = new FreightPlace(level.dimension(), post, 4);
        FreightPlace far = new FreightPlace(level.dimension(), away, 32);
        Stop nearBerth = stop(level, post);
        Stop farBerth = stop(level, away);
        Workboat.build(level, origin);
        level.setBlock(post, ModBlocks.block("berth_marker").defaultBlockState()
                .setValue(FittingBlock.FACING, Direction.WEST), Block.UPDATE_CLIENTS);
        ServerPlayer pilot = helper.makeMockServerPlayerInLevel();
        int[] id = {0};
        List<FreightTicket> tickets = new ArrayList<>();
        Steps.of(helper).cleanup(() -> {
            ShipPilots.release(pilot);
            server.getPlayerList().remove(pilot);
            level.setBlock(post, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }).then(() -> {
            ((BerthMarkerBlockEntity) level.getBlockEntity(post)).setPlan(new BerthPlan(Lie.BOW_IN, 17, 6, 1));
            ShipTransfer.Result launched = ShipTransfer.launch(level, origin.offset(Workboat.HELM),
                    ShipTransfer.StopAt.NONE, pilot);
            helper.assertTrue(launched.ok(), "launch refused: " + launched.message().getString());
            id[0] = launched.shipId();
            ShipStore store = ShipStore.get(server);
            ShipRecord ship = store.ship(id[0]).orElseThrow();
            helper.assertTrue(quotes(server, near, far) == 0, "a ship without a route should offer nothing");
            store.setVoyage(id[0], Voyage.EMPTY.with(nearBerth));
            helper.assertTrue(quotes(server, near, far) == 0, "a ship with one end only should offer nothing");
            store.setVoyage(id[0], Voyage.EMPTY.with(nearBerth).with(farBerth));
            store.put(ship.withCrew(ship.crew().withPublicBoarding(false)));
            helper.assertTrue(quotes(server, near, far) == 0, "a ship closed to visitors should offer nothing");
            store.put(ship);
            helper.assertTrue(quotes(server, near, far) == 1, "a ship with a berth at both ends should offer a run");

            new FreightConformance(ShipFreight.INSTANCE, server, far, near,
                    new FreightPlace(level.dimension(), away.offset(FAR, 0, 0), 32), ShipFreightTests::goods)
                    .verify(number -> {
                        ShipFreight.docked(server, ship, farBerth);
                        ShipFreight.docked(server, ship, nearBerth);
                    });

            // One load aboard for the near place, picked up at the far one, and one waiting at the near place.
            tickets.add(ship(server, far, near));
            ShipFreight.docked(server, ship, farBerth);
            tickets.add(ship(server, near, far));
            helper.assertTrue(state(server, tickets.get(0)) == FreightState.MOVING
                    && state(server, tickets.get(1)) == FreightState.WAITING, "one should be aboard and one waiting");
            helper.assertTrue(Voyages.view(server, ship, 0).freight() == 1, "the Route page should count one shipment");

            pilot.snapTo(origin.getX() + 4.5, origin.getY() + 1, origin.getZ() + 2.5, 0.0F, 0.0F);
            ShipPilots.take(pilot, ship);
            ShipSailing.weigh(server, id[0]);
            return true;
        }).then(() -> {
            helper.assertTrue(state(server, tickets.get(0)) == FreightState.MOVING, "nothing arrives under way");
            helper.assertTrue(Freight.collect(server, tickets.get(0)).isEmpty(), "goods under way stay aboard");
            ShipSailing.setThrottle(server, id[0], Throttle.FULL_AHEAD);
            return ShipSailing.pose(ShipStore.get(server).ship(id[0]).orElseThrow()).x()
                    > origin.getX() + Workboat.HELM.getX() + 1.5;
        }).then(() -> {
            ShipSailing.setThrottle(server, id[0], Throttle.STOP);
            return ShipStore.get(server).ship(id[0]).orElseThrow().anchored() && !ShipSailing.docking(id[0]);
        }).then(() -> {
            helper.assertTrue(state(server, tickets.get(0)) == FreightState.ARRIVED, "docking should deliver");
            same(helper, Freight.collect(server, tickets.get(0)));
            helper.assertTrue(Freight.collect(server, tickets.get(0)).isEmpty(), "goods should come out once");
            helper.assertTrue(state(server, tickets.get(1)) == FreightState.MOVING
                    && ShipFreight.aboard(server, id[0]) == 1, "the waiting goods should be aboard");
            ShipPilots.release(pilot);
            ShipTransfer.Result moored = ShipServer.moor(server, id[0]);
            helper.assertTrue(moored.ok(), "mooring refused: " + moored.message().getString());
            return true;
        }).then(() -> state(server, tickets.get(1)) == FreightState.RETURNED).then(() -> {
            same(helper, Freight.collect(server, tickets.get(1)));
            helper.assertTrue(Freight.collect(server, tickets.get(1)).isEmpty()
                    && state(server, tickets.get(1)) == FreightState.UNKNOWN, "returned goods should come out once");
            helper.assertTrue(quotes(server, near, far) == 0, "a moored ship should offer nothing");
            Workboat.clear(level, helper.absolutePos(new BlockPos(10, 4, 8)));
            return true;
        }).start();
    }

    private static Stop stop(ServerLevel level, BlockPos pos) {
        return new Stop(level.dimension().identifier().toString(), new Cell(pos.getX(), pos.getY(), pos.getZ()), "");
    }

    private static long quotes(MinecraftServer server, FreightPlace from, FreightPlace to) {
        return Freight.quotes(server, from, to).stream().filter(q -> q.provider().equals(ShipFreight.ID)).count();
    }

    private static FreightTicket ship(MinecraftServer server, FreightPlace from, FreightPlace to) {
        return Freight.ship(server, ShipFreight.ID, from, to, goods()).orElseThrow();
    }

    private static FreightState state(MinecraftServer server, FreightTicket ticket) {
        return Freight.status(server, ticket).state();
    }

    private static void same(GameTestHelper helper, List<ItemStack> got) {
        List<ItemStack> want = goods();
        helper.assertTrue(got.size() == want.size() && ItemStack.matches(want.get(0), got.get(0))
                && ItemStack.matches(want.get(1), got.get(1)), "the goods should come out unchanged, not " + got);
    }
}
