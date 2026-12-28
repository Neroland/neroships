package za.co.neroland.neroships.gametest;

import java.util.Optional;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import za.co.neroland.neroships.block.DriveBlockEntity;
import za.co.neroland.neroships.client.HelmScreen;
import za.co.neroland.neroships.command.Workboat;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.server.ShipHelm;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.server.StarTravel;
import za.co.neroland.neroships.ship.ShipBlocks;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.motion.Flight;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.star.StarRules;
import za.co.neroland.neroships.ship.star.StarWorld;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * A journey between worlds on the real client: a workboat with a Lift Drive and a Star Drive leaves the top of the sky
 * for the End with the player on deck, and comes home on an order given on the helm's Star Chart. Each time the client
 * has to find its player standing on the ship. Test-only; writes no player data.
 */
@SuppressWarnings("UnstableApiUsage")
public class StarJourneyClientGameTest implements FabricClientGameTest {

    private static final BlockPos DECK = new BlockPos(0, 101, 0);
    private static final BlockPos LIFT = new BlockPos(3, 1, 3);
    private static final BlockPos STAR = new BlockPos(3, 1, 1);
    private static final int WAIT = StarRules.COUNTDOWN + 400;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        if (Boolean.getBoolean("neroland.seas.capture") || Boolean.getBoolean("neroland.gallery.capture")) {
            return; // the gallery capture run of this source set
        }
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            sp.getServer().runCommand("gamemode survival @a");
            sp.getServer().runOnServer(StarJourneyClientGameTest::launch);
            ctx.waitTicks(40);
            StarWorld end = new StarWorld("minecraft:the_end", "minecraft:the_end", "The End", true, false,
                    Optional.empty());
            sp.getServer().runOnServer(server -> {
                ShipHelm.Outcome out = StarTravel.depart(server, ship(server), end);
                check(out.ok(), "the ship should be ready to leave: " + out);
            });
            ctx.waitFor(mc -> mc.level != null && mc.level.dimension().equals(net.minecraft.world.level.Level.END),
                    WAIT);
            ctx.waitTicks(60);
            ctx.runOnClient(StarJourneyClientGameTest::checkOnDeck);
            look(ctx, "star_journey_end");

            sp.getServer().runOnServer(server -> {
                ShipRecord ship = ship(server);
                ShipHelm.openScreen(server.getPlayerList().getPlayers().getFirst(), ship,
                        ShipBlocks.pos(ship.plotOrigin()).offset(ship.helm().x(), ship.helm().y(), ship.helm().z()));
            });
            ctx.waitForScreen(HelmScreen.class);
            ctx.waitTicks(10);
            ctx.clickScreenButton("neroships.helm.button.route");
            ctx.waitTicks(2);
            ctx.clickScreenButton("neroships.helm.button.stars");
            ctx.waitTicks(4);
            ctx.takeScreenshot(TestScreenshotOptions.of("star_journey_page"));
            ctx.clickScreenButton("neroships.helm.button.star_go");
            ctx.waitTicks(30);
            ctx.takeScreenshot(TestScreenshotOptions.of("star_journey_leaving"));
            ctx.waitFor(mc -> mc.level != null
                    && mc.level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD), WAIT);
            ctx.waitTicks(60);
            ctx.runOnClient(StarJourneyClientGameTest::checkOnDeck);
            ctx.runOnClient(mc -> check(mc.gui.screen() == null, "the helm screen should have closed on the way"));
            look(ctx, "star_journey_home");
        }
    }

    private static void look(ClientGameTestContext ctx, String name) {
        ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        ctx.waitTicks(3);
        ctx.takeScreenshot(TestScreenshotOptions.of(name));
        ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
    }

    private static ShipRecord ship(MinecraftServer server) {
        return ShipStore.get(server).ships().iterator().next();
    }

    /** Launches the boat from a small pond, charges her drives and puts her, with the player, at the top of the sky. */
    private static void launch(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
        ServerLevel level = player.level();
        int quiet = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (BlockPos pos : BlockPos.betweenClosed(DECK.offset(-6, -4, -6), DECK.offset(20, 0, 12))) {
            BlockPos r = pos.subtract(DECK);
            boolean edge = r.getX() == -6 || r.getX() == 20 || r.getZ() == -6 || r.getZ() == 12 || r.getY() == -4;
            level.setBlock(pos, (edge ? Blocks.STONE : Blocks.WATER).defaultBlockState(), quiet);
        }
        Workboat.build(level, DECK);
        for (BlockPos at : new BlockPos[] {LIFT, STAR}) {
            level.setBlock(DECK.offset(at), ModBlocks.block(at == LIFT ? "lift_drive" : "star_drive")
                    .defaultBlockState(), quiet);
            if (level.getBlockEntity(DECK.offset(at)) instanceof DriveBlockEntity drive) {
                drive.add(drive.capacity());
            }
        }
        ShipTransfer.Result launched = ShipTransfer.launch(level, DECK.offset(Workboat.HELM));
        check(launched.ok(), "launch refused: " + launched.message().getString());
        ShipStore store = ShipStore.get(server);
        ShipRecord ship = ship(server);
        ShipSailing.settle(server, ship.id());
        store.put(ship(server).withPose(new ShipPose(ship.pose().x(), 296, ship.pose().z(), 0))
                .withWaterline(Double.NaN));
        store.setPhase(ship.id(), Flight.Phase.AIRBORNE);
        player.teleportTo(ship.pose().x() - 1, 295.6, ship.pose().z());
    }

    private static void checkOnDeck(Minecraft mc) {
        Point3 me = new Point3(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        ShipBodies.Body[] bodies = ShipBodies.bodies(mc.level);
        check(bodies.length == 1, "the client should know the one ship");
        ShipBodies.Body body = bodies[0];
        Point3 helm = body.transform().toWorld(body.transform().pivot());
        check(Math.abs(me.y() - (helm.y() - 0.5)) < 0.6 && Math.hypot(me.x() - helm.x(), me.z() - helm.z()) < 3,
                "the player should stand by the helm: " + me + ", helm " + helm);
        check(mc.player.onGround(), "the player should stand on the deck");
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }
}
