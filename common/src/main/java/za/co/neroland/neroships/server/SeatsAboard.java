package za.co.neroland.neroships.server;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import za.co.neroland.neroships.deck.SeatCarry;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.network.ShipNetwork;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.use.PlotSpace;

/**
 * Seats of other mods aboard. A chair usually seats a player on a small entity it makes at its own block, which aboard an
 * afloat ship is in the ship's plot, far from the ship. When somebody mounts an entity that stands in a plot
 * ({@link #mount}, from {@code EntityMixin}), that entity is taken to the matching place at the ship before the rider
 * is, and kept there as the ship moves, until nobody rides it. Clients that see the ship are told the seat's place in
 * the plot and do the same ({@code ClientSeats}).
 *
 * <p>NeroShips' own seats place themselves and never come here. Session memory only: nothing is saved or logged.
 */
public final class SeatsAboard {

    private static final class Seat {
        final BlockPos block;
        final Point3 plot;
        final Set<ServerPlayer> told = Collections.newSetFromMap(new IdentityHashMap<>());

        Seat(BlockPos block, Point3 plot) {
            this.block = block;
            this.plot = plot;
        }
    }

    private static final Map<Entity, Seat> SEATS = new IdentityHashMap<>();

    private SeatsAboard() {
    }

    /**
     * Somebody is about to ride {@code vehicle}: when it stands in an afloat ship's plot it is taken to the ship.
     * Returns false when that seat is taken, which the seat's own block cannot see: it looks for the sitter in the plot.
     */
    public static boolean mount(Entity vehicle) {
        if (!(vehicle.level() instanceof ServerLevel level) || SEATS.containsKey(vehicle)) {
            return true;
        }
        BlockPos block = vehicle.blockPosition();
        ShipBodies.Body body = ShipBodies.hullAt(level, block);
        if (body == null) {
            return true;
        }
        for (Map.Entry<Entity, Seat> e : SEATS.entrySet()) {
            if (e.getKey().level() == level && e.getValue().block.equals(block) && e.getKey().isVehicle()
                    && !e.getKey().isRemoved()) {
                return false;
            }
        }
        Seat seat = new Seat(block, new Point3(vehicle.getX(), vehicle.getY(), vehicle.getZ()));
        SEATS.put(vehicle, seat);
        SeatCarry.place(vehicle, body, seat.plot);
        return true;
    }

    /** Whether {@code entity} is a seat kept at its ship here. */
    static boolean holds(Entity entity) {
        return SEATS.containsKey(entity);
    }

    /** Each server tick, after the ships have moved: every seat to its place, and who sees the ship is told of it. */
    static void tick() {
        Iterator<Map.Entry<Entity, Seat>> it = SEATS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Entity, Seat> e = it.next();
            Entity vehicle = e.getKey();
            Seat seat = e.getValue();
            ShipBodies.Body body = vehicle.isRemoved() || !vehicle.isVehicle() ? null
                    : ShipBodies.hullAt(vehicle.level(), seat.block);
            if (body == null || !(vehicle.level() instanceof ServerLevel level)) {
                it.remove();
                continue;
            }
            SeatCarry.place(vehicle, body, seat.plot);
            vehicle.getPassengers().forEach(vehicle::positionRider);
            tell(level, vehicle, seat, body.shipId());
        }
    }

    private static void tell(ServerLevel level, Entity vehicle, Seat seat, int shipId) {
        seat.told.removeIf(p -> p.level() != level || p.hasDisconnected() || !ShipTracking.tracks(p, shipId));
        for (ServerPlayer player : level.players()) {
            if (!seat.told.contains(player) && ShipTracking.tracks(player, shipId)
                    && ShipNetwork.send(player, new ShipPayloads.SeatAboard(vehicle.getId(), shipId, seat.plot))) {
                seat.told.add(player);
            }
        }
    }

    /** Gets everybody off the seats of {@code ship}, onto her deck: she is about to moor or to leave for another place. */
    static void getOff(ServerLevel level, ShipRecord ship) {
        for (Map.Entry<Entity, Seat> e : List.copyOf(SEATS.entrySet())) {
            BlockPos at = e.getValue().block;
            if (e.getKey().level() == level
                    && PlotSpace.inHull(ship.plotOrigin(), ship.size(), at.getX(), at.getY(), at.getZ())) {
                e.getKey().ejectPassengers();
                SEATS.remove(e.getKey());
            }
        }
    }

    static void clear() {
        SEATS.clear();
    }
}
