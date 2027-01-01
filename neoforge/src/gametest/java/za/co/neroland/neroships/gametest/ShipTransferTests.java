package za.co.neroland.neroships.gametest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.neroships.command.Workboat;
import za.co.neroland.neroships.ship.ShipBlocks;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.GridRotation;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.JournalMachine;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * Launch, mooring and journal recovery against the real world. Every test runs synchronously inside one tick (no
 * block entity ticks between the steps), builds the workboat fixture in the {@code workboat_bay} structure, and
 * leaves no ship, no journal entry and no fixture behind.
 */
final class ShipTransferTests {

    /** The helm's cell inside the 20 x 8 x 20 bay: the hull fits every heading around it. */
    static final BlockPos HELM_IN_BAY = new BlockPos(10, 4, 10);

    private ShipTransferTests() {
    }

    // ---- tests --------------------------------------------------------------------------------------------------

    /** Four launch-and-moor rounds, a quarter turn each: every block state and every item comes back, nothing drops. */
    static void launchMoorConserves(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        BlockPos helm = helper.absolutePos(HELM_IN_BAY);
        BlockPos origin = helm.subtract(Workboat.HELM);
        if (!preflight(helper, server)) {
            return;
        }
        Workboat.build(level, origin);
        Snapshot original = Snapshot.around(level, helm);
        helper.assertTrue(original.states.size() == Workboat.LENGTH * Workboat.WIDTH + 6,
                "the fixture should have " + (Workboat.LENGTH * Workboat.WIDTH + 6) + " blocks");

        for (int turn = 1; turn <= 4; turn++) {
            ShipTransfer.Result launched = ShipTransfer.launch(level, helm);
            if (!launched.ok()) {
                helper.fail("launch " + turn + " refused: " + launched.message().getString());
                return;
            }
            for (Map.Entry<Cell, BlockState> e : original.states.entrySet()) {
                BlockPos was = helm.offset(ShipBlocks.pos(GridRotation.rotateOffset(e.getKey(), turn - 1)));
                helper.assertTrue(level.getBlockState(was).isAir(), "launch " + turn + " left a block at " + was);
            }
            ShipTransfer.setPose(server, launched.shipId(), helm, 1);
            ShipTransfer.Result moored = ShipTransfer.moor(server, launched.shipId());
            if (!moored.ok()) {
                helper.fail("mooring " + turn + " refused: " + moored.message().getString());
                return;
            }
            original.assertTurned(helper, level, helm, turn);
            assertIdle(helper, server, launched.shipId());
        }
        assertNoDrops(helper, level);
        Workboat.clear(level, origin);
        helper.succeed();
    }

    /** A blocked mooring names the cell and changes nothing: not the plot, not the world, not the record. */
    static void blockedMooringChangesNothing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        BlockPos helm = helper.absolutePos(HELM_IN_BAY);
        BlockPos origin = helm.subtract(Workboat.HELM);
        if (!preflight(helper, server)) {
            return;
        }
        Workboat.build(level, origin);
        Snapshot original = Snapshot.around(level, helm);
        ShipTransfer.Result launched = ShipTransfer.launch(level, helm);
        if (!launched.ok()) {
            helper.fail("launch refused: " + launched.message().getString());
            return;
        }
        int id = launched.shipId();
        ShipRecord ship = ShipStore.get(server).ship(id).orElseThrow();
        Map<BlockPos, BlockState> plotBefore = plot(level, ship);

        BlockPos obstacle = origin.offset(Workboat.CHEST);
        level.setBlock(obstacle, Blocks.STONE.defaultBlockState(), 3);
        ShipTransfer.Result refused = ShipTransfer.moor(server, id);
        helper.assertFalse(refused.ok(), "mooring onto stone must be refused");
        helper.assertTrue(refused.where().equals(Optional.of(obstacle)), "the refusal must name the blocked cell");
        helper.assertTrue(ShipStore.get(server).journal().isEmpty(), "a refused mooring must not open a journal entry");
        helper.assertTrue(ShipStore.get(server).ship(id).map(ShipRecord::state).orElse(null) == ShipLifecycle.AFLOAT,
                "the ship must still be afloat");
        helper.assertTrue(plot(level, ship).equals(plotBefore), "the plot must be untouched");
        helper.assertTrue(level.getBlockState(obstacle).is(Blocks.STONE), "the obstacle must be untouched");
        for (Cell c : original.states.keySet()) {
            BlockPos p = helm.offset(ShipBlocks.pos(c));
            if (!p.equals(obstacle)) {
                helper.assertTrue(level.getBlockState(p).isAir(), "a refused mooring placed a block at " + p);
            }
        }

