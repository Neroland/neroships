package za.co.neroland.neroships.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import za.co.neroland.neroships.command.fixture.Coaster;
import za.co.neroland.neroships.command.fixture.FixturePalette;
import za.co.neroland.neroships.command.fixture.ShipPlan;
import za.co.neroland.neroships.server.ShipBuoyancy;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.server.ShipServer;
import za.co.neroland.neroships.ship.ShipBlocks;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.motion.Throttle;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.PlotLayout;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.JournalMachine;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * Larger, heavier ships against the real world, on the empty {@code fleet_yard} structure (64 x 32 x 40), which each
 * test floods into a stone basin eight blocks deep. The fixture is the gallery's two-deck coaster (21 x 7, 790 blocks:
 * longer than a chunk, so its hull and its plot span several chunks). These tests run in their own batch (test
 * environment {@code neroships_gametest:sliced_transfers}) because a sliced transfer holds the server's one transfer
 * slot over several ticks; every step that starts a transfer first waits for the slot to be free.
 */
final class ShipFleetTests {

    /** The water's top layer, in structure Y; its surface is 8/9 of a block above. */
    private static final int WATER_TOP = 8;
    private static final double SURFACE = WATER_TOP + 8.0 / 9.0;
    private static final int SIZE_X = 64;
    private static final int SIZE_Z = 40;
    /** Blocks the coaster sails before it is stopped: more than a chunk, so it crosses a chunk boundary. */
    private static final int SAIL_DISTANCE = 18;
    /** A small slice, so the coaster launches over several ticks. */
    private static final int SMALL_BUDGET = 128;

    private ShipFleetTests() {
    }

    // ---- tests --------------------------------------------------------------------------------------------------

