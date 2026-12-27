package za.co.neroland.neroships.data;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import com.google.gson.JsonElement;

import net.minecraft.server.MinecraftServer;

import za.co.neroland.nerolandcore.data.PlayerDataEraser;
import za.co.neroland.nerolandcore.data.PlayerDataErasure;
import za.co.neroland.nerolandcore.data.PlayerDataExport;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.server.Ferries;
import za.co.neroland.neroships.server.LaunchPreviews;
import za.co.neroland.neroships.server.Pirates;
import za.co.neroland.neroships.server.SeaMonsters;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.crew.CrewExport;
import za.co.neroland.neroships.ship.storage.ShipStore;

/**
 * NeroShips' player data, wired into Neroland Core's compliance seams (common init step 4): the eraser takes a player
 * off every ship's crew (ships they owned become unowned and claimable, and lose their name, route and ferry
 * service), forgets their ferry tickets, and then
 * refreshes the store's recovery backup, so the erasure reaches the last-known-good copy too; the exporter returns their own ships ({@link CrewExport}).
 * The ship store is the one player-keyed store. Nothing here logs a player.
 */
public final class ShipData {

    private static final AtomicBoolean REGISTERED = new AtomicBoolean();
    private static final PlayerDataEraser ERASER = ShipData::erase;
    /** Test hook: the store erasure and export use when there is no server. */
    private static volatile ShipStore detached;

    private ShipData() {
    }

    /** Registers the eraser and the exporter once. Common init step 4. */
    public static void init() {
        if (!REGISTERED.compareAndSet(false, true)) {
            return;
        }
        PlayerDataErasure.register(ERASER);
        PlayerDataExport.register(NeroShipsCommon.MOD_ID, ShipData::export);
    }

    /** The registered eraser. */
    public static PlayerDataEraser eraser() {
        return ERASER;
    }

    /** Test hook: erasure and export without a server read and write {@code store}. {@code null} detaches. */
    public static void useDetachedForTest(ShipStore store) {
        detached = store;
    }

    private static ShipStore store(MinecraftServer server) {
        return server == null ? detached : ShipStore.get(server);
    }

    /** Erases {@code player} from every crew, then refreshes the backup when anything changed. */
    static void erase(MinecraftServer server, UUID player) {
        if (player != null) {
            LaunchPreviews.forget(server, player);
            Ferries.forget(player);
            SeaMonsters.forget(player);
            Pirates.forget(player);
        }
        ShipStore store = store(server);
        if (store == null || player == null) {
            return;
        }
        int changed = store.erase(player);
        if (changed > 0 && server != null) {
            SavedDataRecovery.backupNow(server.overworld(), ShipStore.type(), store, ShipStore.ID.toString());
        }
    }

    /** {@code player}'s own ships, or {@code null} when no ship lists them. */
    public static JsonElement export(MinecraftServer server, UUID player) {
        ShipStore store = store(server);
        if (store == null || player == null) {
            return null;
        }
        List<ShipRecord> ships = store.shipsOf(player);
        return CrewExport.build(player, ships, store::voyage, store::ferry);
    }
}
