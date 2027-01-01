package za.co.neroland.neroships.gametest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import za.co.neroland.nerolandcore.economy.Business;
import za.co.neroland.nerolandcore.economy.BusinessProvider;
import za.co.neroland.nerolandcore.economy.Businesses;
import za.co.neroland.nerolandcore.economy.CoreCurrencies;
import za.co.neroland.nerolandcore.economy.Currency;
import za.co.neroland.nerolandcore.economy.CurrencyApi;
import za.co.neroland.nerolandcore.economy.CurrencyProvider;
import za.co.neroland.neroships.block.BerthMarkerBlockEntity;
import za.co.neroland.neroships.block.FittingBlock;
import za.co.neroland.neroships.command.Workboat;
import za.co.neroland.neroships.menu.BerthMenu;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.registry.ModBlocks;
import za.co.neroland.neroships.server.Berths;
import za.co.neroland.neroships.server.Ferries;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.server.ShipServer;
import za.co.neroland.neroships.server.Voyages;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.berth.BerthPlan;
import za.co.neroland.neroships.ship.berth.Lie;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.motion.Throttle;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;
import za.co.neroland.neroships.ship.voyage.Stop;
import za.co.neroland.neroships.ship.voyage.Voyage;

/**
 * Docking against the real server, on the {@code sailing_basin} structure. A Berth Marker in the wall across the basin
 * is set through its own screen; a workboat sails a little ahead, is stopped, eased two blocks sideways and on against
 * the wall, and lies at anchor there, exactly on the grid. The berth is on the ship's route, so the course moves on to
 * the next stop; it is saved as her home berth at the helm; and she moors from it, which forgets the route. She also
 * sails as a ferry: of two visitors with a ticket, the one still aboard when she docks pays the company her owner chose, and the one who
 * left pays nothing.
 */
final class ShipBerthTests {

    private static final BlockPos DECK_IN_BASIN = new BlockPos(2, 4, 6);
    /** In the wall across the basin, facing the ship. */
    private static final BlockPos MARKER = new BlockPos(22, 4, 9);
    private static final BerthPlan PLAN = new BerthPlan(Lie.BOW_IN, 17, 6, 1);
    /** Where the helm ends up: the bow one block off the wall, two blocks south of where the ship was launched. */
    private static final BlockPos BERTHED_DECK = new BlockPos(10, 4, 8);

    private static final int FARE = 25;

    private ShipBerthTests() {
    }