    /**
     * The coaster launches in slices over several ticks (its cells locked meanwhile), sails east across a chunk
     * boundary under the server tick, stops, and moors with every block and every container's contents.
     */
    static void multiChunkLaunchSailsAndMoors(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ShipPlan plan = Coaster.plan();
        BlockPos origin = helper.absolutePos(new BlockPos(4, keel(plan), 4));
        BlockPos helm = origin.offset(ShipBlocks.pos(plan.helm()));
        AtomicReference<ShipTransfer.Result> launched = new AtomicReference<>();
        AtomicReference<ShipTransfer.Result> moored = new AtomicReference<>();
        Snapshot[] original = new Snapshot[1];
        ServerPlayer[] pilot = new ServerPlayer[1];
        int[] id = {0};
        int[] ticks = {0};
        double[] startX = {0};
        BlockPos[] mooredHelm = new BlockPos[1];

        Steps.of(helper).then(() -> {
            flood(helper, level);
            FixturePalette.build(level, origin, plan);
            original[0] = Snapshot.of(level, origin, plan);
            return true;
        }).then(() -> {
            if (!Steps.idle(server)) {
                return false;
            }
            ShipTransfer.setBudgetForTests(SMALL_BUDGET);
            ShipTransfer.Result first = ShipTransfer.launch(level, helm, ShipTransfer.StopAt.NONE, null,
                    r -> {
                        // Back to the server's slice size the moment the launch ends, before another test in the
                        // batch can start a transfer at this test's small budget.
                        ShipTransfer.setBudgetForTests(0);
                        launched.set(r);
                    });
            helper.assertTrue(first.ok(), "launch refused: " + first.message().getString());
            helper.assertTrue(first.pending(), "a 790-block hull must launch over several ticks at " + SMALL_BUDGET
                    + " blocks a tick");
            if (launched.get() == null) {
                helper.assertTrue(ShipTransfer.locked(level, helm), "the helm must be locked while it moves");
            }
            return true;
        }).then(() -> {
            ShipTransfer.Result done = launched.get();
            if (done == null) {
                ticks[0]++;
                return false;
            }
            ShipTransfer.setBudgetForTests(0);
            helper.assertTrue(done.ok(), "launch failed: " + done.message().getString());
            helper.assertTrue(ticks[0] >= 2, "the launch should have taken several ticks, took " + ticks[0]);
            id[0] = done.shipId();
            ShipRecord ship = ShipStore.get(server).ship(id[0]).orElseThrow();
            helper.assertTrue(ship.state() == ShipLifecycle.AFLOAT, "the launched coaster must be afloat");
            helper.assertTrue(ship.layout() == PlotLayout.V2, "a new ship gets a version 2 plot");
            helper.assertTrue(PlotLayout.hullChunks(ship.plotOrigin(), ship.size()).length > 1,
                    "the coaster's plot must span several chunks");
            original[0].assertGone(helper, level, helm);
            helper.assertFalse(ShipTransfer.locked(level, helm), "nothing stays locked after the launch");
            pilot[0] = helper.makeMockServerPlayerInLevel();
            ShipPilots.take(pilot[0], ship);
            ShipSailing.weigh(server, id[0]);
            ShipSailing.setThrottle(server, id[0], Throttle.FULL_AHEAD);
            startX[0] = ShipSailing.pose(ship).x();
            return true;
        }).then(() -> {
            ShipRecord ship = ShipStore.get(server).ship(id[0]).orElseThrow();
            ShipPose pose = ShipSailing.pose(ship);
            helper.assertTrue(pose.yaw() == 0, "the coaster must hold its course");
            if (pose.x() < startX[0] + SAIL_DISTANCE) {
                return false;
            }
            helper.assertTrue(Math.floorDiv((int) Math.floor(startX[0]), 16)
                    != Math.floorDiv((int) Math.floor(pose.x()), 16), "the coaster must cross a chunk boundary");
            ShipSailing.setThrottle(server, id[0], Throttle.STOP);
            return true;
        }).then(() -> ShipSailing.speed(id[0]) < 1.0e-3).then(() -> {
            if (!Steps.idle(server)) {
                return false;
            }
            ShipPilots.release(pilot[0]);
            ShipSailing.settle(server, id[0]);
            ShipPose rest = ShipStore.get(server).ship(id[0]).orElseThrow().pose();
            mooredHelm[0] = BlockPos.containing(rest.x(), rest.y(), rest.z());
            helper.assertTrue(rest.nearestQuarterTurns() == 0, "the coaster must still face east");
            ShipTransfer.Result now = ShipServer.moor(server, id[0], moored::set);
            helper.assertTrue(now.ok(), "mooring refused: " + now.message().getString());
            return true;
        }).then(() -> {
            ShipTransfer.Result done = moored.get();
            if (done == null) {
                return false;
            }
            helper.assertTrue(done.ok(), "mooring failed: " + done.message().getString());
            helper.assertTrue(mooredHelm[0].getX() >= helm.getX() + SAIL_DISTANCE - 1,
                    "the coaster must moor where it sailed to");
            original[0].assertAt(helper, level, mooredHelm[0]);
            ShipTransferTests.assertIdle(helper, server, id[0]);
            ShipTransferTests.assertNoDrops(helper, level);
            original[0].remove(level, mooredHelm[0]);
            return true;
        }).cleanup(() -> {
            ShipTransfer.setBudgetForTests(0);
            if (pilot[0] != null) {
                ShipPilots.release(pilot[0]);
                server.getPlayerList().remove(pilot[0]);
            }
        }).start();
    }

