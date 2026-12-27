package za.co.neroland.neroships.ship.storage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import za.co.neroland.nerolandcore.data.SavedDataCompat;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;
import za.co.neroland.nerolandcore.freight.FreightHold;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.ship.freight.FreightLedger;

/**
 * The colony freight in ships' care: goods, the two places, times and the number of the ship that has them. World data
 * only, no player. A file of its own, so that an item that can't be read never costs a ship her record. Kept on the
 * overworld and read through Neroland Core's {@link SavedDataRecovery}. Server thread only.
 */
public final class FreightStore extends SavedData {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, "freight");

    public static final Codec<FreightStore> CODEC = RecordCodecBuilder.create(i -> i.group(
            FreightHold.CODEC.fieldOf("hold").forGetter(s -> s.ledger.hold()))
            .apply(i, FreightStore::new));

    private final FreightLedger ledger;

    public FreightStore() {
        this(new FreightHold());
    }

    private FreightStore(FreightHold hold) {
        this.ledger = new FreightLedger(hold);
        hold.onChange(this::setDirty);
    }

    public FreightLedger ledger() {
        return ledger;
    }

    public static FreightStore get(MinecraftServer server) {
        return SavedDataRecovery.get(server.overworld(), Types.TYPE, FreightStore::new, ID.toString());
    }

    /** Nested so plain-JVM tests never build it. */
    private static final class Types {
        static final SavedDataType<FreightStore> TYPE = SavedDataCompat.type(ID, FreightStore::new, CODEC);
    }
}
