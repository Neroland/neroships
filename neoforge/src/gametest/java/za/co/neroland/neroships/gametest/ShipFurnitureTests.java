package za.co.neroland.neroships.gametest;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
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
 * Furniture that is not NeroShips' own, aboard a workboat under way at night: players sleep in every bed, sit on every
 * seat and open every piece that stores things, stay with the ship while she sails and turns, and get up on her deck.
 * One test needs only the game itself. The others furnish the boat with NeroDecor, looked up by id, and pass at once
 * when that mod is not installed.
 */
final class ShipFurnitureTests {

    private static final BlockPos DECK_IN_BASIN = new BlockPos(2, 4, 6);
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int MIDNIGHT = 18000;
    private static final int START_AT = 2;
    private static final int TURN_TICKS = 14;
    private static final int AHEAD_TICKS = 40;
    private static final int CHECK_AT = AHEAD_TICKS + Steering.COAST_TICKS + 30;
    private static final double TOLERANCE = 1.0e-4;
    /** A boat heavy with furniture still settles to her draft, and the player was put on her deck a moment before. */
    private static final double SETTLING = 0.05;

    /** What a boat is furnished with: the cells of the feet of the beds (facing the bow), the seats and the stores. */
    private record Rooms(List<BlockPos> beds, List<BlockPos> seats, List<BlockPos> stores) {
        static Rooms empty() {
            return new Rooms(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        }
    }

    private ShipFurnitureTests() {
    }

    /** A vanilla bed, the Captain's Chair, and an entity in the plot that somebody mounts, as a modded chair's seat is. */
    static void bedsAndSeatsAboard(GameTestHelper helper) {
        sail(helper, true);
    }

    static void neroDecorAboard(GameTestHelper helper) {
        if (decor("bed") == null) {
            helper.succeed();
            return;
        }
        sail(helper, false);
    }

    /** Beds, tall pieces and what is in them come back whole from a launch and a mooring, through all four headings. */
    static void neroDecorStaysWhole(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        if (decor("bed") == null) {
            helper.succeed();
            return;
        }
        if (!ShipTransferTests.preflight(helper, server)) {
            return;
        }
        BlockPos helm = helper.absolutePos(ShipTransferTests.HELM_IN_BAY);
        BlockPos origin = helm.subtract(Workboat.HELM);
        Workboat.build(level, origin);
        furnish(level, origin);
        ShipTransferTests.Snapshot original = ShipTransferTests.Snapshot.around(level, helm);
        for (int turn = 1; turn <= 4; turn++) {
            ShipTransfer.Result launched = ShipTransfer.launch(level, helm);
            helper.assertTrue(launched.ok(), "launch " + turn + " refused: " + launched.message().getString());
            ShipTransfer.setPose(server, launched.shipId(), helm, 1);
            ShipTransfer.Result moored = ShipTransfer.moor(server, launched.shipId());
            helper.assertTrue(moored.ok(), "mooring " + turn + " refused: " + moored.message().getString());
            original.assertTurned(helper, level, helm, turn);
        }
        ShipTransferTests.assertNoDrops(helper, level);
        clear(level, origin);
        helper.succeed();
    }

    private static Rooms furnishVanilla(ServerLevel level, BlockPos origin) {
        Rooms rooms = Rooms.empty();
        bed(level, origin, Blocks.BED.red(), new BlockPos(6, 1, 2), rooms);
        level.setBlock(origin.offset(9, 1, 0), ModBlocks.block("captains_chair").defaultBlockState(), QUIET);
        rooms.seats.add(new BlockPos(9, 1, 0));
        return rooms;
    }

    private static Rooms furnish(ServerLevel level, BlockPos origin) {
        Rooms rooms = Rooms.empty();
        bed(level, origin, decor("bed"), new BlockPos(6, 1, 2), rooms);
        bed(level, origin, decor("crew_bunk"), new BlockPos(3, 1, 0), rooms);
        seat(level, origin, "dining_chair", new BlockPos(9, 1, 0), rooms);
        seat(level, origin, "toilet", new BlockPos(9, 1, 4), rooms);
        seat(level, origin, "lab_stool", new BlockPos(7, 1, 4), rooms);
        seat(level, origin, "operator_chair", new BlockPos(7, 1, 0), rooms);
        seat(level, origin, "sofa", new BlockPos(3, 1, 4), rooms);
        store(level, origin, "wardrobe", new BlockPos(0, 1, 0), true, rooms);
        store(level, origin, "crew_fridge", new BlockPos(0, 1, 4), true, rooms);
        store(level, origin, "wall_cupboard", new BlockPos(0, 1, 1), false, rooms);
        store(level, origin, "overhead_locker", new BlockPos(0, 1, 3), false, rooms);
        return rooms;
    }

