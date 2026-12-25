package za.co.neroland.neroships.map;

import java.util.Collection;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.MinecraftServer;

import za.co.neroland.neroships.fleet.BerthView;
import za.co.neroland.neroships.fleet.FleetView;
import za.co.neroland.neroships.ship.voyage.Voyage;

/**
 * Where the map layers read ships and berths from: the live server ({@link ServerMapSource}) or a seeded
 * fake in tests. A source returns everything, whoever owns it; {@link NeroShipsMapLayers} does all the scoping.
 */
public interface NeroShipsMapSource {

    /** Every afloat ship on {@code server} (null in tests). */
    Collection<FleetView> ships(@Nullable MinecraftServer server);

    /** Ship {@code ship}'s home berth and route. */
    default Voyage voyage(@Nullable MinecraftServer server, int ship) {
        return Voyage.EMPTY;
    }

    /** Every Berth Marker standing in a loaded chunk of {@code dimension}. */
    default Collection<BerthView> berths(@Nullable MinecraftServer server, String dimension) {
        return List.of();
    }
}
