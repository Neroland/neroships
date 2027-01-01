package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.shapes.CollisionContext;

import za.co.neroland.nerolandcore.economy.Business;
import za.co.neroland.nerolandcore.economy.Businesses;
import za.co.neroland.nerolandcore.economy.CoreCurrencies;
import za.co.neroland.nerolandcore.economy.CurrencyApi;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.deck.LevelDeckShapes;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.crew.Role;
import za.co.neroland.neroships.ship.deck.DeckRule;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;
import za.co.neroland.neroships.ship.voyage.CargoOrder;
import za.co.neroland.neroships.ship.voyage.Ferry;
import za.co.neroland.neroships.ship.voyage.Stop;
import za.co.neroland.neroships.ship.voyage.TicketBook;
import za.co.neroland.neroships.ship.voyage.Voyage;

/**
 * Ferries, on the server. The owner opens a ship with a route to passengers and sets a fare on the helm screen; a
 * visitor who boards is told where she goes and what it costs, and takes a ticket at a Ticket Box aboard. The fare is
 * paid from passenger to owner, through Neroland Core's currency API, only when she docks at the ticket's stop with the
 * passenger still aboard: a trip that does not get there costs nothing. Nobody is charged without having taken a
 * ticket at that price. Tickets and who is aboard are session memory ({@link TicketBook}); nothing about a passenger is
 * saved, logged or told to anyone else, the owner's notice included, which is a sum and a count. The owner may let a
 * company of theirs collect the fares instead (Core's {@link Businesses}); passengers are not told.
 */
public final class Ferries {

    /** Ticks between two looks at who is aboard. */
    private static final int INTERVAL = 20;
    private static final String REASON = "ferry_fare";
    /** The longest company name the Ferry page shows. */
    private static final int MAX_COMPANY = 64;

    private static final TicketBook BOOK = new TicketBook();
    /** Visitors aboard a running ferry, and which: they have been welcomed. */
    private static final Map<UUID, Integer> WELCOMED = new HashMap<>();

    private Ferries() {
    }

    // ---- the helm screen ---------------------------------------------------------------------------------------

    /** One change asked for on the Ferry page; the caller has checked the menu. */
    public static ShipHelm.Outcome edit(ServerPlayer player, ShipRecord ship, int op, int index) {
        if (!ShipAccess.mayManage(player, ship)) {
            return ShipHelm.Outcome.no("neroships.refuse.manage");
        }
        ShipStore store = ShipStore.get(player.level().getServer());
        Ferry ferry = store.ferry(ship.id());
        if (op == ShipPayloads.HelmEdit.FERRY_PAYEE) {
            // Not even an operator: it is the owner's money and the owner's companies.
            if (!owns(player, ship) || !Businesses.available()) {
                return ShipHelm.Outcome.no("neroships.refuse.manage");
            }
            Ferry next = ferry.withCompany(Optional.ofNullable(
                    Businesses.next(player.getUUID(), ferry.company().orElse(null))));
            store.setFerry(ship.id(), next);
            String name = company(player.getUUID(), next);
            return name.isEmpty() ? ShipHelm.Outcome.ok("neroships.helm.ferry.status.payee_you")
                    : ShipHelm.Outcome.ok("neroships.helm.ferry.status.payee", name);
        }
        if (op == ShipPayloads.HelmEdit.FERRY_FARE) {
            store.setFerry(ship.id(), ferry.withFare(index, NeroShipsConfig.maxFerryFare()));
            return ShipHelm.Outcome.ok("neroships.helm.ferry.status.fare", store.ferry(ship.id()).fare());
        }
        if (index == 0) {
            store.setFerry(ship.id(), ferry.withOpen(false));
            return ShipHelm.Outcome.ok("neroships.helm.ferry.status.closed");
        }
        Ferry.Need need = Ferry.need(ship.crew(), store.voyage(ship.id()));
        if (need != Ferry.Need.NOTHING) {
            return ShipHelm.Outcome.no(needKey(need));
        }
        store.setFerry(ship.id(), ferry.withOpen(true));
        return ShipHelm.Outcome.ok("neroships.helm.ferry.status.open");
    }

    private static String needKey(Ferry.Need need) {
        return switch (need) {
            case OWNER -> "neroships.helm.ferry.status.need_owner";
            case VISITORS -> "neroships.helm.ferry.status.need_visitors";
            case ROUTE, NOTHING -> "neroships.helm.ferry.status.need_route";
        };
    }

    private static boolean owns(ServerPlayer player, ShipRecord ship) {
        return ship.crew().owner().filter(player.getUUID()::equals).isPresent();
    }

    /** The name of the company {@code ferry} pays for {@code owner}; empty while the owner is paid. */
    private static String company(UUID owner, Ferry ferry) {
        return Businesses.chosen(owner, ferry.company().orElse(null)).map(Business::name)
                .map(n -> n.length() > MAX_COMPANY ? n.substring(0, MAX_COMPANY) : n).orElse("");
    }