    private static void sail(GameTestHelper helper, boolean vanilla) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        BlockPos origin = helper.absolutePos(DECK_IN_BASIN);
        if (!ShipTransferTests.preflight(helper, server)) {
            return;
        }
        ShipBuoyancy.setBobbingForTests(0);
        level.dimensionType().defaultClock().ifPresent(clock -> server.clockManager().setTotalTicks(clock, MIDNIGHT));
        Workboat.build(level, origin);
        Rooms rooms = vanilla ? furnishVanilla(level, origin) : furnish(level, origin);
        ShipTransfer.Result launched = ShipTransfer.launch(level, origin.offset(Workboat.HELM));
        if (!launched.ok()) {
            helper.fail("launch refused: " + launched.message().getString());
            return;
        }
        int id = launched.shipId();
        ShipRecord ship = ShipStore.get(server).ship(id).orElseThrow();
        ShipPose start = ship.pose();
        ServerPlayer pilot = helper.makeMockServerPlayerInLevel();
        ServerPlayer sleeper = helper.makeMockServerPlayerInLevel();
        ServerPlayer sitter = helper.makeMockServerPlayerInLevel();
        ServerPlayer late = helper.makeMockServerPlayerInLevel();
        List<ServerPlayer> players = List.of(pilot, sleeper, sitter, late);
        for (ServerPlayer p : players) {
            board(server, id, p);
        }
        BlockPos firstBed = rooms.beds.getFirst();
        BlockPos firstSeat = rooms.seats.getFirst();

        helper.runAfterDelay(START_AT, () -> {
            sleepIn(helper, server, id, sleeper, firstBed);
            sitOn(helper, server, id, sitter, firstSeat);
            use(late, level, plot(ship, firstSeat));
            helper.assertTrue(late.getVehicle() == null, "a seat somebody sits on should be taken");
            ShipPilots.take(pilot, ShipStore.get(server).ship(id).orElseThrow());
            ShipSailing.weigh(server, id);
            ShipSailing.setThrottle(server, id, Throttle.FULL_AHEAD);
            ShipPilots.setFlags(pilot, Steering.RIGHT);
        });
        // Everything is scheduled here: a delay added while the test framework runs its delays can crash it.
        for (int tick = 1; tick < CHECK_AT; tick += 5) {
            helper.runAfterDelay(START_AT + tick, () -> {
                assertInBed(helper, server, id, sleeper, firstBed);
                assertSeated(helper, server, id, sitter, firstSeat);
            });
        }
        helper.runAfterDelay(START_AT + TURN_TICKS, () -> ShipPilots.setFlags(pilot, 0));
        helper.runAfterDelay(START_AT + AHEAD_TICKS, () -> ShipSailing.setThrottle(server, id, Throttle.STOP));
        helper.runAfterDelay(START_AT + CHECK_AT, () -> {
            ShipPose pose = ShipSailing.pose(ShipStore.get(server).ship(id).orElseThrow());
            helper.assertTrue(pose.x() > start.x() + 2 && pose.yaw() > 5, "the ship should have sailed and turned");
            sitter.stopRiding();
            assertOnDeck(helper, server, id, sitter, firstSeat);
            sleeper.stopSleepInBed(true, true);
            helper.assertFalse(level.getBlockState(plot(ship, firstBed.east())).getValue(BedBlock.OCCUPIED),
                    "the bed should be free again");
            assertOnDeck(helper, server, id, sleeper, firstBed);

            for (BlockPos seat : rooms.seats) {
                board(server, id, sitter);
                sitOn(helper, server, id, sitter, seat);
                sitter.stopRiding();
                assertOnDeck(helper, server, id, sitter, seat);
            }
            for (BlockPos bed : rooms.beds) {
                board(server, id, sleeper);
                sleepIn(helper, server, id, sleeper, bed);
                sleeper.stopSleepInBed(true, true);
                assertOnDeck(helper, server, id, sleeper, bed);
            }
            board(server, id, late);
            for (BlockPos store : rooms.stores) {
                use(late, level, plot(ship, store));
                helper.assertTrue(late.containerMenu != late.inventoryMenu && late.containerMenu.stillValid(late),
                        name(level, ship, store) + " should open aboard");
                helper.assertTrue(late.containerMenu.getItems().stream().anyMatch(s -> s.is(Items.DIAMOND)),
                        name(level, ship, store) + " should hold its items");
                late.closeContainer();
            }
            if (vanilla) {
                mountInThePlot(helper, server, id, late);
            }

            board(server, id, sitter);
            board(server, id, sleeper);
            sitOn(helper, server, id, sitter, firstSeat);
            sleepIn(helper, server, id, sleeper, firstBed);
            ShipPilots.release(pilot);
            ShipTransfer.Result moored = ShipServer.moor(server, id);
            if (!moored.ok()) {
                helper.fail("mooring refused: " + moored.message().getString());
                return;
            }
            helper.assertTrue(!sleeper.isSleeping() && sitter.getVehicle() == null, "mooring should get everybody up");
            BlockPos helm = BlockPos.containing(pose.x(), pose.y(), pose.z());
            for (ServerPlayer p : List.of(sleeper, sitter)) {
                helper.assertTrue(p.position().distanceTo(Vec3.atCenterOf(helm)) < Workboat.LENGTH,
                        "a player who got up should be on the moored ship");
            }
            clear(level, helm.subtract(Workboat.HELM));
            players.forEach(server.getPlayerList()::remove);
            ShipBuoyancy.setBobbingForTests(Double.NaN);
            helper.succeed();
        });
    }

