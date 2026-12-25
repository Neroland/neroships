package za.co.neroland.neroships.ship.voyage;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;

/**
 * The ferry tickets taken since the server started. A ticket is a passenger's own agreement to pay a price on reaching
 * one stop: asking once shows the price, asking again within {@link #CONFIRM_TICKS} takes the ticket at that price. It
 * is used up when the ship reaches the stop, before anything is paid, so no trip is ever paid for twice. Memory only:
 * never saved, sent to another player or logged. Pure.
 */
public final class TicketBook {

    /** Ticks a shown price can be accepted. */
    public static final long CONFIRM_TICKS = 200;

    /** A trip on ship {@code ship} to {@code to} for {@code price} credits, paid to {@code payee}. */
    public record Ticket(int ship, Stop to, int price, UUID payee) {

        boolean sameTrip(Ticket other) {
            return ship == other.ship && to.sameBerth(other.to) && payee.equals(other.payee);
        }
    }

    /** What came of asking for a ticket. */
    public enum Answer { PRICE_SHOWN, TAKEN, HELD }

    private record Offer(Ticket ticket, long until) {
    }

    private final Map<UUID, Offer> offers = new HashMap<>();
    private final Map<UUID, Ticket> tickets = new HashMap<>();

    /** Whether {@code player} was shown exactly {@code trip} and may accept it now. */
    public boolean offered(UUID player, Ticket trip, long now) {
        Offer o = offers.get(player);
        return o != null && now <= o.until && now >= o.until - CONFIRM_TICKS && o.ticket.sameTrip(trip)
                && o.ticket.price() == trip.price();
    }

    /** {@code player} asks for {@code trip}. A new ticket replaces one for another trip. */
    public Answer ask(UUID player, Ticket trip, long now) {
        Ticket held = tickets.get(player);
        if (held != null && held.sameTrip(trip)) {
            return Answer.HELD;
        }
        if (offered(player, trip, now)) {
            offers.remove(player);
            tickets.put(player, trip);
            return Answer.TAKEN;
        }
        offers.put(player, new Offer(trip, now + CONFIRM_TICKS));
        return Answer.PRICE_SHOWN;
    }

    public Ticket held(UUID player) {
        return tickets.get(player);
    }

    /** Tickets held for ship {@code ship}. */
    public int count(int ship) {
        return (int) tickets.values().stream().filter(t -> t.ship() == ship).count();
    }

    /** Takes out and returns every ticket for ship {@code ship} to {@code berth}: she has arrived. */
    public Map<UUID, Ticket> arrived(int ship, Stop berth) {
        return drop((player, t) -> t.ship() == ship && t.to().sameBerth(berth));
    }

    /** Takes out and returns every ticket {@code test} picks. */
    public Map<UUID, Ticket> drop(BiPredicate<UUID, Ticket> test) {
        Map<UUID, Ticket> out = new HashMap<>();
        tickets.forEach((player, t) -> {
            if (test.test(player, t)) {
                out.put(player, t);
            }
        });
        out.keySet().forEach(tickets::remove);
        return out;
    }

    /** Forgets {@code player}: their own ticket and offer, and every one that would pay them. */
    public void forget(UUID player) {
        offers.entrySet().removeIf(e -> e.getKey().equals(player) || e.getValue().ticket.payee().equals(player));
        tickets.entrySet().removeIf(e -> e.getKey().equals(player) || e.getValue().payee().equals(player));
    }

    public boolean mentions(UUID player) {
        return offers.containsKey(player) || tickets.containsKey(player)
                || offers.values().stream().anyMatch(o -> o.ticket.payee().equals(player))
                || tickets.values().stream().anyMatch(t -> t.payee().equals(player));
    }

    public void prune(long now) {
        offers.values().removeIf(o -> now > o.until || now < o.until - CONFIRM_TICKS);
    }

    public void clear() {
        offers.clear();
        tickets.clear();
    }
}
