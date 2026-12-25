package za.co.neroland.neroships.ship.voyage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.voyage.TicketBook.Answer;
import za.co.neroland.neroships.ship.voyage.TicketBook.Ticket;

class TicketBookTest {

    private static final UUID OWNER = new UUID(2, 1);
    private static final UUID ANNA = new UUID(2, 2);
    private static final UUID BEN = new UUID(2, 3);
    private static final Stop NORTH = new Stop("minecraft:overworld", new Cell(0, 63, 0), "North");
    private static final Stop SOUTH = new Stop("minecraft:overworld", new Cell(0, 63, 900), "South");

    private static Ticket trip(int ship, Stop to, int price) {
        return new Ticket(ship, to, price, OWNER);
    }

    private static TicketBook bookWith(UUID player, Ticket t) {
        TicketBook book = new TicketBook();
        book.ask(player, t, 0);
        book.ask(player, t, 1);
        return book;
    }

    @Test
    void aTicketTakesTwoAsks() {
        TicketBook book = new TicketBook();
        assertEquals(Answer.PRICE_SHOWN, book.ask(ANNA, trip(1, NORTH, 25), 100));
        assertNull(book.held(ANNA));
        assertEquals(Answer.TAKEN, book.ask(ANNA, trip(1, NORTH, 25), 150));
        assertEquals(Answer.HELD, book.ask(ANNA, trip(1, NORTH, 25), 160));
        assertEquals(1, book.count(1));
        assertEquals(0, book.count(2));
    }

    @Test
    void aChangedPriceTripOrALateAnswerAsksAgain() {
        TicketBook book = new TicketBook();
        book.ask(ANNA, trip(1, NORTH, 25), 0);
        assertEquals(Answer.PRICE_SHOWN, book.ask(ANNA, trip(1, NORTH, 900), 10), "a raised fare is shown first");
        assertEquals(Answer.PRICE_SHOWN, book.ask(ANNA, trip(1, SOUTH, 900), 20));
        assertEquals(Answer.PRICE_SHOWN,
                book.ask(ANNA, trip(1, SOUTH, 900), 21 + TicketBook.CONFIRM_TICKS), "too late");
        assertNull(book.held(ANNA));
    }

    @Test
    void aTicketKeepsItsPriceWhenTheFareRises() {
        TicketBook book = bookWith(ANNA, trip(1, NORTH, 25));
        assertEquals(Answer.HELD, book.ask(ANNA, trip(1, NORTH, 900), 5));
        assertEquals(25, book.held(ANNA).price());
    }

    @Test
    void arrivingUsesUpTheTicketsToThatStopOnly() {
        TicketBook book = bookWith(ANNA, trip(1, NORTH, 25));
        book.ask(BEN, trip(1, SOUTH, 40), 0);
        book.ask(BEN, trip(1, SOUTH, 40), 1);
        assertTrue(book.arrived(2, NORTH).isEmpty(), "another ship");
        assertEquals(Set.of(ANNA), book.arrived(1, NORTH).keySet());
        assertTrue(book.arrived(1, NORTH).isEmpty(), "never twice");
        assertEquals(40, book.held(BEN).price());
    }

    @Test
    void forgettingAPlayerDropsWhatTheyHoldAndWhatTheyWouldBePaid() {
        TicketBook book = bookWith(ANNA, trip(1, NORTH, 25));
        book.ask(BEN, trip(1, NORTH, 25), 0);
        assertTrue(book.mentions(OWNER) && book.mentions(ANNA) && book.mentions(BEN));
        book.forget(ANNA);
        assertFalse(book.mentions(ANNA));
        assertTrue(book.mentions(OWNER), "Ben's offer still names the owner");
        book.forget(OWNER);
        assertFalse(book.mentions(OWNER) || book.mentions(BEN));
    }

    @Test
    void oldOffersArePruned() {
        TicketBook book = new TicketBook();
        book.ask(ANNA, trip(1, NORTH, 25), 0);
        book.prune(TicketBook.CONFIRM_TICKS);
        assertTrue(book.mentions(ANNA));
        book.prune(TicketBook.CONFIRM_TICKS + 1);
        assertFalse(book.mentions(ANNA));
    }
}
