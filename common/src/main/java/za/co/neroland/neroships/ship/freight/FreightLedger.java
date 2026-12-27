package za.co.neroland.neroships.ship.freight;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.IntFunction;

import za.co.neroland.nerolandcore.freight.FreightHold;
import za.co.neroland.nerolandcore.freight.FreightState;
import za.co.neroland.nerolandcore.freight.FreightStatus;
import za.co.neroland.neroships.ship.voyage.Stop;

/**
 * What happens to freight as ships come and go: goods wait at their pier, board the next ship that docks there and
 * also calls at their destination, and arrive when she docks there. Goods no ship can bring in go back to their
 * sender. The goods themselves are in Core's {@link FreightHold}, which hands each shipment out exactly once.
 * Needs no server.
 */
public final class FreightLedger {

    /** What one call at a berth did, in shipments. */
    public record Handled(int delivered, int taken) {
        public boolean nothing() {
            return delivered == 0 && taken == 0;
        }
    }

    private final FreightHold hold;
    /** Since when a waiting shipment has had no ship that could take it. Not saved: the wait starts again. */
    private final Map<Long, Long> unserved = new HashMap<>();

    public FreightLedger(FreightHold hold) {
        this.hold = hold;
    }

    public FreightHold hold() {
        return hold;
    }

    /** Shipments aboard ship {@code id}. */
    public int aboard(int id) {
        String carrier = FreightRules.carrier(id);
        return (int) hold.shipments().stream()
                .filter(s -> s.state() == FreightState.MOVING && s.carrier().equals(carrier)).count();
    }

    /** Whether any shipment waits for a ship or is aboard one. */
    public boolean busy() {
        return hold.shipments().stream().anyMatch(s -> !s.state().collectable());
    }

    /**
     * Ship {@code id} lies at {@code berth}. Her freight for the place it is in goes ashore first; then waiting goods
     * come aboard, oldest first, for the places she calls at ({@code berths}; empty for a ship that takes none),
     * until she carries {@code room} shipments.
     */
    public Handled call(int id, Stop berth, Collection<Stop> berths, int room, long now) {
        String carrier = FreightRules.carrier(id);
        int delivered = 0;
        for (FreightHold.Shipment s : hold.shipments()) {
            if (s.state() == FreightState.MOVING && s.carrier().equals(carrier) && FreightRules.in(s.to(), berth)
                    && hold.arrive(s.number())) {
                delivered++;
            }
        }
        int aboard = aboard(id);
        int taken = 0;
        for (FreightHold.Shipment s : hold.shipments()) {
            if (aboard + taken >= room) {
                break;
            }
            if (s.state() == FreightState.WAITING && FreightRules.in(s.from(), berth)
                    && FreightRules.calls(berths, s.to())
                    && hold.depart(s.number(), now, FreightStatus.NO_TIME, carrier)) {
                unserved.remove(s.number());
                taken++;
            }
        }
        return new Handled(delivered, taken);
    }

    /**
     * Sends back what can't be delivered any more: goods aboard a ship that is gone, no longer calls at their
     * destination or has had them for {@link FreightRules#ABOARD_TICKS}, and goods that have waited
     * {@link FreightRules#UNSERVED_TICKS} with no ship to take them.
     *
     * @param routes the berths the ship with a number calls at; empty when she has none or is gone
     * @param takers the berths of each ship that takes freight now
     * @return shipments taken off each ship, by her number
     */
    public Map<Integer, Integer> sweep(IntFunction<List<Stop>> routes, Collection<List<Stop>> takers, long now) {
        Map<Integer, Integer> back = new TreeMap<>();
        List<Long> waiting = new ArrayList<>();
        for (FreightHold.Shipment s : hold.shipments()) {
            if (s.state() == FreightState.MOVING) {
                int ship = FreightRules.ship(s.carrier());
                boolean late = now - s.departed() >= FreightRules.ABOARD_TICKS;
                if ((late || !FreightRules.calls(routes.apply(ship), s.to())) && hold.turnBack(s.number())) {
                    back.merge(ship, 1, Integer::sum);
                }
            } else if (s.state() == FreightState.WAITING
                    && takers.stream().noneMatch(b -> FreightRules.serves(b, s.from(), s.to()))) {
                if (now - unserved.computeIfAbsent(s.number(), k -> now) >= FreightRules.UNSERVED_TICKS) {
                    hold.recall(s.number());
                } else {
                    waiting.add(s.number());
                }
            }
        }
        unserved.keySet().retainAll(waiting);
        return back;
    }
}