    /** What a modded chair does: an entity of its own at its block, which aboard is in the plot, for the player to ride. */
    private static void mountInThePlot(GameTestHelper helper, MinecraftServer server, int id, ServerPlayer player) {
        ServerLevel level = helper.getLevel();
        ShipRecord ship = ShipStore.get(server).ship(id).orElseThrow();
        BlockPos cell = new BlockPos(7, 1, 4);
        BlockPos at = plot(ship, cell);
        Entity seat = EntityTypes.INTERACTION.create(level, EntitySpawnReason.COMMAND);
        seat.setPos(at.getX() + 0.5, at.getY() + 0.25, at.getZ() + 0.5);
        level.addFreshEntity(seat);
        player.startRiding(seat);
        assertSeated(helper, server, id, player, cell);
        player.stopRiding();
        seat.discard();
        assertOnDeck(helper, server, id, player, cell);
    }

    private static void sitOn(GameTestHelper helper, MinecraftServer server, int id, ServerPlayer player, BlockPos cell) {
        ShipRecord ship = ShipStore.get(server).ship(id).orElseThrow();
        use(player, helper.getLevel(), plot(ship, cell));
        helper.assertTrue(player.getVehicle() != null, name(helper.getLevel(), ship, cell) + " should seat the player");
        assertSeated(helper, server, id, player, cell);
    }

    private static void sleepIn(GameTestHelper helper, MinecraftServer server, int id, ServerPlayer player,
            BlockPos foot) {
        ShipRecord ship = ShipStore.get(server).ship(id).orElseThrow();
        use(player, helper.getLevel(), plot(ship, foot));
        helper.assertTrue(player.isSleeping(), "the player should sleep in "
                + name(helper.getLevel(), ship, foot) + " of a ship afloat");
        helper.assertTrue(player.getRespawnConfig() == null, "sleeping aboard should not move the respawn point");
        assertInBed(helper, server, id, player, foot);
    }

    private static void assertInBed(GameTestHelper helper, MinecraftServer server, int id, ServerPlayer player,
            BlockPos foot) {
        helper.assertTrue(player.isSleeping(), "the player should stay asleep");
        assertAt(helper, server, id, player, foot.east(), "the sleeper");
    }

    private static void assertSeated(GameTestHelper helper, MinecraftServer server, int id, ServerPlayer player,
            BlockPos cell) {
        helper.assertTrue(player.getVehicle() != null, "the player should stay seated");
        assertAt(helper, server, id, player, cell, "the seated player");
    }