        level.setBlock(obstacle, Blocks.AIR.defaultBlockState(), 3);
        ShipTransfer.Result moored = ShipTransfer.moor(server, id);
        helper.assertTrue(moored.ok(), "mooring must succeed once the cell is clear");
        original.assertTurned(helper, level, helm, 0);
        assertIdle(helper, server, id);
        assertNoDrops(helper, level);
        Workboat.clear(level, origin);
        helper.succeed();
    }

    /**
     * Unfinished entries left at every phase resolve to exactly one copy: before the sources are cleared they roll
     * back, after it they complete, for a launch and for a mooring.
     */
    static void unfinishedJournalLeavesOneCopy(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        BlockPos helm = helper.absolutePos(HELM_IN_BAY);
        BlockPos origin = helm.subtract(Workboat.HELM);
        if (!preflight(helper, server)) {
            return;
        }
        Workboat.build(level, origin);
        Snapshot original = Snapshot.around(level, helm);

        // A launch stopped after copying (both copies exist) rolls back: the world keeps the boat, the plot is empty.
        ShipTransfer.Result copied = ShipTransfer.launch(level, helm, ShipTransfer.StopAt.AFTER_COPY);
        ShipRecord ship = ShipStore.get(server).ship(copied.shipId()).orElseThrow();
        helper.assertTrue(recover(server) == JournalMachine.Recovery.ROLL_BACK, "a copied launch must roll back");
        original.assertTurned(helper, level, helm, 0);
        helper.assertTrue(plotEmpty(level, ship), "a rolled-back launch must leave the plot empty");
        assertIdle(helper, server, copied.shipId());

        // A launch stopped right after the journal was written rolls back too, with nothing to undo in the world.
        ShipTransfer.Result prepared = ShipTransfer.launch(level, helm, ShipTransfer.StopAt.AFTER_PREPARE);
        helper.assertTrue(recover(server) == JournalMachine.Recovery.ROLL_BACK, "a prepared launch must roll back");
        original.assertTurned(helper, level, helm, 0);
        assertIdle(helper, server, prepared.shipId());

        // A launch stopped after clearing the sources completes: the ship is afloat and the world is empty.
        ShipTransfer.Result cleared = ShipTransfer.launch(level, helm, ShipTransfer.StopAt.AFTER_CLEAR);
        int id = cleared.shipId();
        helper.assertTrue(recover(server) == JournalMachine.Recovery.COMPLETE, "a cleared launch must complete");
        ship = ShipStore.get(server).ship(id).orElse(null);
        helper.assertTrue(ship != null && ship.state() == ShipLifecycle.AFLOAT, "a completed launch leaves the ship afloat");
        helper.assertTrue(ship != null && !plotEmpty(level, ship), "a completed launch fills the plot");
        for (Cell c : original.states.keySet()) {
            helper.assertTrue(level.getBlockState(helm.offset(ShipBlocks.pos(c))).isAir(),
                    "a completed launch must leave the world empty");
        }

        // A mooring stopped after copying rolls back: the ship stays afloat, the world stays empty.
        ShipTransfer.moor(server, id, ShipTransfer.StopAt.AFTER_COPY);
        helper.assertTrue(recover(server) == JournalMachine.Recovery.ROLL_BACK, "a copied mooring must roll back");
        ShipRecord still = ShipStore.get(server).ship(id).orElse(null);
        helper.assertTrue(still != null && still.state() == ShipLifecycle.AFLOAT, "a rolled-back mooring stays afloat");
        for (Cell c : original.states.keySet()) {
            helper.assertTrue(level.getBlockState(helm.offset(ShipBlocks.pos(c))).isAir(),
                    "a rolled-back mooring must leave the world empty");
        }

        // A mooring stopped after clearing the plot completes: the boat is home, the record and plot are gone.
        ShipTransfer.moor(server, id, ShipTransfer.StopAt.AFTER_CLEAR);
        helper.assertTrue(recover(server) == JournalMachine.Recovery.COMPLETE, "a cleared mooring must complete");
        original.assertTurned(helper, level, helm, 0);
        helper.assertTrue(still == null || plotEmpty(level, still), "a completed mooring must empty the plot");
        assertIdle(helper, server, id);

        assertNoDrops(helper, level);
        Workboat.clear(level, origin);
        helper.succeed();
    }

    // ---- helpers ------------------------------------------------------------------------------------------------

    static boolean preflight(GameTestHelper helper, MinecraftServer server) {
        if (ShipStore.get(server).journal().isPresent()) {
            helper.fail("a journal entry was already open");
            return false;
        }
        return true;
    }

    private static JournalMachine.Recovery recover(MinecraftServer server) {
        return ShipTransfer.recover(server).orElse(null);
    }

    static void assertIdle(GameTestHelper helper, MinecraftServer server, int id) {
        ShipStore store = ShipStore.get(server);
        helper.assertTrue(store.journal().isEmpty(), "the journal entry must be cleared");
        helper.assertTrue(store.ship(id).isEmpty(), "ship " + id + " must have no record once moored");
    }

    static void assertNoDrops(GameTestHelper helper, ServerLevel level) {
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, helper.getBoundsWithPadding());
        helper.assertTrue(drops.isEmpty(), drops.size() + " item(s) dropped");
    }

    private static Map<BlockPos, BlockState> plot(ServerLevel level, ShipRecord ship) {
        Map<BlockPos, BlockState> out = new HashMap<>();
        Cell o = ship.plotOrigin();
        for (int x = 0; x < ship.size().x(); x++) {
            for (int y = 0; y < ship.size().y(); y++) {
                for (int z = 0; z < ship.size().z(); z++) {
                    BlockPos p = new BlockPos(o.x() + x, o.y() + y, o.z() + z);
                    out.put(p, level.getBlockState(p));
                }
            }
        }
        return out;
    }

    private static boolean plotEmpty(ServerLevel level, ShipRecord ship) {
        return plot(level, ship).values().stream().allMatch(BlockState::isAir);
    }

    /** The fixture's block states and container contents, keyed by offset from the helm. */
    record Snapshot(Map<Cell, BlockState> states, Map<Cell, List<ItemStack>> items) {

        static Snapshot around(ServerLevel level, BlockPos helm) {
            Map<Cell, BlockState> states = new HashMap<>();
            Map<Cell, List<ItemStack>> items = new HashMap<>();
            BlockPos origin = helm.subtract(Workboat.HELM);
            for (int x = 0; x < Workboat.LENGTH; x++) {
                // One higher than the boat: a test may furnish her with things two blocks tall.
                for (int y = 0; y <= Workboat.HEIGHT; y++) {
                    for (int z = 0; z < Workboat.WIDTH; z++) {
                        BlockPos p = origin.offset(x, y, z);
                        BlockState s = level.getBlockState(p);
                        if (s.isAir()) {
                            continue;
                        }
                        Cell rel = ShipBlocks.cell(p.subtract(helm));
                        states.put(rel, s);
                        List<ItemStack> contents = contents(level.getBlockEntity(p));
                        if (contents != null) {
                            items.put(rel, contents);
                        }
                    }
                }
            }
            return new Snapshot(Map.copyOf(states), Map.copyOf(items));
        }

        /** Asserts the fixture stands around {@code helm}, turned {@code turns} clockwise from the snapshot. */
        void assertTurned(GameTestHelper helper, ServerLevel level, BlockPos helm, int turns) {
            Rotation rotation = ShipBlocks.rotation(turns);
            for (Map.Entry<Cell, BlockState> e : states.entrySet()) {
                BlockPos p = helm.offset(ShipBlocks.pos(GridRotation.rotateOffset(e.getKey(), turns)));
                BlockState expected = e.getValue().rotate(rotation);
                BlockState actual = level.getBlockState(p);
                helper.assertTrue(actual.equals(expected), "after " + turns + " turn(s) " + p + " holds " + actual
                        + ", expected " + expected);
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
    }
}
