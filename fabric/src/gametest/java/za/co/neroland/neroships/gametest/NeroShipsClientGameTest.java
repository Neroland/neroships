package za.co.neroland.neroships.gametest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.economy.Business;
import za.co.neroland.nerolandcore.economy.BusinessProvider;
import za.co.neroland.nerolandcore.economy.Businesses;
import za.co.neroland.nerolandcore.economy.Currency;
import za.co.neroland.nerolandcore.economy.CurrencyApi;
import za.co.neroland.nerolandcore.economy.CurrencyProvider;
import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.block.BerthMarkerBlockEntity;
import za.co.neroland.neroships.block.FittingBlock;
import za.co.neroland.neroships.client.BerthScreen;
import za.co.neroland.neroships.client.ClientPreview;
import za.co.neroland.neroships.client.HelmScreen;
import za.co.neroland.neroships.client.PreviewScreen;
import za.co.neroland.neroships.command.GalleryCommands;
import za.co.neroland.neroships.command.GalleryFleetLayout;
import za.co.neroland.neroships.command.GalleryLayout;
import za.co.neroland.neroships.command.Workboat;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.server.CargoHoists;
import za.co.neroland.neroships.server.Ferries;
import za.co.neroland.neroships.server.ShipHelm;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.ship.ShipBlocks;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.crew.ShipCrew;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.motion.Throttle;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.voyage.CargoOrder;
import za.co.neroland.neroships.ship.voyage.Ferry;
import za.co.neroland.neroships.ship.voyage.Stop;
import za.co.neroland.neroships.ship.voyage.Voyage;

/**
 * Smoke test for the 26.4 Fabric client: NeroShips is loaded, a singleplayer world starts with it, and the launch preview
 * runs from the helm to a ship afloat.
 * Run with {@code gradlew :fabric:26.4:runClientGameTest} (opens a game window). Test-only; writes no player data.
 */
@SuppressWarnings("UnstableApiUsage")
public class NeroShipsClientGameTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext ctx) {
        if (Boolean.getBoolean("neroland.seas.capture")) {
            return; // the dangerous seas run of this source set
        }
        if (!FabricLoader.getInstance().isModLoaded(NeroShipsCommon.MOD_ID)) {
            throw new AssertionError(NeroShipsCommon.MOD_ID + " is not loaded");
        }
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            ctx.waitTicks(20);
            previewALaunch(ctx, sp);
            dockInABerth(ctx, sp);
            planARoute(ctx, sp);
            openAFerry(ctx, sp);
            dockAtATower(ctx, sp);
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

