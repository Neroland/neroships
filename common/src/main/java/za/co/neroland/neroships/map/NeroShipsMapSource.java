package za.co.neroland.neroships.map;

import java.util.Collection;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.MinecraftServer;

import za.co.neroland.neroships.fleet.FleetView;

/**
 * Where the map layers read ships from: the live server ({@link ServerMapSource}) or a seeded fake in tests. A source
 * returns every afloat ship, whoever owns it; {@link NeroShipsMapLayers} does all the scoping.
 */
public interface NeroShipsMapSource {

    /** Every afloat ship on {@code server} (null in tests). */
    Collection<FleetView> ships(@Nullable MinecraftServer server);
}