    static void shipDocksInABerth(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        if (!ShipTransferTests.preflight(helper, server)) {
            return;
        }
        BlockPos origin = helper.absolutePos(DECK_IN_BASIN);
        BlockPos post = helper.absolutePos(MARKER);
        Workboat.build(level, origin);
        level.setBlock(post, ModBlocks.block("berth_marker").defaultBlockState()
                .setValue(FittingBlock.FACING, Direction.WEST), Block.UPDATE_CLIENTS);
        ServerPlayer pilot = helper.makeMockServerPlayerInLevel();
        ServerPlayer rider = helper.makeMockServerPlayerInLevel();
        ServerPlayer leaver = helper.makeMockServerPlayerInLevel();
        Bank bank = new Bank();
        CurrencyProvider before = CurrencyApi.provider();
        int[] id = {0};
        int[] waited = {0};
        Steps.of(helper).cleanup(() -> {
            ShipPilots.release(pilot);
            CurrencyApi.setProvider(before);
            Businesses.setProvider(null);
            server.getPlayerList().remove(pilot);
            server.getPlayerList().remove(rider);
            server.getPlayerList().remove(leaver);
            level.setBlock(post, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }).then(() -> {
            BerthMarkerBlockEntity marker = (BerthMarkerBlockEntity) level.getBlockEntity(post);
            pilot.snapTo(post.getX() - 1.5, post.getY() + 1, post.getZ() + 0.5, 0.0F, 0.0F);
            Berths.use(level, post, pilot);
            helper.assertTrue(pilot.containerMenu instanceof BerthMenu, "the marker should open its screen");
            BerthMenu menu = (BerthMenu) pilot.containerMenu;
            for (int button : new int[] {Lie.BOW_IN.ordinal(), BerthMenu.stepButton(BerthMenu.LENGTH, 2),
                    BerthMenu.stepButton(BerthMenu.BEAM, 1), BerthMenu.stepButton(BerthMenu.BEAM, 1),
                    BerthMenu.stepButton(BerthMenu.OFFSET, 2)}) {
                helper.assertTrue(menu.clickMenuButton(pilot, button), "button " + button + " should work");
            }
            helper.assertTrue(marker.plan().equals(PLAN), "the buttons should set the berth: " + marker.plan());
            pilot.closeContainer();

            ShipTransfer.Result launched = ShipTransfer.launch(level, origin.offset(Workboat.HELM),
                    ShipTransfer.StopAt.NONE, pilot);
            helper.assertTrue(launched.ok(), "launch refused: " + launched.message().getString());
            id[0] = launched.shipId();
            ShipRecord ship = ShipStore.get(server).ship(id[0]).orElseThrow();
            pilot.snapTo(origin.getX() + 4.5, origin.getY() + 1, origin.getZ() + 2.5, 0.0F, 0.0F);
            helper.assertTrue(!Voyages.edit(pilot, ship, ShipPayloads.HelmEdit.ADD_STOP, 0).ok(),
                    "a berth the ship does not lie in should not be saved");
            String dimension = level.dimension().identifier().toString();
            ShipStore.get(server).setVoyage(id[0], Voyage.EMPTY
                    .with(new Stop(dimension, new Cell(post.getX(), post.getY(), post.getZ()), ""))
                    .with(new Stop(dimension, new Cell(post.getX() + 500, post.getY(), post.getZ()), "Far Pier"))
                    .headingFor(0));
            CurrencyApi.setProvider(bank);
            bank.deposit(rider.getUUID(), CoreCurrencies.CREDITS, 100);
            bank.deposit(leaver.getUUID(), CoreCurrencies.CREDITS, 100);
            helper.assertTrue(!Ferries.edit(rider, ship, ShipPayloads.HelmEdit.FERRY_OPEN, 1).ok(),
                    "only the owner should open the ferry");
            helper.assertTrue(Ferries.edit(pilot, ship, ShipPayloads.HelmEdit.FERRY_FARE, FARE).ok()
                    && Ferries.edit(pilot, ship, ShipPayloads.HelmEdit.FERRY_OPEN, 1).ok(), "the ferry should open");
            helper.assertTrue(!Ferries.view(server, ship, 0, pilot).choice()
                    && !Ferries.edit(pilot, ship, ShipPayloads.HelmEdit.FERRY_PAYEE, 0).ok(),
                    "without companies there is nobody else to pay");
            Businesses.setProvider(new OneCompany(pilot.getUUID()));
            helper.assertTrue(!Ferries.edit(rider, ship, ShipPayloads.HelmEdit.FERRY_PAYEE, 0).ok(),
                    "only the owner should choose who is paid");
            helper.assertTrue(Ferries.edit(pilot, ship, ShipPayloads.HelmEdit.FERRY_PAYEE, 0).ok()
                    && Ferries.view(server, ship, 0, pilot).company().equals(OneCompany.NAME),
                    "the owner should see the company they chose");
            helper.assertTrue(!Ferries.view(server, ship, 0, rider).choice()
                    && Ferries.view(server, ship, 0, rider).company().isEmpty(), "nobody else should see it");
            for (ServerPlayer visitor : new ServerPlayer[] {rider, leaver}) {
                aboard(server, id[0], visitor);
                ticket(level, ship, visitor);
                helper.assertTrue(Ferries.view(server, ship, 0, pilot).tickets() == (visitor == rider ? 0 : 1),
                        "the first use should only show the price");
                ticket(level, ship, visitor);
            }
            helper.assertTrue(Ferries.view(server, ship, 0, pilot).tickets() == 2, "both should hold a ticket");
            ShipPilots.take(pilot, ship);
            ShipSailing.weigh(server, id[0]);
            return true;
        }).then(() -> {
            // A ship that has not been under way stays where it is, however near the berth.
            helper.assertTrue(!ShipSailing.docking(id[0]), "a ship should not dock before it has sailed");
            aboard(server, id[0], rider);
            aboard(server, id[0], leaver);
            if (++waited[0] <= 40) {
                return false;
            }
            int passengers = Ferries.view(server, ShipStore.get(server).ship(id[0]).orElseThrow(), 0, pilot).passengers();
            helper.assertTrue(passengers == 2, "two passengers should be aboard, not " + passengers);
            leaver.snapTo(post.getX() + 6.5, post.getY() + 1, post.getZ() + 0.5, 0.0F, 0.0F);
            return true;
        }).then(() -> {
            aboard(server, id[0], rider);
            ShipSailing.setThrottle(server, id[0], Throttle.FULL_AHEAD);
            return pose(server, id[0]).x() > origin.getX() + Workboat.HELM.getX() + 1.5;
        }).then(() -> {
            aboard(server, id[0], rider);
            ShipSailing.setThrottle(server, id[0], Throttle.STOP);
            return ShipSailing.docking(id[0]);
        }).then(() -> {
            aboard(server, id[0], rider);
            return ShipStore.get(server).ship(id[0]).orElseThrow().anchored();
        }).then(() -> {
            helper.assertTrue(bank.of(rider) == 100 - FARE && bank.of(pilot) == 0
                    && bank.getBalance(OneCompany.ACCOUNT, CoreCurrencies.CREDITS) == FARE,
                    "the passenger aboard should have paid the company: " + bank.of(rider) + ", " + bank.of(pilot));
            helper.assertTrue(bank.of(leaver) == 100, "a passenger who left should pay nothing");
            helper.assertTrue(Ferries.view(server, ShipStore.get(server).ship(id[0]).orElseThrow(), 0, pilot).tickets() == 0,
                    "arriving should use up the tickets");
            BlockPos helm = helper.absolutePos(BERTHED_DECK).offset(Workboat.HELM);
            ShipPose at = pose(server, id[0]);
            helper.assertTrue(at.x() == helm.getX() + 0.5 && at.z() == helm.getZ() + 0.5 && at.yaw() == 0,
                    "the ship should lie exactly in its berth, not at " + at.x() + " " + at.z() + " " + at.yaw());
            helper.assertTrue(!ShipSailing.docking(id[0]) && !ShipSailing.underWay(id[0]), "docking should be over");
            ShipStore store = ShipStore.get(server);
            ShipRecord ship = store.ship(id[0]).orElseThrow();
            helper.assertTrue(store.voyage(id[0]).course() == 1, "the course should move on to the next stop");
            helper.assertTrue(!Voyages.edit(pilot, ship, ShipPayloads.HelmEdit.ADD_STOP, 0).ok(),
                    "a berth should be on the route only once");
            helper.assertTrue(!Voyages.edit(pilot, ship, ShipPayloads.HelmEdit.SET_COURSE, 0).ok(),
                    "no course should be set for the berth she lies in");
            helper.assertTrue(Voyages.edit(pilot, ship, ShipPayloads.HelmEdit.SET_HOME, 0).ok()
                    && store.voyage(id[0]).home().isPresent(), "the berth should become her home");
            ShipPayloads.HelmRoute seen = Voyages.view(server, ship, 0);
            helper.assertTrue(seen.docked() && seen.stops().size() == 2 && seen.stops().get(1).distance() > 400
                    && !seen.stops().get(0).gone(), "the route page should list both stops: " + seen);
            ShipPilots.release(pilot);
            ShipTransfer.Result moored = ShipServer.moor(server, id[0]);
            helper.assertTrue(moored.ok(), "mooring refused: " + moored.message().getString());
            helper.assertTrue(store.voyage(id[0]).isEmpty(), "a moored ship should leave no route behind");
            Workboat.clear(level, helm.subtract(Workboat.HELM));
            return true;
        }).start();
    }

    /** Stands {@code player} on the deck beside the helm, wherever the ship is (mock players have no client). */
    private static void aboard(MinecraftServer server, int id, ServerPlayer player) {
        ShipPose at = ShipSailing.presented(ShipStore.get(server).ship(id).orElseThrow(),
                player.level().getGameTime());
        player.snapTo(at.x() + 2, at.y(), at.z(), 0.0F, 0.0F);
        player.setOnGround(true);
    }

    private static void ticket(ServerLevel level, ShipRecord ship, ServerPlayer player) {
        Cell o = ship.plotOrigin();
        Ferries.ticketBox(level, new BlockPos(o.x(), o.y(), o.z()), player);
    }

    /** One company that only {@code owner} may collect for. */
    private record OneCompany(UUID owner) implements BusinessProvider {

        static final UUID ACCOUNT = new UUID(7, 8);
        static final String NAME = "Harbour Lines";

        @Override
        public List<Business> of(UUID player) {
            return owner.equals(player) ? List.of(new Business(ACCOUNT, NAME)) : List.of();
        }

        @Override
        public Optional<Business> find(UUID account) {
            return ACCOUNT.equals(account) ? Optional.of(new Business(ACCOUNT, NAME)) : Optional.empty();
        }
    }

    /** Credits for this test alone. */
    private static final class Bank implements CurrencyProvider {

        private final Map<UUID, Long> balances = new HashMap<>();

        long of(ServerPlayer player) {
            return balances.getOrDefault(player.getUUID(), 0L);
        }

        @Override
        public long getBalance(UUID player, Currency currency) {
            return balances.getOrDefault(player, 0L);
        }

        @Override
        public boolean deposit(UUID player, Currency currency, long amount) {
            balances.merge(player, amount, Long::sum);
            return true;
        }

        @Override
        public boolean withdraw(UUID player, Currency currency, long amount) {
            if (getBalance(player, currency) < amount) {
                return false;
            }
            balances.merge(player, -amount, Long::sum);
            return true;
        }

        @Override
        public void forgetPlayer(UUID player) {
            balances.remove(player);
        }
    }

    private static ShipPose pose(MinecraftServer server, int id) {
        return ShipSailing.pose(ShipStore.get(server).ship(id).orElseThrow());
    }
}