    /** {@code ship}'s Ferry page for helm screen {@code containerId}: passengers and tickets are counts.
     * Who the fares go to is told only to her owner. */
    public static ShipPayloads.HelmFerry view(MinecraftServer server, ShipRecord ship, int containerId,
            ServerPlayer viewer) {
        boolean choice = viewer != null && owns(viewer, ship) && Businesses.available()
                && !Businesses.of(viewer.getUUID()).isEmpty();
        ShipStore store = ShipStore.get(server);
        Ferry ferry = store.ferry(ship.id());
        Voyage voyage = store.voyage(ship.id());
        int aboard = (int) WELCOMED.values().stream().filter(id -> id == ship.id()).count();
        return new ShipPayloads.HelmFerry(containerId, ferry.open(), ferry.runs(ship.crew(), voyage), ferry.fare(),
                NeroShipsConfig.maxFerryFare(), CurrencyApi.hasRealProvider(), voyage.target().isPresent(),
                voyage.target().map(Stop::name).orElse(""), aboard, BOOK.count(ship.id()),
                choice, choice ? company(viewer.getUUID(), ferry) : "");
    }

    // ---- the Ticket Box ----------------------------------------------------------------------------------------

    /** The Ticket Box at {@code pos} was used: shows the price of the trip, then takes a ticket for it. */
    public static void ticketBox(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Component title = Component.translatable("neroships.ferry.title");
        ShipRecord ship = ShipAccess.shipAt(level, pos).orElse(null);
        if (ship == null) {
            ShipNotices.info(player, title, Component.translatable("neroships.ferry.land"));
            return;
        }
        ShipStore store = ShipStore.get(level.getServer());
        Voyage voyage = store.voyage(ship.id());
        if (!store.ferry(ship.id()).runs(ship.crew(), voyage)) {
            ShipNotices.info(player, title, Component.translatable("neroships.ferry.not_running"));
            return;
        }
        Optional<Stop> to = voyage.target();
        if (to.isEmpty()) {
            ShipNotices.info(player, title, Component.translatable("neroships.ferry.no_course"));
            return;
        }
        Component trip = Component.translatable("neroships.ferry.to", Voyages.title(to.get()));
        if (ShipAccess.role(player, ship) != Role.NONE) {
            ShipNotices.info(player, trip, Component.translatable("neroships.ferry.crew_free"));
            return;
        }
        int price = price(store.ferry(ship.id()));
        if (price == 0) {
            ShipNotices.info(player, trip, Component.translatable("neroships.ferry.free"));
            return;
        }
        TicketBook.Ticket ticket = new TicketBook.Ticket(ship.id(), to.get().withCargo(CargoOrder.NONE), price, ship.crew().owner().orElseThrow());
        long now = level.getServer().getTickCount();
        if (BOOK.offered(player.getUUID(), ticket, now)
                && CurrencyApi.getBalance(player.getUUID(), CoreCurrencies.CREDITS) < price) {
            ShipNotices.warn(player, trip, Component.translatable("neroships.ferry.too_poor", price));
            return;
        }
        switch (BOOK.ask(player.getUUID(), ticket, now)) {
            case PRICE_SHOWN -> ShipNotices.info(player, priced(to.get(), price),
                    Component.translatable("neroships.ferry.confirm"));
            case TAKEN -> ShipNotices.good(player, Component.translatable("neroships.ferry.taken"),
                    Component.translatable("neroships.ferry.pay_there", price));
            case HELD -> ShipNotices.info(player, Component.translatable("neroships.ferry.held"),
                    Component.translatable("neroships.ferry.pay_there", BOOK.held(player.getUUID()).price()));
        }
    }

    private static int price(Ferry ferry) {
        return ferry.price(NeroShipsConfig.maxFerryFare(), CurrencyApi.hasRealProvider());
    }

    private static Component priced(Stop to, int price) {
        return Component.translatable("neroships.ferry.priced", Voyages.title(to), price);
    }

    // ---- under way ---------------------------------------------------------------------------------------------

