package za.co.neroland.neroships.gametest;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.neroships.command.fixture.Coaster;
import za.co.neroland.neroships.command.fixture.FixturePalette;
import za.co.neroland.neroships.command.fixture.ShipPlan;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.registry.ModEntities;
import za.co.neroland.neroships.registry.ModItems;
import za.co.neroland.neroships.server.Grapples;
import za.co.neroland.neroships.server.Pirates;
import za.co.neroland.neroships.server.SeaMonsters;
import za.co.neroland.neroships.server.ShipBuoyancy;
import za.co.neroland.neroships.server.ShipCombat;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.ship.ShipBlocks;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.combat.PirateKind;
import za.co.neroland.neroships.ship.damage.HullDamage;
import za.co.neroland.neroships.ship.motion.Throttle;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * Every danger of the sea on the real client, on an open ocean: Razorfins, a Grasper and the Tidewyrm come for a
 * coaster, and then a pirate ship does. Fails when the client doesn't see one of them; its pictures are for the eye.
 * Runs with {@code :fabric:26.4.1:captureSeas} only. Test-only; writes no player data.
 */
@SuppressWarnings("UnstableApiUsage")
public class DangerousSeasClientGameTest implements FabricClientGameTest {

    private static final int SEA = 60;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        if (!Boolean.getBoolean("neroland.seas.capture")) {
            return;
        }
        ctx.getInput().resizeWindow(854, 480);
        try (TestSingleplayerContext sp = ctx.worldBuilder().adjustSettings(ui -> {
            // The player starts on the sea bed: creative, so that nobody drowns while the chunks are drawn.
            ui.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            ui.updateDimensions((registries, dims) -> {
                FlatLevelGeneratorSettings flat = FlatLevelGeneratorSettings.getDefault(
                        registries.lookupOrThrow(Registries.BIOME), registries.lookupOrThrow(Registries.STRUCTURE_SET),
                        registries.lookupOrThrow(Registries.PLACED_FEATURE)).withBiomeAndLayers(
                        List.of(new FlatLayerInfo(93, Blocks.STONE), new FlatLayerInfo(3, Blocks.SAND),
                                new FlatLayerInfo(28, Blocks.WATER)), Optional.empty(),
                        registries.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.DEEP_OCEAN));
                return dims.replaceOverworldGenerator(registries, new FlatLevelSource(flat));
            });
        }).create()) {
            ctx.waitTicks(40);
            ctx.runOnClient(mc -> mc.options.renderDistance().set(8));
            ctx.waitTicks(160);
            sp.getServer().runCommand("time set 2000");
            sp.getServer().runCommand("difficulty normal");
            sp.getServer().runCommand("effect give @a minecraft:resistance infinite 255 true");
            sp.getServer().runOnServer(DangerousSeasClientGameTest::launch);
            sp.getServer().runCommand("gamemode survival @a");
            ctx.waitTicks(40);
            ctx.runOnClient(mc -> {
                if (!mc.gui.hud.isHidden()) {
                    mc.gui.hud.toggle();
                }
            });
            sp.getServer().runOnServer(server -> {
                ShipPilots.take(player(server), ship(server));
                ShipSailing.weigh(server, ship(server).id());
                ShipSailing.setThrottle(server, ship(server).id(), Throttle.SLOW_AHEAD);
            });
            if (Boolean.getBoolean("neroland.seas.pirates")) {
                pirates(ctx, sp);
                return;
            }
            monster(ctx, sp, SeaMonsters.Kind.RAZORFIN, ModEntities.RAZORFIN.get(), new int[] {60, 60}, 16, 5);
            monster(ctx, sp, SeaMonsters.Kind.GRASPER, ModEntities.GRASPER_ARM.get(), new int[] {120, 80, 100}, 26, 12);
            monster(ctx, sp, SeaMonsters.Kind.TIDEWYRM, ModEntities.TIDEWYRM.get(), new int[] {100, 80, 80, 80}, 34, 14);
            // What her crew would do after a fight: tar on every mark, and time to pump.
            sp.getServer().runOnServer(server -> {
                ShipRecord ship = ship(server);
                for (HullDamage.Mark mark : ShipStore.get(server).sea(ship.id()).damage().list()) {
                    ShipCombat.mend(player(server), player(server).level(), ShipBlocks.pos(ship.plotOrigin())
                            .offset(ShipBlocks.pos(mark.cell())), new ItemStack(ModItems.item("tar_bucket")));
                }
            });
            ctx.waitTicks(300);
            pirates(ctx, sp);
        }
    }

    private static void pirates(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        sp.getServer().runOnServer(server -> check(Pirates.send(player(server).level(), PirateKind.GALLEON,
                ship(server)), "a galleon finds room; flood " + ShipBuoyancy.known(ship(server).id()).flood() + ", sunk "
                + ShipBuoyancy.known(ship(server).id()).sunk() + ", waterline " + ship(server).waterline()));
        ctx.waitFor(mc -> count(mc, ModEntities.CORSAIR.get()) > 0, 400);
        ctx.waitTicks(60);
        // Her crew stands on her deck, not in her hold.
        sp.getServer().runOnServer(server -> {
            ShipRecord pirate = ShipStore.get(server).pirates().getFirst();
            for (Entity e : player(server).level().getAllEntities()) {
                check(e.getType() != ModEntities.CORSAIR.get() || e.getY() > pirate.pose().y() - 5.5,
                        "a corsair fell through the deck: " + e.getY() + ", helm at " + pirate.pose().y());
            }
        });
        for (int n = 0; n < 8; n++) {
            ctx.waitTicks(n == 0 ? 1 : 160);
            if (n == 4) {
                sp.getServer().runOnServer(server -> Grapples.attach(player(server).level(),
                        ShipStore.get(server).pirates().getFirst().id(), ship(server).id()));
                ctx.waitTicks(10);
            }
            view(ctx, "pirates_" + n, 0, 13, true);
        }
    }

    private static void monster(ClientGameTestContext ctx, TestSingleplayerContext sp, SeaMonsters.Kind kind,
            EntityType<?> seen, int[] waits, double far, double up) {
        sp.getServer().runOnServer(server -> check(SeaMonsters.send(player(server).level(), kind, ship(server),
                player(server)), kind + " finds room"));
        ctx.waitFor(mc -> count(mc, seen) > 0, 600);
        for (int n = 0; n < waits.length; n++) {
            ctx.waitTicks(waits[n]);
            view(ctx, kind.name().toLowerCase(java.util.Locale.ROOT) + "_" + n, far, up, false);
        }
        sp.getServer().runOnServer(server -> {
            for (Entity e : player(server).level().getAllEntities()) {
                if (e instanceof za.co.neroland.neroships.entity.SeaMonster) {
                    e.discard();
                }
            }
        });
        ctx.waitTicks(10);
    }

    /** Looks at the player's ship (with {@code both}, at the middle between the two ships) from the side. */
    private static void view(ClientGameTestContext ctx, String name, double far, double up, boolean both) {
        ctx.runOnClient(mc -> {
            ShipBodies.Body[] bodies = ShipBodies.bodies(mc.level);
            Vec3 at = bodies[0].bounds().getCenter();
            Vec3 way = new Vec3(0.35, 0, 1);
            double back = far;
            if (both && bodies.length > 1) {
                Vec3 other = bodies[1].bounds().getCenter();
                way = new Vec3(at.z - other.z, 0, other.x - at.x);
                at = at.add(other).scale(0.5);
                back = 14 + Math.hypot(way.x, way.z) * 0.6;
            }
            Vec3 from = new Vec3(at.x, SEA, at.z).add(way.normalize().scale(back)).add(0, up, 0);
            Vec3 d = new Vec3(at.x, SEA + 3, at.z).subtract(from);
            Display.BlockDisplay camera = EntityTypes.BLOCK_DISPLAY.create(mc.level, EntitySpawnReason.COMMAND);
            camera.snapTo(from.x, from.y, from.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)),
                    (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
            mc.setCameraEntity(camera);
        });
        ctx.waitTicks(2);
        ctx.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1600, 900)
                .withDestinationDir(Path.of(System.getProperty("neroland.seas.outDir"))));
        ctx.runOnClient(mc -> mc.setCameraEntity(mc.player));
    }

    private static int count(Minecraft mc, EntityType<?> type) {
        int n = 0;
        for (Entity e : mc.level.entitiesForRendering()) {
            n += e.getType() == type ? 1 : 0;
        }
        return n;
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static ShipRecord ship(MinecraftServer server) {
        return ShipStore.get(server).ships().iterator().next();
    }

    private static void launch(MinecraftServer server) {
        ServerPlayer player = player(server);
        ServerLevel level = player.level();
        ShipPlan plan = Coaster.plan();
        BlockPos origin = new BlockPos(player.getBlockX(), SEA - 1, player.getBlockZ());
        FixturePalette.build(level, origin, plan);
        player.teleportTo(origin.getX() + 9.5, origin.getY() + Coaster.DECK_Y + 1.2, origin.getZ() + 3.5);
        ShipTransfer.Result launched = ShipTransfer.launch(level, origin.offset(ShipBlocks.pos(plan.helm())),
                ShipTransfer.StopAt.NONE, player);
        check(launched.ok(), "launch refused: " + launched.message().getString());
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }
}