    /** At the gallery's east quay: the marker's screen and outline, the pilot's guide, and the ship docking by itself. */
    private static void dockInABerth(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        BlockPos origin = new BlockPos(0, 200, 0);
        BlockPos marker = GalleryLayout.BERTH.at(origin);
        sp.getServer().runCommand("setblock 14 202 1 minecraft:barrier");
        sp.getServer().runCommand("tp @a 14.5 203 1.5 152 30");
        ctx.waitTicks(10);
        use(ctx, marker);
        ctx.waitFor(mc -> mc.gui.screen() instanceof BerthScreen);
        ctx.waitTicks(20);
        ctx.takeScreenshot("berth_screen");
        ctx.setScreen(() -> null);
        ctx.waitTicks(5);

        sp.getServer().runCommand("tp @a 3.5 206.5 -1.5 190 38");
        sp.getServer().runCommand("setblock 3 205 -2 minecraft:barrier");
        int ship = sp.getServer().computeOnServer(server -> {
            ShipStore store = ShipStore.get(server);
            int id = store.gallery().orElseThrow().ship();
            ShipPilots.take(server.getPlayerList().getPlayers().get(0), store.ship(id).orElseThrow());
            ShipSailing.weigh(server, id);
            return id;
        });
        ctx.waitTicks(10);
        ctx.takeScreenshot("berth_guide");
        sp.getServer().runOnServer(server -> ShipSailing.setThrottle(server, ship, Throttle.SLOW_AHEAD));
        ctx.waitTicks(15);
        sp.getServer().runOnServer(server -> ShipSailing.setThrottle(server, ship, Throttle.STOP));
        for (int i = 0; i < 200 && !sp.getServer().computeOnServer(server -> ShipSailing.docking(ship)); i++) {
            ctx.waitTick();
        }
        check(sp.getServer().computeOnServer(server -> ShipSailing.docking(ship)), "the ship should start docking");
        ctx.waitTicks(40);
        ctx.takeScreenshot("berth_docking");
        for (int i = 0; i < 600 && sp.getServer().computeOnServer(server -> ShipSailing.docking(ship)); i++) {
            ctx.waitTick();
        }
        check(sp.getServer().computeOnServer(server -> ShipStore.get(server).ship(ship).orElseThrow().anchored()),
                "the ship should lie at anchor in its berth");
        ctx.waitTicks(10);
        ctx.takeScreenshot("berth_docked");
        for (int i = 0; i < 400 && sp.getServer().computeOnServer(server -> CargoHoists.working(ship)); i++) {
            ctx.waitTick();
        }
        check(sp.getServer().computeOnServer(server -> ((Container) server.overworld()
                .getBlockEntity(GalleryLayout.HOIST_GOODS.at(origin))).isEmpty()), "the goods should be aboard");
        sp.getServer().runCommand("setblock 10 201 -15 minecraft:barrier");
        sp.getServer().runCommand("tp @a 10.3 202 -14.4 -62 24");
        ctx.waitTicks(20);
        ctx.takeScreenshot("cargo_hoist");
        use(ctx, GalleryLayout.HOIST.at(origin));
        ctx.waitTicks(5);
        ctx.takeScreenshot("cargo_hoist_used");
    }

    /** At the fleet basin's tower: the airship leaves her berth in the air, climbs a little and docks there again. */
    private static void dockAtATower(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        BlockPos marker = GalleryFleetLayout.towerMarker().at(new BlockPos(0, 200, 0));
        ctx.setScreen(() -> null);
        sp.getServer().runCommand("setblock 74 209 1 minecraft:barrier");
        sp.getServer().runCommand("tp @a 74.5 210 1.5 135 28");
        int ship = sp.getServer().computeOnServer(server -> {
            ShipPilots.release(server.getPlayerList().getPlayers().get(0));
            return ShipStore.get(server).gallery().orElseThrow().fleet().get(4);
        });
        ctx.waitTicks(60);
        sp.getConnection().waitForChunksRender();
        use(ctx, marker);
        ctx.waitFor(mc -> mc.gui.screen() instanceof BerthScreen);
        ctx.waitTicks(20);
        ctx.takeScreenshot("tower_screen");
        ctx.setScreen(() -> null);
        sp.getServer().runCommand("setblock 80 211 8 minecraft:barrier");
        sp.getServer().runCommand("tp @a 80.5 212 8.5 142 22");
        double height = sp.getServer().computeOnServer(server -> {
            ShipStore store = ShipStore.get(server);
            ShipPilots.take(server.getPlayerList().getPlayers().get(0), store.ship(ship).orElseThrow());
            ShipSailing.weigh(server, ship);
            ShipSailing.setThrottle(server, ship, Throttle.SLOW_AHEAD);
            return store.ship(ship).orElseThrow().pose().y();
        });
        ctx.waitTicks(5);
        ctx.getInput().holdKeyFor(o -> o.keyJump, 20);
        ctx.waitTicks(10);
        ctx.takeScreenshot("tower_guide");
        sp.getServer().runOnServer(server -> ShipSailing.setThrottle(server, ship, Throttle.STOP));
        for (int i = 0; i < 200 && !sp.getServer().computeOnServer(server -> ShipSailing.docking(ship)); i++) {
            ctx.waitTick();
        }
        check(sp.getServer().computeOnServer(server -> ShipSailing.docking(ship)), "the airship should start docking");
        for (int i = 0; i < 800 && sp.getServer().computeOnServer(server -> ShipSailing.docking(ship)); i++) {
            ctx.waitTick();
        }
        ctx.waitTicks(10);
        ctx.takeScreenshot("tower_docked");
        check(sp.getServer().computeOnServer(server -> {
            ShipRecord r = ShipStore.get(server).ship(ship).orElseThrow();
            return r.anchored() && r.pose().y() == height;
        }), "the airship should lie at anchor at her tower");
    }

