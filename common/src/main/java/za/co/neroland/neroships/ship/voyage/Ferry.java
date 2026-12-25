package za.co.neroland.neroships.ship.voyage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import za.co.neroland.neroships.ship.crew.ShipCrew;

/**
 * Whether a ship carries passengers along its route, and what a trip to the next stop costs in whole credits. Holds no
 * player. Immutable and pure.
 */
public record Ferry(boolean open, int fare) {

    /** The highest fare a server can allow. */
    public static final int FARE_CAP = 1_000_000;
    public static final Ferry CLOSED = new Ferry(false, 0);

    public static final Codec<Ferry> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.optionalFieldOf("open", false).forGetter(Ferry::open),
            Codec.INT.optionalFieldOf("fare", 0).forGetter(Ferry::fare))
            .apply(i, Ferry::new));

    /** What a ship still needs before it can run as a ferry. */
    public enum Need { NOTHING, OWNER, VISITORS, ROUTE }

    public Ferry {
        fare = Math.max(0, Math.min(fare, FARE_CAP));
    }

    public Ferry withOpen(boolean next) {
        return new Ferry(next, fare);
    }

    public Ferry withFare(int next, int max) {
        return new Ferry(open, Math.min(next, max));
    }

    /** What a trip costs now: the fare up to the server's {@code max}, and nothing where no credits exist. */
    public int price(int max, boolean currency) {
        return currency ? Math.max(0, Math.min(fare, max)) : 0;
    }

    /** What a ship with {@code crew} and {@code voyage} lacks: an owner to be paid, open boarding, two berths to sail between. */
    public static Need need(ShipCrew crew, Voyage voyage) {
        if (!crew.owned()) {
            return Need.OWNER;
        }
        if (!crew.publicBoarding()) {
            return Need.VISITORS;
        }
        return voyage.stops().size() < 2 ? Need.ROUTE : Need.NOTHING;
    }

    /** Whether passengers are carried now. */
    public boolean runs(ShipCrew crew, Voyage voyage) {
        return open && need(crew, voyage) == Need.NOTHING;
    }
}
