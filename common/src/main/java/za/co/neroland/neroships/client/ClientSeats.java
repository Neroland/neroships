package za.co.neroland.neroships.client;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

import za.co.neroland.neroships.deck.SeatCarry;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.network.ShipPayloads;

/**
 * Other mods' seats aboard the tracked ships, as this client shows them: kept at their place on the ship as she moves,
 * their riders with them, between the server's (infrequent) position updates. Memory only.
 */
final class ClientSeats {

    /** A seat left behind is not reported, so the oldest go once there are this many. */
    private static final int MOST = 256;
    private static final Map<Integer, ShipPayloads.SeatAboard> SEATS = new LinkedHashMap<>();

    private ClientSeats() {
    }

    static void add(ShipPayloads.SeatAboard p) {
        SEATS.put(p.entityId(), p);
        if (SEATS.size() > MOST) {
            SEATS.remove(SEATS.keySet().iterator().next());
        }
    }

    /** At the end of the client tick, once the ships stand where this tick put them. */
    static void tick(ClientLevel level) {
        Iterator<ShipPayloads.SeatAboard> it = SEATS.values().iterator();
        while (it.hasNext()) {
            ShipPayloads.SeatAboard seat = it.next();
            if (ClientShips.ship(seat.shipId()) == null) {
                it.remove(); // the server tells of the seat afresh when it sends the ship again
                continue;
            }
            Entity vehicle = level.getEntity(seat.entityId());
            if (vehicle == null || !vehicle.isVehicle()) {
                continue;
            }
            for (ShipBodies.Body body : ShipBodies.bodies(level)) {
                if (body.shipId() == seat.shipId()) {
                    SeatCarry.place(vehicle, body, seat.plot());
                    vehicle.getPassengers().forEach(vehicle::positionRider);
                    break;
                }
            }
        }
    }

    static void clear() {
        SEATS.clear();
    }
}
