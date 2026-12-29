package za.co.neroland.neroships.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.neroships.command.fixture.FixturePalette;
import za.co.neroland.neroships.command.fixture.Launch;
import za.co.neroland.neroships.command.fixture.ShipPlan;
import za.co.neroland.neroships.deck.HullWater;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.server.ShipBuoyancy;
import za.co.neroland.neroships.server.ShipCombat;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.server.ShipServer;
import za.co.neroland.neroships.ship.ShipBlocks;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.buoyancy.Flooding;
import za.co.neroland.neroships.ship.damage.HullDamage;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * Water and a ship's hull, on the empty {@code fleet_yard} structure flooded into a basin eight blocks deep. The
 * fixture is the launch: a small open boat with a heavy bottom, so its hold lies below the waterline. Whole, its hold
 * stays dry (no water comes in, and the world's water where the hold lies answers as no fluid); holed below the
 * waterline, water comes in, the launch settles, founders and comes to rest on the bottom, and can still be moored.
 * These run in the {@code neroships_gametest:sliced_transfers} batch with the other large-transfer tests (each launch
 * first waits for the transfer slot).
 */
final class ShipFloodTests {

    /** The water's top layer, in structure Y; its surface is 8/9 of a block above. */
    private static final int WATER_TOP = 8;
    private static final double SURFACE = WATER_TOP + 8.0 / 9.0;
    private static final int SIZE_X = 64;
    private static final int SIZE_Z = 40;
    /** A hold cell low in the launch, aft of the hole, inside the hull on every layer around it. */
    private static final Cell HOLD = new Cell(4, 1, Launch.BEAM / 2);
    /** Ticks a whole launch is watched for water coming in. */
    private static final int WATCH_TICKS = 200;

    private ShipFloodTests() {
    }

    /**
     * The whole launch floats with its hold below the waterline and takes no water: its flood stays at nothing, it does
     * not sink, and world water placed where the hold lies answers as no fluid while the same water beside the hull
     * still does.
     */
    static void intactHullStaysDry(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ShipPlan plan = Launch.plan(false);
        BlockPos origin = helper.absolutePos(new BlockPos(6, keel(plan), 6));
        BlockPos helm = origin.offset(ShipBlocks.pos(plan.helm()));
        int[] id = {0};
        int[] watched = {0};

        Steps.of(helper).then(() -> {
            ShipBuoyancy.setBobbingForTests(0);
            flood(helper, level);
            FixturePalette.build(level, origin, plan);
            return true;
        }).then(() -> launchNow(helper, server, level, helm, id)).then(() -> {
            ShipRecord ship = ShipStore.get(server).ship(id[0]).orElseThrow();
            helper.assertTrue(ship.helm().equals(plan.helm()), "the launch's ship space must be its plan's");
            ShipBuoyancy.State s = ShipBuoyancy.of(level, ship);
            helper.assertTrue(s != null, "the launch must be counted");
            helper.assertTrue(s.draft() > HOLD.y() + 0.5, "the hold must lie below the waterline (draft "
                    + s.draft() + ")");
            BlockPos hold = worldPos(ship, HOLD);
            level.setBlock(hold, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (!ShipBodies.dryAt(level, hold) && ++watched[0] < WATCH_TICKS) {
                // The server reads the hull's cells within a second of the launch.
                return false;
            }
            helper.assertTrue(ShipBodies.dryAt(level, hold), "the hold must count as dry");
            helper.assertTrue(level.getBlockState(hold).is(Blocks.WATER), "the world's water stays where it is");
            helper.assertTrue(level.getFluidState(hold).isEmpty(), "water in a dry hold answers as no fluid");
            BlockPos beside = hold.north(Launch.BEAM);
            helper.assertFalse(level.getFluidState(beside).isEmpty(), "the water beside the hull is still water");
            watched[0] = 0;
            return true;
        }).then(() -> {
            ShipRecord ship = ShipStore.get(server).ship(id[0]).orElseThrow();
            ShipBuoyancy.State s = ShipBuoyancy.of(level, ship);
            helper.assertTrue(s.flood() == 0, "an intact hull takes no water (" + s.flood() + ")");
            helper.assertFalse(s.sinking() || s.flooding(), "an intact hull neither floods nor sinks");
            return ++watched[0] >= WATCH_TICKS;
        }).then(() -> moorAndRemove(helper, server, level, id[0], plan))
                .cleanup(() -> ShipBuoyancy.setBobbingForTests(Double.NaN))
                .start();
    }

    /**
     * The holed launch takes on water through its hole, so its hold turns wet and it floats deeper; once swamped it
     * goes down until its keel rests on the basin's floor, where it stays; then it moors back where it lies.
     */
    static void holedHullFloodsAndSinks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ShipPlan plan = Launch.plan(true);
        BlockPos origin = helper.absolutePos(new BlockPos(6, keel(plan), 6));
        BlockPos helm = origin.offset(ShipBlocks.pos(plan.helm()));
        int[] id = {0};
        double[] dryDraft = {0};
        double[] lastSunk = {0};
        int[] still = {0};

        Steps.of(helper).then(() -> {
            ShipBuoyancy.setBobbingForTests(0);
            flood(helper, level);
            FixturePalette.build(level, origin, plan);
            return true;
        }).then(() -> launchNow(helper, server, level, helm, id)).then(() -> {
            ShipRecord ship = ShipStore.get(server).ship(id[0]).orElseThrow();
            ShipBuoyancy.State s = ShipBuoyancy.of(level, ship);
            helper.assertTrue(s != null, "the launch must be counted");
            if (dryDraft[0] == 0) {
                dryDraft[0] = s.draft();
            }
            return s.flooding() && s.flood() > 2;
        }).then(() -> {
            ShipRecord ship = ShipStore.get(server).ship(id[0]).orElseThrow();
            ShipBuoyancy.State s = ShipBuoyancy.of(level, ship);
            helper.assertTrue(s.draft() > dryDraft[0], "the flooding launch must float deeper (" + dryDraft[0] + ", "
                    + s.draft() + ")");
            BlockPos hold = worldPos(ship, HOLD);
            // The flood water stands from the bottom of the hold up: once it is high enough, the hold is wet.
            return !ShipBodies.dryAt(level, hold);
        }).then(() -> {
            ShipRecord ship = ShipStore.get(server).ship(id[0]).orElseThrow();
            ShipBuoyancy.State s = ShipBuoyancy.of(level, ship);
            if (s.sunk() <= lastSunk[0] + 1.0e-9) {
                if (s.sunk() > 0) {
                    still[0]++;
                }
            } else {
                still[0] = 0;
            }
            lastSunk[0] = s.sunk();
            // Down to the bottom: sunk for a while and no deeper for two seconds.
            return s.sunk() > 2 && still[0] >= 40;
        }).then(() -> {
            ShipRecord ship = ShipStore.get(server).ship(id[0]).orElseThrow();
            ShipBuoyancy.State s = ShipBuoyancy.of(level, ship);
            helper.assertTrue(s.sinking(), "a sunk launch counts as sunk");
            Cell keel = new Cell(Launch.LENGTH / 2, 0, Launch.BEAM / 2);
            double keelY = toWorld(ship, new Point3(keel.x() + 0.5, 0, keel.z() + 0.5)).y();
            double floor = helper.absolutePos(new BlockPos(0, 1, 0)).getY();
            helper.assertTrue(keelY >= floor - 0.05 && keelY < floor + 0.5, "the launch must rest on the floor "
                    + "(keel " + keelY + ", floor " + floor + ")");
            return true;
        }).then(() -> moorAndRemove(helper, server, level, id[0], plan))
                .cleanup(() -> ShipBuoyancy.setBobbingForTests(Double.NaN))
                .start();
    }

    /**
     * Two planks of the whole launch are shot through, one of them living wood (the tests' own data puts crimson
     * planks in that tag). Once the fight is over the living plank closes by itself; the other stays a hole.
     */
    static void livingWoodHeals(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ShipPlan plan = Launch.plan(false);
        BlockPos origin = helper.absolutePos(new BlockPos(6, keel(plan), 6));
        BlockPos helm = origin.offset(ShipBlocks.pos(plan.helm()));
        int[] id = {0};
        Cell[] hit = new Cell[2];

        Steps.of(helper).then(() -> {
            ShipBuoyancy.setBobbingForTests(0);
            flood(helper, level);
            FixturePalette.build(level, origin, plan);
            return true;
        }).then(() -> launchNow(helper, server, level, helm, id)).then(() -> {
            ShipRecord ship = ShipStore.get(server).ship(id[0]).orElseThrow();
            for (Cell c : plan.cells().keySet()) {
                BlockPos at = plot(ship, c);
                boolean high = hit[0] == null || c.y() >= hit[0].y();
                if (high && !c.equals(plan.helm())
                        && HullWater.code(level.getBlockState(at), level, at) == Flooding.TIGHT) {
                    hit[1] = hit[0];
                    hit[0] = c;
                }
            }
            level.setBlock(plot(ship, hit[0]), Blocks.CRIMSON_PLANKS.defaultBlockState(), Block.UPDATE_ALL);
            for (Cell c : hit) {
                helper.assertTrue(ShipCombat.strike(level, ship, plot(ship, c), 6) == HullDamage.Outcome.HOLED,
                        "the shot must go through at " + c);
            }
            return true;
        }).then(() -> !ShipCombat.sea(level, id[0]).damage().holed(hit[0])).then(() -> {
            helper.assertTrue(ShipCombat.sea(level, id[0]).damage().holed(hit[1]), "ordinary wood must stay holed");
            return true;
        }).then(() -> moorAndRemove(helper, server, level, id[0], plan))
                .cleanup(() -> ShipBuoyancy.setBobbingForTests(Double.NaN))
                .start();
    }

    private static BlockPos plot(ShipRecord ship, Cell cell) {
        return ShipBlocks.pos(ship.plotOrigin().plus(cell));
    }

    // ---- helpers ------------------------------------------------------------------------------------------------

    /** Launches the hull at {@code helm} once the transfer slot is free; true once it is afloat. */
    private static boolean launchNow(GameTestHelper helper, MinecraftServer server, ServerLevel level, BlockPos helm,
            int[] id) {
        if (id[0] != 0) {
            return ShipStore.get(server).ship(id[0]).map(s -> s.state() == ShipLifecycle.AFLOAT).orElse(false);
        }
        if (!Steps.idle(server)) {
            return false;
        }
        ShipTransfer.Result r = ShipTransfer.launch(level, helm);
        helper.assertTrue(r.ok() && r.shipId() > 0, "launch refused: " + r.message().getString());
        id[0] = r.shipId();
        return ShipStore.get(server).ship(id[0]).map(s -> s.state() == ShipLifecycle.AFLOAT).orElse(false);
    }

    /** Moors ship {@code id} once the slot is free, checks its helm came back, and removes the launch. */
    static boolean moorAndRemove(GameTestHelper helper, MinecraftServer server, ServerLevel level, int id,
            ShipPlan plan) {
        if (!Steps.idle(server)) {
            return false;
        }
        ShipSailing.settle(server, id);
        ShipPose rest = ShipStore.get(server).ship(id).orElseThrow().pose();
        BlockPos home = BlockPos.containing(rest.x(), rest.y(), rest.z());
        ShipTransfer.Result r = ShipServer.moor(server, id);
        helper.assertTrue(r.ok() && !r.pending(), "the launch must moor at once: " + r.message().getString());
        ShipTransferTests.assertIdle(helper, server, id);
        Cell h = plan.helm();
        int blocks = 0;
        for (Cell c : plan.cells().keySet()) {
            BlockPos p = home.offset(c.x() - h.x(), c.y() - h.y(), c.z() - h.z());
            if (!level.getBlockState(p).isAir() && !level.getBlockState(p).is(Blocks.WATER)) {
                blocks++;
            }
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        helper.assertTrue(blocks == plan.cells().size(), "every block must come back: " + blocks + " of "
                + plan.cells().size());
        ShipTransferTests.assertNoDrops(helper, level);
        return true;
    }

    /** The world block holding the centre of ship cell {@code cell} at the ship's pose now. */
    private static BlockPos worldPos(ShipRecord ship, Cell cell) {
        Point3 p = toWorld(ship, new Point3(cell.x() + 0.5, cell.y() + 0.5, cell.z() + 0.5));
        return BlockPos.containing(p.x(), p.y(), p.z());
    }

    private static Point3 toWorld(ShipRecord ship, Point3 shipPoint) {
        return new ShipTransform(ShipSailing.pose(ship), ship.pivot()).toWorld(shipPoint);
    }

    /** The keel layer (structure Y) that floats {@code plan} at about its draft. */
    static int keel(ShipPlan plan) {
        return (int) Math.round(SURFACE - plan.floating(0).draft());
    }

    /** Floods the yard: a stone floor and wall around still water {@value #WATER_TOP} blocks deep. */
    private static void flood(GameTestHelper helper, ServerLevel level) {
        flood(helper, level, WATER_TOP);
    }

    /** The same with {@code top} blocks of water. */
    static void flood(GameTestHelper helper, ServerLevel level, int top) {
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = 0; x < SIZE_X; x++) {
            for (int z = 0; z < SIZE_Z; z++) {
                boolean wall = x == 0 || z == 0 || x == SIZE_X - 1 || z == SIZE_Z - 1;
                for (int y = 0; y <= top + 1; y++) {
                    BlockState state = y == 0 || wall ? stone : y <= top ? water : null;
                    if (state != null) {
                        level.setBlock(cursor.set(helper.absolutePos(new BlockPos(x, y, z))), state,
                                Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }
}