    /** In that berth: the helm's Route page saves her home and shows her stops, and the panel points at the next one. */
    private static void planARoute(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        BlockPos marker = GalleryLayout.BERTH.at(new BlockPos(0, 200, 0));
        sp.getServer().runOnServer(server -> {
            ShipStore store = ShipStore.get(server);
            int id = store.gallery().orElseThrow().ship();
            String overworld = "minecraft:overworld";
            ((BerthMarkerBlockEntity) server.overworld().getBlockEntity(marker)).setName("Gallery Quay");
            store.setVoyage(id, Voyage.EMPTY
                    .with(new Stop(overworld, new Cell(marker.getX(), marker.getY(), marker.getZ()), "Gallery Quay")
                            .withCargo(CargoOrder.UNLOAD))
                    .with(new Stop(overworld, new Cell(620, 63, -480), "Northport").withCargo(CargoOrder.LOAD))
                    .with(new Stop(overworld, new Cell(-1240, 63, 310), "Saltmere"))
                    .headingFor(1));
            ShipRecord ship = store.ship(id).orElseThrow();
            ShipHelm.openScreen(server.getPlayerList().getPlayers().get(0), ship, ShipBlocks.pos(ship.plotOrigin())
                    .offset(ship.helm().x(), ship.helm().y(), ship.helm().z()));
        });
        ctx.waitFor(mc -> mc.gui.screen() instanceof HelmScreen);
        ctx.waitTicks(20);
        ctx.takeScreenshot("helm_screen");
        ctx.clickScreenButton("neroships.helm.button.route");
        ctx.waitTicks(5);
        ctx.clickScreenButton("neroships.helm.button.set_home");
        for (int i = 0; i < 100 && !sp.getServer().computeOnServer(NeroShipsClientGameTest::hasHome); i++) {
            ctx.waitTick();
        }
        check(sp.getServer().computeOnServer(NeroShipsClientGameTest::hasHome), "the berth should be her home now");
        ctx.waitTicks(10);
        ctx.takeScreenshot("helm_route");
        ctx.setScreen(() -> null);
        ctx.waitTicks(10);
        ctx.takeScreenshot("route_panel");
    }

