package za.co.neroland.neroships.map;

import java.util.Collection;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.neroships.fleet.BerthView;
import za.co.neroland.neroships.fleet.FleetView;
import za.co.neroland.neroships.fleet.ServerFleet;
import za.co.neroland.neroships.server.Berths;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;
import za.co.neroland.neroships.ship.voyage.Voyage;

/** The live source: the ship store and the session state, read on the server thread at query time. */
public final class ServerMapSource implements NeroShipsMapSource {

    @Override
    public Collection<FleetView> ships(@Nullable MinecraftServer server) {
        return ServerFleet.views(server);
    }

    @Override
    public Voyage voyage(@Nullable MinecraftServer server, int ship) {
        return server == null ? Voyage.EMPTY : ShipStore.get(server).voyage(ship);
    }

    @Override
    public Collection<BerthView> berths(@Nullable MinecraftServer server, String dimension) {
        ServerLevel level = server == null ? null : ShipTransfer.levelOf(server, dimension);
        return level == null ? List.of() : Berths.views(level);
    }
}
