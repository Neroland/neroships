package za.co.neroland.neroships.map;

import java.util.Collection;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.MinecraftServer;

import za.co.neroland.neroships.fleet.FleetView;
import za.co.neroland.neroships.fleet.ServerFleet;

/** The live source: the ship store and the session state, read on the server thread at query time. */
public final class ServerMapSource implements NeroShipsMapSource {

    @Override
    public Collection<FleetView> ships(@Nullable MinecraftServer server) {
        return ServerFleet.views(server);
    }
}
