package za.co.neroland.neroships.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.client.ShipSleepers;
import za.co.neroland.neroships.command.Workboat;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.deck.SleepAboard;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.motion.Throttle;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;
import za.co.neroland.neroships.ship.use.PlotSpace;

/**
 * Sleeping in a hammock aboard a moving ship, on the real client: the player falls asleep on a turned workboat, stays
 * in the hammock while it sails (measured against the ship as this client places it), looks along it, is drawn (two
 * screenshots) and wakes on the deck. Test-only; writes no player data.
 */
@SuppressWarnings("UnstableApiUsage")
public class SleepAboardClientGameTest implements FabricClientGameTest {

    private static final BlockPos DECK = new BlockPos(0, 101, 0);
    private static final BlockPos FOOT = new BlockPos(6, 1, 2);
    private static final BlockPos HEAD = new BlockPos(7, 1, 2);
    private static final double YAW = 40;
    /** The client's ship and its sleeper move by the same step each tick. */
    private static final double TOLERANCE = 1.0e-3;
    private static final int WAKINGS = 10;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        if (Boolean.getBoolean("neroland.seas.capture") || Boolean.getBoolean("neroland.gallery.capture")) {
            return; // the gallery capture run of this source set
        }
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            sp.getServer().runCommand("time set midnight");
            sp.getServer().runCommand("gamemode survival @a");
            BlockPos head = sp.getServer().computeOnServer(SleepAboardClientGameTest::launch);
            ctx.waitTicks(40);
            sp.getServer().runOnServer(server -> {
                ServerPlayer player = lieDown(server, head);
                ShipRecord ship = ShipStore.get(server).ships().iterator().next();
                // A ship nobody pilots drops anchor; there is one player here, so the sleeper holds the wheel too.
                ShipPilots.take(player, ship);
                ShipSailing.weigh(server, ship.id());
                ShipSailing.setThrottle(server, ship.id(), Throttle.FULL_AHEAD);
            });
            ctx.waitTicks(10);
            Vec3 before = ctx.computeOnClient(mc -> mc.player.position());
            for (int i = 0; i < 40; i++) {
                ctx.waitTick();
                ctx.runOnClient(SleepAboardClientGameTest::checkInBed);
            }
            Vec3 after = ctx.computeOnClient(mc -> mc.player.position());
            check(after.distanceTo(before) > 2, "the sleeper should have sailed with the ship (" + after.distanceTo(
                    before) + ")");
            ctx.takeScreenshot(TestScreenshotOptions.of("sleep_aboard_view"));
            ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            ctx.waitTicks(3);
            ctx.takeScreenshot(TestScreenshotOptions.of("sleep_aboard_body"));
            ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));

            sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .stopSleepInBed(true, true));
            ctx.waitTicks(10);
            ctx.runOnClient(mc -> checkOnDeck(mc, head));
            ctx.takeScreenshot(TestScreenshotOptions.of("sleep_aboard_awake"));

            sitOnAForeignSeat(ctx, sp, head);

            // The sea lifts and lowers the ship between the server's waking and the client's: wake at several moments
            // of the swell, each time onto the deck and not into it.
            for (int i = 0; i < WAKINGS; i++) {
                sp.getServer().runOnServer(server -> lieDown(server, head));
                ctx.waitTicks(11);
                sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                        .stopSleepInBed(true, true));
                ctx.waitTicks(12);
                ctx.runOnClient(mc -> checkOnDeck(mc, head));
            }
        }
    }

    /** A seat as other mods make them, an entity at a block of the ship's plot: its rider stays on it under way. */
    private static void sitOnAForeignSeat(ClientGameTestContext ctx, TestSingleplayerContext sp, BlockPos head) {
        BlockPos place = head.east(3); // bare deck, with nothing beside it to land on
        sp.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
            ServerLevel level = player.level();
            Entity seat = EntityTypes.INTERACTION.create(level, EntitySpawnReason.COMMAND);
            seat.setPos(place.getX() + 0.5, place.getY() + 0.1, place.getZ() + 0.5);
            level.addFreshEntity(seat);
            check(player.startRiding(seat), "the server should let the player sit aboard");
            ShipRecord ship = ShipStore.get(server).ships().iterator().next();
            ShipPilots.take(player, ship);
            ShipSailing.weigh(server, ship.id());
            ShipSailing.setThrottle(server, ship.id(), Throttle.FULL_AHEAD);
        });
        ctx.waitTicks(10);
        Vec3 before = ctx.computeOnClient(mc -> mc.player.position());
        for (int i = 0; i < 40; i++) {
            ctx.waitTick();
            ctx.runOnClient(mc -> {
                check(mc.player.isPassenger(), "the client's player should stay seated");
                Entity seat = mc.player.getVehicle();
                ShipBodies.Body body = ShipBodies.hullAt(mc.level, head);
                check(body != null, "the client should know the ship");
                Point3 at = PlotSpace.toPlot(body.transform(), body.plotOrigin(),
                        new Point3(seat.getX(), seat.getY(), seat.getZ()));
                double off = Math.hypot(at.x() - place.getX() - 0.5, at.z() - place.getZ() - 0.5);
                check(off < TOLERANCE, "the client's seat is " + off + " blocks out of its place");
                check(mc.player.distanceTo(seat) < 2, "the client's sitter should be on the seat");
            });
        }
        Vec3 after = ctx.computeOnClient(mc -> mc.player.position());
        check(after.distanceTo(before) > 1, "the sitter should have sailed with the ship (" + after.distanceTo(
                before) + ")");
        sp.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
            Entity seat = player.getVehicle();
            player.stopRiding();
            seat.discard();
        });
        ctx.waitTicks(10);
        ctx.runOnClient(mc -> checkOnDeck(mc, head));
    }

    /** Builds a workboat with a hammock on open water, launches it, turns it off the grid and puts the player aboard. */
    private static BlockPos launch(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
        ServerLevel level = player.level();
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockState wall = Blocks.STONE.defaultBlockState();
        int quiet = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (BlockPos pos : BlockPos.betweenClosed(DECK.offset(-20, -4, -20), DECK.offset(45, 0, 45))) {
            BlockPos r = pos.subtract(DECK);
            boolean edge = r.getX() == -20 || r.getX() == 45 || r.getZ() == -20 || r.getZ() == 45 || r.getY() == -4;
            level.setBlock(pos, edge ? wall : water, quiet);
        }
        Workboat.build(level, DECK);
        BlockState hammock = ModBlocks.block("hammock").defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
        level.setBlock(DECK.offset(FOOT), hammock.setValue(BedBlock.PART, BedPart.FOOT), quiet);
        level.setBlock(DECK.offset(HEAD), hammock.setValue(BedBlock.PART, BedPart.HEAD), quiet);
        ShipTransfer.Result launched = ShipTransfer.launch(level, DECK.offset(Workboat.HELM));
        check(launched.ok(), "launch refused: " + launched.message().getString());
        ShipStore store = ShipStore.get(server);
        ShipRecord ship = store.ship(launched.shipId()).orElseThrow();
        store.put(ship.withPose(new ShipPose(ship.pose().x(), ship.pose().y(),
                ship.pose().z(), YAW)));
        ship = store.ship(launched.shipId()).orElseThrow();
        Point3 beside = ship.transform().toWorld(new Point3(ship.helm().x() + HEAD.getX() - Workboat.HELM.getX() - 1.0,
                ship.helm().y() + 0.1, ship.helm().z() + 1.7));
        player.teleportTo(beside.x(), beside.y(), beside.z());
        return new BlockPos(ship.plotOrigin().x() + ship.helm().x() + HEAD.getX() - Workboat.HELM.getX(),
                ship.plotOrigin().y() + ship.helm().y(), ship.plotOrigin().z() + ship.helm().z());
    }

    /** Uses the hammock as the player would, and returns the sleeping player. */
    private static ServerPlayer lieDown(MinecraftServer server, BlockPos head) {
        ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
        player.gameMode.useItemOn(player, player.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(head), Direction.UP, head, false));
        check(player.isSleeping(), "the server should let the player sleep aboard");
        return player;
    }

    private static void checkOnDeck(Minecraft mc, BlockPos head) {
        check(!mc.player.isSleeping(), "the client's player should be awake");
        ShipBodies.Body body = body(mc, head);
        Point3 at = PlotSpace.toPlot(body.transform(), body.plotOrigin(),
                new Point3(mc.player.getX(), mc.player.getY(), mc.player.getZ()));
        check(Math.abs(at.y() - head.getY()) < 0.2, "the woken player should be on the deck ("
                + (at.y() - head.getY()) + ")");
        check(Math.hypot(at.x() - head.getX() - 0.5, at.z() - head.getZ() - 0.5) < 3.5,
                "the woken player should be beside the hammock");
    }

    private static void checkInBed(Minecraft mc) {
        check(mc.player.isSleeping(), "the client's player should stay asleep");
        BlockPos head = mc.player.getSleepingPos().orElseThrow();
        ShipBodies.Body body = body(mc, head);
        Point3 at = PlotSpace.toPlot(body.transform(), body.plotOrigin(),
                new Point3(mc.player.getX(), mc.player.getY(), mc.player.getZ()));
        double off = Math.hypot(at.x() - head.getX() - 0.5, at.z() - head.getZ() - 0.5);
        check(off < TOLERANCE, "the client's sleeper is " + off + " blocks out of the hammock");
        check(Math.abs(ShipSleepers.yaw((Entity) mc.player) - YAW) < 1, "the sleeper should turn with the ship ("
                + ShipSleepers.yaw((Entity) mc.player) + ")");
    }

    private static ShipBodies.Body body(Minecraft mc, BlockPos head) {
        ShipBodies.Body body = ShipBodies.hullAt(mc.level, head);
        check(body != null, "the client should know the ship");
        check(mc.player.isSleeping() == (SleepAboard.shipOf(mc.player) != null), "asleep means asleep aboard here");
        return body;
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }
}
