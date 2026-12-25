package za.co.neroland.neroships.ship.voyage;

import com.mojang.serialization.Codec;

/** What the Cargo Hoists at a stop do with a ship's holds when she docks there. Pure. */
public enum CargoOrder {
    /** Leave the holds alone. */
    NONE("none"),
    /** Bring goods from the pier aboard. */
    LOAD("load"),
    /** Put the holds' goods ashore. */
    UNLOAD("unload");

    /** By name; a name this version does not know reads as {@link #NONE}. */
    public static final Codec<CargoOrder> CODEC = Codec.STRING.xmap(CargoOrder::byId, CargoOrder::id);

    private final String id;

    CargoOrder(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    /** The next order, as the helm screen's button steps through them. */
    public CargoOrder next() {
        return byIndex((ordinal() + 1) % values().length);
    }

    public static CargoOrder byIndex(int index) {
        return index >= 0 && index < values().length ? values()[index] : NONE;
    }

    private static CargoOrder byId(String id) {
        for (CargoOrder o : values()) {
            if (o.id.equals(id)) {
                return o;
            }
        }
        return NONE;
    }
}