    /** {@code player} is over the middle of boat cell {@code cell}, as the ship is shown now. */
    private static void assertAt(GameTestHelper helper, MinecraftServer server, int id, ServerPlayer player,
            BlockPos cell, String who) {
        Point3 off = offset(helper, server, id, player, cell);
        helper.assertTrue(Math.hypot(off.x(), off.z()) < TOLERANCE && off.y() > -1 && off.y() < 1.5,
                who + " is at " + off + " from the middle of " + cell);
    }

    private static void assertOnDeck(GameTestHelper helper, MinecraftServer server, int id, ServerPlayer player,
            BlockPos from) {
        helper.assertTrue(player.getVehicle() == null && !player.isSleeping(), "the player should be up");
        Point3 off = offset(helper, server, id, player, from);
        helper.assertTrue(Math.hypot(off.x(), off.z()) < 3 && off.y() > -SETTLING && off.y() < 1.5,
                "the player should stand on the deck near " + from + ", and is at " + off + " from it");
    }

    private static Point3 offset(GameTestHelper helper, MinecraftServer server, int id, ServerPlayer player,
            BlockPos cell) {
        ShipRecord ship = ShipStore.get(server).ship(id).orElseThrow();
        ShipPose pose = ShipSailing.presented(ship, helper.getLevel().getGameTime());
        Point3 at = new ShipTransform(pose, ship.pivot())
                .toShip(new Point3(player.getX(), player.getY(), player.getZ()));
        Point3 middle = local(ship, cell);
        return new Point3(at.x() - middle.x(), at.y() - middle.y(), at.z() - middle.z());
    }

    /** Puts a player on the open deck amidships, in reach of everything aboard. */
    private static void board(MinecraftServer server, int id, ServerPlayer player) {
        ShipRecord ship = ShipStore.get(server).ship(id).orElseThrow();
        Point3 at = new ShipTransform(ShipSailing.pose(ship), ship.pivot()).toWorld(local(ship, new BlockPos(4, 1, 2)));
        player.snapTo(at.x(), at.y(), at.z(), 0.0F, 0.0F);
    }

    private static void use(ServerPlayer player, ServerLevel level, BlockPos pos) {
        player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static String name(ServerLevel level, ShipRecord ship, BlockPos cell) {
        return BuiltInRegistries.BLOCK.getKey(level.getBlockState(plot(ship, cell)).getBlock()).toString();
    }

    private static Block decor(String path) {
        return BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath("nerodecor", path)).orElse(null);
    }

    private static void bed(ServerLevel level, BlockPos origin, Block block, BlockPos foot, Rooms rooms) {
        BlockState state = block.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
        level.setBlock(origin.offset(foot), state.setValue(BedBlock.PART, BedPart.FOOT), QUIET);
        level.setBlock(origin.offset(foot.east()), state.setValue(BedBlock.PART, BedPart.HEAD), QUIET);
        rooms.beds.add(foot);
    }

    private static void seat(ServerLevel level, BlockPos origin, String path, BlockPos cell, Rooms rooms) {
        // A toilet with its lid down is opened first, not sat on.
        level.setBlock(origin.offset(cell), decor(path).defaultBlockState()
                .trySetValue(BlockStateProperties.OPEN, true), QUIET);
        rooms.seats.add(cell);
    }

    private static void store(ServerLevel level, BlockPos origin, String path, BlockPos cell, boolean tall, Rooms rooms) {
        BlockState state = decor(path).defaultBlockState();
        BlockPos at = origin.offset(cell);
        if (tall) {
            level.setBlock(at, state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER), QUIET);
            level.setBlock(at.above(), state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER),
                    QUIET);
        } else {
            level.setBlock(at, state, QUIET);
        }
        if (level.getBlockEntity(at) instanceof Container c) {
            c.setItem(3, new ItemStack(Items.DIAMOND, 7));
        }
        rooms.stores.add(cell);
    }

    private static void clear(ServerLevel level, BlockPos origin) {
        for (BlockPos p : BlockPos.betweenClosed(origin.above(), origin.offset(Workboat.LENGTH - 1, 2, Workboat.WIDTH - 1))) {
            if (level.getBlockEntity(p) instanceof Container c) {
                c.clearContent();
            }
            BlockState state = level.getBlockState(p);
            if (!state.isAir() && !Workboat.FITTINGS.contains(p.subtract(origin))) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), QUIET);
            }
        }
        Workboat.clear(level, origin);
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