    /**
     * Two coasters of the same shape, one with its bilge filled with heavy ballast: the heavy one weighs more, counts a
     * deeper draft and settles lower in the same water. Both moor back afterwards.
     */
    static void heavyShipFloatsDeeper(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ShipPlan light = Coaster.plan();
        ShipPlan heavy = ballasted(Coaster.plan());
        int keel = keel(light);
        BlockPos lightOrigin = helper.absolutePos(new BlockPos(4, keel, 4));
        BlockPos heavyOrigin = helper.absolutePos(new BlockPos(4, keel, 22));
        BlockPos lightHelm = lightOrigin.offset(ShipBlocks.pos(light.helm()));
        BlockPos heavyHelm = heavyOrigin.offset(ShipBlocks.pos(heavy.helm()));
        int[] ids = {0, 0};
        int[] waited = {0};
        Snapshot[] shots = new Snapshot[2];

        Steps.of(helper).then(() -> {
            flood(helper, level);
            FixturePalette.build(level, lightOrigin, light);
            FixturePalette.build(level, heavyOrigin, heavy);
            shots[0] = Snapshot.of(level, lightOrigin, light);
            shots[1] = Snapshot.of(level, heavyOrigin, heavy);
            return true;
        }).then(() -> launchNow(helper, server, level, lightHelm, ids, 0))
                .then(() -> launchNow(helper, server, level, heavyHelm, ids, 1))
                .then(() -> {
                    ShipStore store = ShipStore.get(server);
                    ShipRecord a = store.ship(ids[0]).orElseThrow();
                    ShipRecord b = store.ship(ids[1]).orElseThrow();
                    ShipBuoyancy.State sa = ShipBuoyancy.of(level, a);
                    ShipBuoyancy.State sb = ShipBuoyancy.of(level, b);
                    helper.assertTrue(sa != null && sb != null, "both ships must be counted");
                    boolean settled = Math.abs(sa.shownDraft() - sa.draft()) < 1.0e-3
                            && Math.abs(sb.shownDraft() - sb.draft()) < 1.0e-3;
                    // A few ticks first, so the sailing tick has floated both at their shown drafts.
                    if ((!settled || waited[0] < 3) && ++waited[0] < 400) {
                        return false;
                    }
                    helper.assertTrue(settled, "the drafts must settle");
                    double surface = helper.absolutePos(BlockPos.ZERO).getY() + SURFACE;
                    helper.assertTrue(Math.abs(a.waterline() - surface) < 0.05
                            && Math.abs(b.waterline() - surface) < 0.05, "both must float at the yard's surface "
                            + surface + ", not at " + a.waterline() + " and " + b.waterline());
                    helper.assertTrue(sb.tonnes() > sa.tonnes() + 50, "ballast must add weight ("
                            + sa.tonnes() + " t, " + sb.tonnes() + " t)");
                    helper.assertFalse(sa.overloaded() || sb.overloaded(), "neither coaster is overloaded");
                    helper.assertTrue(sb.draft() > sa.draft() + 0.3, "the heavy coaster must draw deeper ("
                            + sa.draft() + ", " + sb.draft() + ")");
                    double ya = ShipSailing.pose(a).y();
                    double yb = ShipSailing.pose(b).y();
                    double expected = sb.draft() - sa.draft();
                    helper.assertTrue(Math.abs((ya - yb) - expected) < 0.05, "the heavy coaster must sit "
                            + expected + " lower, sits " + (ya - yb) + " lower");
                    return true;
                }).then(() -> moorNow(helper, server, level, ids[0], shots[0]))
                .then(() -> moorNow(helper, server, level, ids[1], shots[1]))
                .start();
    }

    /**
     * A sliced transfer stopped part-way through its copy or its clear, as a crash would leave it, resolves to exactly
     * one copy: a launch or a mooring stopped before its sources are cleared rolls back, one stopped after completes.
     */
    static void slicedTransferRecovers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ShipPlan plan = Coaster.plan();
        BlockPos origin = helper.absolutePos(new BlockPos(4, keel(plan), 4));
        BlockPos helm = origin.offset(ShipBlocks.pos(plan.helm()));
        int blocks = plan.cells().size();
        Snapshot[] original = new Snapshot[1];

