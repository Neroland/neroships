package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerolandcore.freight.Freight;
import za.co.neroland.nerolandcore.freight.FreightPlace;
import za.co.neroland.nerolandcore.freight.FreightProvider;
import za.co.neroland.nerolandcore.freight.FreightQuote;
import za.co.neroland.nerolandcore.freight.FreightStatus;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.block.BerthMarkerBlockEntity;
import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.freight.FreightLedger;
import za.co.neroland.neroships.ship.freight.FreightRules;
import za.co.neroland.neroships.ship.storage.FreightStore;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;
import za.co.neroland.neroships.ship.voyage.Stop;

/**
 * Ships as a carrier in Neroland Core's freight contract ({@code neroships:ship}), which NeroColonies' trade lanes use.
 * A run is offered when a ship open to visitors has a saved berth (home or route) in both places. Ships keep no
 * timetable, so the goods wait at the pier until such a ship docks there. The freight is paperwork beside the ship's
 * own holds: it takes no slots and weighs nothing. Saved berths answer everything, so no chunk is loaded.
 *
 * <p>Only the ship's number goes on a shipment. The one at the wheel is told counts; nothing is logged.
 */
public final class ShipFreight implements FreightProvider {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, "ship");
    public static final ShipFreight INSTANCE = new ShipFreight();
    private static final int SWEEP_TICKS = 20;

    private ShipFreight() {
    }

    /** Common init: offers ships to Core. */
    public static void init() {
        Freight.register(INSTANCE);
    }

    // ---- the contract ------------------------------------------------------------------------------------------

    @Override
    public Identifier id() {
        return ID;
    }

    @Override
    public String nameKey() {
        return "neroships.freight.ship";
    }

    @Override
    public Optional<FreightQuote> quote(MinecraftServer server, FreightPlace from, FreightPlace to) {
        return takers(server).stream().anyMatch(b -> FreightRules.serves(b, from, to))
                ? Optional.of(new FreightQuote(ID, FreightQuote.NEXT_CARRIER, FreightRules.MAX_STACKS))
                : Optional.empty();
    }

    @Override
    public OptionalLong accept(MinecraftServer server, FreightPlace from, FreightPlace to, List<ItemStack> goods) {
        return goods.size() > FreightRules.MAX_STACKS || quote(server, from, to).isEmpty() ? OptionalLong.empty()
                : ledger(server).hold().accept(from, to, goods, "");
    }

    @Override
    public FreightStatus status(MinecraftServer server, long number) {
        return ledger(server).hold().status(number);
    }

    @Override
    public List<ItemStack> collect(MinecraftServer server, long number) {
        return ledger(server).hold().collect(number);
    }

    @Override
    public boolean recall(MinecraftServer server, long number) {
        return ledger(server).hold().recall(number);
    }

    // ---- ships -------------------------------------------------------------------------------------------------

    /** Shipments aboard ship {@code id}. */
    public static int aboard(MinecraftServer server, int id) {
        return ledger(server).aboard(id);
    }

    /** {@code ship} lies at {@code berth}: her freight for it goes ashore and waiting goods come aboard. */
    public static void docked(MinecraftServer server, ShipRecord ship, Stop berth) {
        FreightLedger ledger = ledger(server);
        if (!ledger.busy()) {
            return;
        }
        FreightLedger.Handled done = ledger.call(ship.id(), berth, takes(ship) ? berths(server, ship) : List.of(),
                NeroShipsConfig.colonyFreightPerShip(), now(server));
        if (!done.nothing()) {
            tell(ship.id(), done.taken() == 0 ? Component.translatable("neroships.freight.delivered", done.delivered())
                    : done.delivered() == 0 ? Component.translatable("neroships.freight.taken", done.taken())
                    : Component.translatable("neroships.freight.both", done.delivered(), done.taken()), true);
        }
    }

    /** Once a second: sends back what can't be delivered, and loads ships that lie at a berth with a pilot. */
    static void tick(MinecraftServer server) {
        if (server.getTickCount() % SWEEP_TICKS != 0) {
            return;
        }
        FreightLedger ledger = ledger(server);
        if (!ledger.busy()) {
            return;
        }
        ShipStore store = ShipStore.get(server);
        Map<Integer, Integer> back = ledger.sweep(id -> store.voyage(id).berths(), takers(server), now(server));
        back.forEach((id, n) -> tell(id, Component.translatable("neroships.freight.returned", n), false));
        for (ShipRecord ship : store.snapshot()) {
            // Only with someone at the wheel: goods should not board a ship that lies there for good.
            if (ship.state() != ShipLifecycle.AFLOAT || !ship.anchored() || store.voyage(ship.id()).isEmpty()
                    || ShipPilots.pilotOf(ship.id()).isEmpty()) {
                continue;
            }
            ServerLevel level = ShipTransfer.levelOf(server, ship.dimension());
            BerthMarkerBlockEntity marker = level == null ? null : Berths.lyingAt(level, ship);
            if (marker != null) {
                docked(server, ship, Voyages.stop(ship.dimension(), marker));
            }
        }
    }

    /** The berths of every ship that takes freight now. */
    private static Collection<List<Stop>> takers(MinecraftServer server) {
        List<List<Stop>> out = new ArrayList<>();
        for (ShipRecord ship : ShipStore.get(server).ships()) {
            if (takes(ship)) {
                out.add(berths(server, ship));
            }
        }
        return out;
    }

    /** Whether {@code ship} takes strangers' goods: the server allows it, and her owner lets visitors aboard. */
    private static boolean takes(ShipRecord ship) {
        return NeroShipsConfig.colonyFreight() && ship.crew().publicBoarding();
    }

    /** The berths {@code ship} calls at, without those whose marker is known to be gone. */
    private static List<Stop> berths(MinecraftServer server, ShipRecord ship) {
        return ShipStore.get(server).voyage(ship.id()).berths().stream().filter(s -> !Voyages.gone(server, s)).toList();
    }

    private static void tell(int ship, Component body, boolean good) {
        ServerPlayer pilot = ShipPilots.pilotOf(ship).orElse(null);
        Component title = Component.translatable("neroships.freight.title");
        if (good) {
            ShipNotices.good(pilot, title, body);
        } else {
            ShipNotices.warn(pilot, title, body);
        }
    }

    private static FreightLedger ledger(MinecraftServer server) {
        return FreightStore.get(server).ledger();
    }

    private static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }
}