    /** Each second: welcomes visitors who boarded a running ferry, and cancels the tickets that can no longer be used. */
    static void tick(MinecraftServer server) {
        if (server.getTickCount() % INTERVAL != 0) {
            return;
        }
        ShipStore store = ShipStore.get(server);
        BOOK.prune(server.getTickCount());
        BOOK.drop((player, t) -> !usable(server, store, t)).keySet().forEach(id -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) {
                ShipNotices.info(player, Component.translatable("neroships.ferry.cancelled"),
                        Component.translatable("neroships.ferry.cancelled.body"));
            }
        });
        BOOK.drop((player, t) -> server.getPlayerList().getPlayer(player) == null);
        Set<UUID> seen = new HashSet<>();
        for (ShipRecord ship : store.snapshot()) {
            Ferry ferry = store.ferry(ship.id());
            Voyage voyage = store.voyage(ship.id());
            if (ship.state() != ShipLifecycle.AFLOAT || !ferry.runs(ship.crew(), voyage)) {
                continue;
            }
            for (ServerPlayer player : passengers(server, ship)) {
                seen.add(player.getUUID());
                Integer before = WELCOMED.put(player.getUUID(), ship.id());
                if (before == null || before != ship.id()) {
                    welcome(player, ferry, voyage);
                }
            }
        }
        WELCOMED.keySet().retainAll(seen);
    }

    private static void welcome(ServerPlayer player, Ferry ferry, Voyage voyage) {
        Component title = Component.translatable("neroships.ferry.title");
        if (voyage.target().isEmpty()) {
            ShipNotices.info(player, title, Component.translatable("neroships.ferry.no_course"));
            return;
        }
        Stop to = voyage.target().get();
        int price = price(ferry);
        ShipNotices.info(player, title, price > 0 ? priced(to, price)
                : Component.translatable("neroships.ferry.free_to", Voyages.title(to)));
    }

    private static boolean usable(MinecraftServer server, ShipStore store, TicketBook.Ticket t) {
        ShipRecord ship = ShipHelm.afloat(server, t.ship()).orElse(null);
        if (ship == null || ship.crew().owner().filter(t.payee()::equals).isEmpty()) {
            return false;
        }
        Voyage voyage = store.voyage(ship.id());
        return store.ferry(ship.id()).runs(ship.crew(), voyage)
                && (voyage.indexOf(t.to()) != Voyage.NONE || voyage.home().filter(t.to()::sameBerth).isPresent());
    }

    /**
     * {@code ship} has docked at {@code berth}: every ticket to it is used up, and each holder still aboard pays the
     * owner, or the company the owner chose. The owner, when online, is told the sum.
     */
    static void arrived(MinecraftServer server, ShipRecord ship, Stop berth) {
        ShipStore store = ShipStore.get(server);
        Map<UUID, TicketBook.Ticket> landed = BOOK.arrived(ship.id(), berth);
        if (landed.isEmpty()) {
            return;
        }
        UUID company = store.ferry(ship.id()).company().orElse(null);
        long total = 0;
        int paid = 0;
        for (ServerPlayer player : passengers(server, ship)) {
            TicketBook.Ticket t = landed.get(player.getUUID());
            if (t == null || !usable(server, store, t)) {
                continue;
            }
            Component title = Component.translatable("neroships.ferry.arrived", Voyages.title(berth));
            if (CurrencyApi.hasRealProvider() && CurrencyApi.transfer(player.getUUID(),
                    Businesses.payee(t.payee(), company), CoreCurrencies.CREDITS, t.price(), NeroShipsCommon.MOD_ID, REASON)) {
                total += t.price();
                paid++;
                ShipNotices.good(player, title, Component.translatable("neroships.ferry.paid", t.price()));
            } else {
                ShipNotices.warn(player, title, Component.translatable("neroships.ferry.not_paid"));
            }
        }
        ServerPlayer owner = ship.crew().owner().map(server.getPlayerList()::getPlayer).orElse(null);
        if (paid > 0 && owner != null) {
            ShipNotices.good(owner, Component.translatable("neroships.ferry.collected"),
                    Component.translatable(Businesses.chosen(owner.getUUID(), company).isPresent()
                            ? "neroships.ferry.collected.company" : "neroships.ferry.collected.body", total, paid));
        }
    }

    /** The visitors aboard {@code ship} now: living players in its dimension who hold no role on it. */
    private static List<ServerPlayer> passengers(MinecraftServer server, ShipRecord ship) {
        ServerLevel level = ShipTransfer.levelOf(server, ship.dimension());
        List<ServerPlayer> out = new ArrayList<>();
        if (level == null) {
            return out;
        }
        ShipPose pose = ShipSailing.presented(ship, level.getGameTime());
        ShipTransform t = new ShipTransform(pose, ship.pivot());
        LevelDeckShapes shapes = new LevelDeckShapes(level, ship.plotOrigin(), CollisionContext.empty());
        for (ServerPlayer p : level.players()) {
            boolean standing = p.onGround() && !p.isPassenger() && !p.isSleeping();
            if (p.isAlive() && !p.isSpectator() && ShipAccess.role(p, ship) == Role.NONE
                    && DeckRule.onBoard(standing, t, ship.size(), ShipBodies.box3(p.getBoundingBox()), shapes)) {
                out.add(p);
            }
        }
        return out;
    }

    // ---- session -----------------------------------------------------------------------------------------------

    /** Erasure: forgets {@code player} as a passenger and as someone to be paid. */
    public static void forget(UUID player) {
        BOOK.forget(player);
        WELCOMED.remove(player);
    }

    public static boolean mentions(UUID player) {
        return BOOK.mentions(player) || WELCOMED.containsKey(player);
    }

    static void clear() {
        BOOK.clear();
        WELCOMED.clear();
    }
}