        Steps.of(helper).then(() -> {
            flood(helper, level);
            FixturePalette.build(level, origin, plan);
            original[0] = Snapshot.of(level, origin, plan);
            return true;
        }).then(() -> {
            if (!Steps.idle(server)) {
                return false;
            }
            // Everything below happens inside this one tick: no other test can take the transfer slot.
            try {
                for (ShipTransfer.StopAt stop : List.of(ShipTransfer.StopAt.MID_COPY,
                        ShipTransfer.StopAt.MID_CLEAR)) {
                    ShipTransfer.setBudgetForTests(budgetToReach(stop, blocks));
                    ShipTransfer.Result r = ShipTransfer.launch(level, helm, stop);
                    helper.assertTrue(r.ok() && r.shipId() > 0, "launch " + stop + " did not start");
                    ShipRecord ship = ShipStore.get(server).ship(r.shipId()).orElseThrow();
                    helper.assertTrue(ShipStore.get(server).journal().isPresent(), "the entry must stay open");
                    helper.assertTrue(recover(server) == JournalMachine.Recovery.ROLL_BACK,
                            "a launch stopped at " + stop + " must roll back");
                    original[0].assertAt(helper, level, helm);
                    helper.assertTrue(plotCount(level, ship) == 0, "a rolled-back launch leaves the plot empty");
                    ShipTransferTests.assertIdle(helper, server, r.shipId());
                }

                ShipTransfer.setBudgetForTests(budgetToReach(ShipTransfer.StopAt.AFTER_CLEAR, blocks));
                ShipTransfer.Result cleared = ShipTransfer.launch(level, helm, ShipTransfer.StopAt.AFTER_CLEAR);
                int id = cleared.shipId();
                helper.assertTrue(recover(server) == JournalMachine.Recovery.COMPLETE, "a cleared launch completes");
                ShipRecord ship = ShipStore.get(server).ship(id).orElseThrow();
                helper.assertTrue(ship.state() == ShipLifecycle.AFLOAT, "the completed launch is afloat");
                helper.assertTrue(plotCount(level, ship) == blocks, "the plot must hold every block");
                original[0].assertGone(helper, level, helm);

                for (ShipTransfer.StopAt stop : List.of(ShipTransfer.StopAt.MID_COPY,
                        ShipTransfer.StopAt.MID_CLEAR)) {
                    ShipTransfer.setBudgetForTests(budgetToReach(stop, blocks));
                    ShipTransfer.moor(server, id, stop);
                    helper.assertTrue(recover(server) == JournalMachine.Recovery.ROLL_BACK,
                            "a mooring stopped at " + stop + " must roll back");
                    ShipRecord still = ShipStore.get(server).ship(id).orElse(null);
                    helper.assertTrue(still != null && still.state() == ShipLifecycle.AFLOAT,
                            "a rolled-back mooring stays afloat");
                    helper.assertTrue(plotCount(level, ship) == blocks, "a rolled-back mooring keeps the plot");
                    original[0].assertGone(helper, level, helm);
                }

                ShipTransfer.setBudgetForTests(0);
                ShipPose pose = ShipStore.get(server).ship(id).orElseThrow().pose();
                BlockPos home = BlockPos.containing(pose.x(), pose.y(), pose.z());
                ShipTransfer.Result moored = ShipTransfer.moor(server, id);
                helper.assertTrue(moored.ok() && !moored.pending(), "the last mooring must finish at once");
                original[0].assertAt(helper, level, home);
                helper.assertTrue(plotCount(level, ship) == 0, "a completed mooring empties the plot");
                ShipTransferTests.assertIdle(helper, server, id);
                ShipTransferTests.assertNoDrops(helper, level);
                original[0].remove(level, home);
            } finally {
                ShipTransfer.setBudgetForTests(0);
            }
            return true;
        }).start();
    }

    // ---- helpers ------------------------------------------------------------------------------------------------

    /**
     * A slice size that reaches {@code stop} in the call that starts a transfer of {@code blocks} blocks, so the
     * transfer is not left running into the next tick: one small slice of the copy for {@code MID_COPY}; the whole copy
     * and one small slice of the clear for {@code MID_CLEAR}; the whole copy and clear, and one more operation so the
     * slice loop reaches the journal's {@code CLEARED} step, for {@code AFTER_CLEAR}.
     */
    private static int budgetToReach(ShipTransfer.StopAt stop, int blocks) {
        return switch (stop) {
            case MID_CLEAR -> blocks + 64;
            case AFTER_CLEAR -> 2 * blocks + 1;
            default -> 64;
        };
    }

    /** Launches the hull at {@code helm} once the slot is free, at the server's slice size, into {@code ids[i]}. */
    private static boolean launchNow(GameTestHelper helper, MinecraftServer server, ServerLevel level, BlockPos helm,
            int[] ids, int i) {
        if (ids[i] != 0) {
            return !ShipStore.get(server).ship(ids[i]).map(s -> s.state() != ShipLifecycle.AFLOAT).orElse(true);
        }
        if (!Steps.idle(server)) {
            return false;
        }
        ShipTransfer.Result r = ShipTransfer.launch(level, helm);
        helper.assertTrue(r.ok() && r.shipId() > 0, "launch refused: " + r.message().getString());
        ids[i] = r.shipId();
        return ShipStore.get(server).ship(ids[i]).map(s -> s.state() == ShipLifecycle.AFLOAT).orElse(false);
    }

    /** Moors ship {@code id} once the slot is free, checks it came back whole, and removes it from the world. */
    private static boolean moorNow(GameTestHelper helper, MinecraftServer server, ServerLevel level, int id,
            Snapshot shot) {
        if (!Steps.idle(server)) {
            return false;
        }
        ShipSailing.settle(server, id);
        ShipPose rest = ShipStore.get(server).ship(id).orElseThrow().pose();
        BlockPos home = BlockPos.containing(rest.x(), rest.y(), rest.z());
        ShipTransfer.Result r = ShipServer.moor(server, id);
        helper.assertTrue(r.ok() && !r.pending(), "a coaster must moor at once at the server's slice size: "
                + r.message().getString());
        shot.assertAt(helper, level, home);
        ShipTransferTests.assertIdle(helper, server, id);
        shot.remove(level, home);
        return true;
    }

    /** The plan with every bilge block turned into heavy ballast. */
    private static ShipPlan ballasted(ShipPlan plan) {
        List<Cell> bilge = new ArrayList<>();
        plan.cells().forEach((c, p) -> {
            if (p.part() == ShipPlan.Part.BILGE) {
                bilge.add(c);
            }
        });
        for (Cell c : bilge) {
            plan.set(c.x(), c.y(), c.z(), ShipPlan.Part.BALLAST);
        }
        return plan;
    }

    /** The keel layer (structure Y) that floats {@code plan} at about its draft. */
    private static int keel(ShipPlan plan) {
        return (int) Math.round(SURFACE - plan.floating(0).draft());
    }

    /** Floods the yard: a stone floor and wall around still water {@value #WATER_TOP} blocks deep. */
    private static void flood(GameTestHelper helper, ServerLevel level) {
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = 0; x < SIZE_X; x++) {
            for (int z = 0; z < SIZE_Z; z++) {
                boolean wall = x == 0 || z == 0 || x == SIZE_X - 1 || z == SIZE_Z - 1;
                for (int y = 0; y <= WATER_TOP + 1; y++) {
                    BlockState state = y == 0 || wall ? stone : y <= WATER_TOP ? water : null;
                    if (state != null) {
                        level.setBlock(cursor.set(helper.absolutePos(new BlockPos(x, y, z))), state,
                                Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    private static JournalMachine.Recovery recover(MinecraftServer server) {
        return ShipTransfer.recover(server).orElse(null);
    }

    /** Non-air blocks in a ship's recorded size box in its plot. */
    private static int plotCount(ServerLevel level, ShipRecord ship) {
        int n = 0;
        Cell o = ship.plotOrigin();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = 0; x < ship.size().x(); x++) {
            for (int y = 0; y < ship.size().y(); y++) {
                for (int z = 0; z < ship.size().z(); z++) {
                    if (!level.getBlockState(cursor.set(o.x() + x, o.y() + y, o.z() + z)).isAir()) {
                        n++;
                    }
                }
            }
        }
        return n;
    }

    /** A fixture's block states and container contents, keyed by offset from its helm. */
    private record Snapshot(Map<Cell, BlockState> states, Map<Cell, List<ItemStack>> items) {

        static Snapshot of(ServerLevel level, BlockPos origin, ShipPlan plan) {
            Map<Cell, BlockState> states = new HashMap<>();
            Map<Cell, List<ItemStack>> items = new HashMap<>();
            Cell helm = plan.helm();
            for (Cell c : plan.cells().keySet()) {
                BlockPos p = origin.offset(c.x(), c.y(), c.z());
                Cell rel = new Cell(c.x() - helm.x(), c.y() - helm.y(), c.z() - helm.z());
                states.put(rel, level.getBlockState(p));
                List<ItemStack> contents = contents(level.getBlockEntity(p));
                if (contents != null) {
                    items.put(rel, contents);
                }
            }
            return new Snapshot(Map.copyOf(states), Map.copyOf(items));
        }

        /** Asserts the fixture stands, unturned, with its helm at {@code helm}. */
        void assertAt(GameTestHelper helper, ServerLevel level, BlockPos helm) {
            for (Map.Entry<Cell, BlockState> e : states.entrySet()) {
                BlockPos p = helm.offset(ShipBlocks.pos(e.getKey()));
                BlockState actual = level.getBlockState(p);
                helper.assertTrue(dry(actual).equals(dry(e.getValue())),
                        p + " holds " + actual + ", expected " + e.getValue());
                List<ItemStack> want = items.get(e.getKey());
                if (want != null) {
                    List<ItemStack> got = contents(level.getBlockEntity(p));
                    helper.assertTrue(got != null && got.size() == want.size(), "container lost at " + p);
                    for (int i = 0; got != null && i < want.size(); i++) {
                        helper.assertTrue(ItemStack.matches(want.get(i), got.get(i)),
                                "slot " + i + " at " + p + " changed");
                    }
                }
            }
        }

        /** Asserts none of the fixture's cells around {@code helm} still holds a block (air or water only). */
        void assertGone(GameTestHelper helper, ServerLevel level, BlockPos helm) {
            for (Cell c : states.keySet()) {
                BlockState s = level.getBlockState(helm.offset(ShipBlocks.pos(c)));
                helper.assertTrue(s.isAir() || s.is(Blocks.WATER), "a block stayed at " + c + ": " + s);
            }
        }

        /** Removes the moored fixture (containers emptied first, so nothing drops). */
        void remove(ServerLevel level, BlockPos helm) {
            for (Cell c : states.keySet()) {
                BlockPos p = helm.offset(ShipBlocks.pos(c));
                if (level.getBlockEntity(p) instanceof Container container) {
                    container.clearContent();
                }
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        private static List<ItemStack> contents(BlockEntity be) {
            if (!(be instanceof Container c)) {
                return null;
            }
            ItemStack[] out = new ItemStack[c.getContainerSize()];
            for (int i = 0; i < out.length; i++) {
                out[i] = c.getItem(i).copy();
            }
            return List.of(out);
        }

        /**
         * {@code state} without its water: the yard's water waterlogs a submerged spar a few ticks after it is placed,
         * so whether a block is waterlogged is the water's doing, not the transfer's.
         */
        private static BlockState dry(BlockState state) {
            return state.hasProperty(BlockStateProperties.WATERLOGGED)
                    ? state.setValue(BlockStateProperties.WATERLOGGED, false) : state;
        }
    }
}