    /** On that route: the helm's Ferry page opens her to passengers, and a visitor takes a ticket at a Ticket Box. */
    private static void openAFerry(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        CurrencyProvider before = CurrencyApi.provider();
        BlockPos box = sp.getServer().computeOnServer(server -> {
            CurrencyApi.setProvider(new RichProvider());
            ShipStore store = ShipStore.get(server);
            int id = store.gallery().orElseThrow().ship();
            ShipRecord ship = store.ship(id).orElseThrow();
            store.put(ship.withCrew(ShipCrew.ownedBy(server.getPlayerList().getPlayers().get(0).getUUID())));
            store.setFerry(id, new Ferry(false, 25));
            ShipPilots.release(server.getPlayerList().getPlayers().get(0));
            BlockPos helm = ShipBlocks.pos(ship.plotOrigin()).offset(ship.helm().x(), ship.helm().y(), ship.helm().z());
            BlockPos at = helm.offset(1, 0, -1);
            server.overworld().setBlockAndUpdate(at, ModBlocks.block("ticket_box").defaultBlockState()
                    .setValue(FittingBlock.FACING, Direction.NORTH));
            ShipHelm.openScreen(server.getPlayerList().getPlayers().get(0), store.ship(id).orElseThrow(), helm);
            return at;
        });
        try {
            ctx.waitFor(mc -> mc.gui.screen() instanceof HelmScreen);
            ctx.waitTicks(10);
            ctx.clickScreenButton("neroships.helm.button.route");
            ctx.waitTicks(5);
            ctx.clickScreenButton("neroships.helm.button.ferry");
            ctx.waitTicks(5);
            ctx.clickScreenButton("neroships.helm.ferry.carry");
            for (int i = 0; i < 100 && !sp.getServer().computeOnServer(server -> ferry(server).running()); i++) {
                ctx.waitTick();
            }
            check(sp.getServer().computeOnServer(server -> ferry(server).running()), "the ferry should be running");
            ctx.waitTicks(20);
            ctx.takeScreenshot("helm_ferry");
            sp.getServer().runOnServer(server -> Businesses.setProvider(new OneCompany()));
            ctx.waitTicks(20);
            ctx.clickScreenButton("neroships.helm.ferry.payee.you");
            for (int i = 0; i < 100 && sp.getServer().computeOnServer(server -> ferry(server).company()).isEmpty(); i++) {
                ctx.waitTick();
            }
            check(OneCompany.NAME.equals(sp.getServer().computeOnServer(server -> ferry(server).company())),
                    "the fares should go to the company");
            ctx.waitTicks(20);
            ctx.takeScreenshot("helm_ferry_company");
            ctx.setScreen(() -> null);
            // Now someone else's ship, so the player is a passenger.
            sp.getServer().runOnServer(server -> {
                ShipStore store = ShipStore.get(server);
                ShipRecord ship = store.ship(store.gallery().orElseThrow().ship()).orElseThrow();
                store.put(ship.withCrew(ShipCrew.ownedBy(new UUID(0, 1))));
            });
            ctx.waitTicks(200);
            use(ctx, box);
            ctx.waitTicks(20);
            ctx.takeScreenshot("ticket_box");
            use(ctx, box);
            ctx.waitTicks(20);
            ctx.takeScreenshot("ticket_taken");
            check(sp.getServer().computeOnServer(server -> ferry(server).tickets()) == 1, "a ticket should be taken");
        } finally {
            sp.getServer().runOnServer(server -> {
                CurrencyApi.setProvider(before);
                Businesses.setProvider(null);
            });
        }
    }

    private static ShipPayloads.HelmFerry ferry(MinecraftServer server) {
        ShipStore store = ShipStore.get(server);
        return Ferries.view(server, store.ship(store.gallery().orElseThrow().ship()).orElseThrow(), 0,
                server.getPlayerList().getPlayers().get(0));
    }

    /** Everyone may collect for one company. */
    private static final class OneCompany implements BusinessProvider {

        static final String NAME = "Harbour Lines";
        private static final Business COMPANY = new Business(new UUID(7, 8), NAME);

        @Override
        public List<Business> of(UUID player) {
            return List.of(COMPANY);
        }

        @Override
        public Optional<Business> find(UUID account) {
            return COMPANY.account().equals(account) ? Optional.of(COMPANY) : Optional.empty();
        }
    }

    /** Everyone has credits; nothing is kept. */
    private static final class RichProvider implements CurrencyProvider {

        @Override
        public long getBalance(UUID player, Currency currency) {
            return 1000;
        }

        @Override
        public boolean deposit(UUID player, Currency currency, long amount) {
            return true;
        }

        @Override
        public boolean withdraw(UUID player, Currency currency, long amount) {
            return true;
        }

        @Override
        public void forgetPlayer(UUID player) {
            // Nothing is kept.
        }
    }

    private static boolean hasHome(MinecraftServer server) {
        ShipStore store = ShipStore.get(server);
        return store.voyage(store.gallery().orElseThrow().ship()).home().isPresent();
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
