package za.co.neroland.neroships.gametest;

import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.client.ClientPreview;
import za.co.neroland.neroships.client.PreviewScreen;
import za.co.neroland.neroships.command.GalleryCommands;
import za.co.neroland.neroships.command.GalleryLayout;
import za.co.neroland.neroships.command.Workboat;

/**
 * Smoke test for the 26.4 Fabric client: NeroShips is loaded, a singleplayer world starts with it, and the launch preview
 * runs from the helm to a ship afloat.
 * Run with {@code gradlew :fabric:26.4:runClientGameTest} (opens a game window). Test-only; writes no player data.
 */
@SuppressWarnings("UnstableApiUsage")
public class NeroShipsClientGameTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext ctx) {
        if (!FabricLoader.getInstance().isModLoaded(NeroShipsCommon.MOD_ID)) {
            throw new AssertionError(NeroShipsCommon.MOD_ID + " is not loaded");
        }
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            ctx.waitTicks(20);
            previewALaunch(ctx, sp);
        }
    }

    /** At the gallery's pier: the helm opens the preview, a cut makes it ready, and Launch sets the boat afloat. */
    private static void previewALaunch(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        BlockPos origin = new BlockPos(0, 200, 0);
        sp.getServer().runCommand("time set noon");
        sp.getServer().runCommand("gamerule minecraft:send_command_feedback false");
        sp.getServer().runCommand("gamemode creative @a");
        sp.getServer().runCommand("tp @a 0.5 200 0.5");
        sp.getServer().runOnServer(server -> GalleryCommands.build(server.overworld(), origin));
        // Vanilla dresses chests up around Christmas; barrels keep the pictures the same all year.
        for (GalleryLayout.Offset boat : List.of(GalleryLayout.PIER_BOAT, GalleryLayout.MOORED_BOAT)) {
            BlockPos chest = boat.at(origin).offset(Workboat.CHEST);
            sp.getServer().runCommand("setblock " + chest.getX() + " " + chest.getY() + " " + chest.getZ()
                    + " minecraft:barrel[facing=up]");
        }
        // Close to the boat, high enough to see the whole deck and the pier, and able to reach all of it.
        sp.getServer().runCommand("attribute @p minecraft:block_interaction_range base set 32");
        sp.getServer().runCommand("setblock 1 206 -10 minecraft:barrier");
        sp.getServer().runCommand("tp @a 1.5 207 -9.5 126 36");
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.waitTicks(100);
        sp.getConnection().waitForChunksRender();

        BlockPos helm = GalleryLayout.helmOf(GalleryLayout.PIER_BOAT).at(origin);
        BlockPos pier = origin.offset(GalleryLayout.PIER_X, 0, GalleryLayout.PIER_FROM_Z);
        use(ctx, helm);
        ctx.waitFor(mc -> mc.gui.screen() instanceof PreviewScreen);
        ctx.waitTicks(5);
        ctx.takeScreenshot("launch_preview_whole_quay");
        check(ctx.computeOnClient(mc -> !ClientPreview.view().ready()), "the quay should stop the launch");
        ctx.clickScreenButton("neroships.preview.button.look");
        ctx.waitTicks(5);
        ctx.getInput().holdKey(o -> o.keyShift);
        ctx.waitTicks(3);
        use(ctx, pier);
        ctx.waitFor(mc -> ClientPreview.view().ready());
        ctx.getInput().releaseKey(o -> o.keyShift);
        ctx.waitTicks(5);
        ctx.takeScreenshot("launch_preview_look_around");
        sp.getServer().runCommand("tp @a 1.5 207 -9.5 105 33");
        ctx.waitTicks(3);
        use(ctx, helm);
        ctx.waitFor(mc -> mc.gui.screen() instanceof PreviewScreen);
        ctx.clickScreenButton("neroships.preview.button.turn_bow");
        ctx.waitFor(mc -> ClientPreview.view().bow() == 1);
        ctx.waitTicks(5);
        ctx.takeScreenshot("launch_preview_cut");
        ctx.clickScreenButton("neroships.preview.button.launch");
        ctx.waitFor(mc -> ClientPreview.view() == null && mc.gui.screen() == null);
        ctx.waitTicks(20);
        ctx.takeScreenshot("launch_preview_launched");
        check(ctx.computeOnClient(mc -> mc.level.getBlockState(helm).isAir()
                && !mc.level.getBlockState(pier).isAir()), "the boat should be afloat and the pier left behind");
    }

    private static void use(ClientGameTestContext ctx, BlockPos pos) {
        ctx.runOnClient(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
    }

    private static void check(boolean ok, String what) {
        if (!ok) {
            throw new AssertionError(what);
        }
    }
}
