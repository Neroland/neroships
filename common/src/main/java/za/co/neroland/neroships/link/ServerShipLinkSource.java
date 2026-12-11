package za.co.neroland.neroships.link;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.neroships.fleet.FleetView;
import za.co.neroland.neroships.fleet.ServerFleet;
import za.co.neroland.neroships.server.ShipHelm;
import za.co.neroland.neroships.ship.ShipRecord;

/** The live link source: the running server's ships, players and the helm's anchor path. Server thread only. */
public final class ServerShipLinkSource implements ShipLinkSource {

    @Override
    public List<FleetView> ships() {
        return ServerFleet.views(ServerFleet.server());
    }

    @Override
    public boolean online(UUID player) {
        MinecraftServer server = ServerFleet.server();
        return server != null && server.getPlayerList().getPlayer(player) != null;
    }

    @Override
    public AnchorOutcome anchor(UUID player, int shipId) {
        MinecraftServer server = ServerFleet.server();
        if (server == null) {
            return AnchorOutcome.GONE;
        }
        ServerPlayer online = server.getPlayerList().getPlayer(player);
        if (online == null) {
            return AnchorOutcome.REFUSED;
        }
        Optional<ShipRecord> ship = ShipHelm.afloat(server, shipId);
        if (ship.isEmpty()) {
            return AnchorOutcome.GONE;
        }
        if (ship.get().anchored()) {
            return AnchorOutcome.ALREADY_ANCHORED;
        }
        return ShipHelm.anchor(online, ship.get()).ok() ? AnchorOutcome.ANCHORING : AnchorOutcome.REFUSED;
    }
}
