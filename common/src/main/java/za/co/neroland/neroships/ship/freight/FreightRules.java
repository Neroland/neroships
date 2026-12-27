package za.co.neroland.neroships.ship.freight;

import java.util.Collection;

import net.minecraft.core.BlockPos;

import za.co.neroland.nerolandcore.freight.FreightPlace;
import za.co.neroland.neroships.ship.voyage.Stop;

/** Which ship can carry which freight, read from the berths she calls at. Holds nothing and names no player. Pure. */
public final class FreightRules {

    /** The most stacks in one shipment: a chest of goods. */
    public static final int MAX_STACKS = 27;
    /** How long goods wait on the pier with no ship that could take them before they go back: five minutes. */
    public static final long UNSERVED_TICKS = 6_000L;
    /** How long goods stay aboard a ship that never brings them in before they go back: seven Minecraft days. */
    public static final long ABOARD_TICKS = 168_000L;

    private static final String CARRIER = "ship/";
    private static final int NO_SHIP = 0;

    private FreightRules() {
    }

    /** Whether {@code berth}'s marker stands inside {@code place}. */
    public static boolean in(FreightPlace place, Stop berth) {
        return place.dimension().identifier().toString().equals(berth.dimension())
                && place.contains(place.dimension(),
                        new BlockPos(berth.marker().x(), berth.marker().y(), berth.marker().z()));
    }

    /** Whether a ship that calls at {@code berths} calls somewhere inside {@code place}. */
    public static boolean calls(Collection<Stop> berths, FreightPlace place) {
        return berths.stream().anyMatch(b -> in(place, b));
    }

    /** Whether a ship that calls at {@code berths} can carry goods from one place to the other. */
    public static boolean serves(Collection<Stop> berths, FreightPlace from, FreightPlace to) {
        return !from.overlaps(to) && calls(berths, from) && calls(berths, to);
    }

    /** The carrier note of ship {@code id}: her record's number, never a person. */
    public static String carrier(int id) {
        return CARRIER + id;
    }

    /** The ship a carrier note names, or 0 (no ship has that number) when it names none. */
    public static int ship(String carrier) {
        if (!carrier.startsWith(CARRIER)) {
            return NO_SHIP;
        }
        try {
            return Integer.parseInt(carrier.substring(CARRIER.length()));
        } catch (NumberFormatException e) {
            return NO_SHIP;
        }
    }
}
