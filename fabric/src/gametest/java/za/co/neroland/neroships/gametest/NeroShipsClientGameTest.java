package za.co.neroland.neroships.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;

import za.co.neroland.neroships.NeroShipsCommon;

/**
 * Smoke test for the 26.3 Fabric client: NeroShips is loaded and a singleplayer world starts with it.
 * Run with {@code gradlew :fabric:26.3:runClientGameTest} (opens a game window). Test-only; writes no player data.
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
        }
    }
}
