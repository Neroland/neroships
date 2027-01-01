package za.co.neroland.neroships.server;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.entity.SeatEntity;
import za.co.neroland.neroships.menu.HelmMenu;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.motion.Flight;
import za.co.neroland.neroships.ship.pose.ShipPose;

import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/** Server lifecycle hooks, called from each loader's own server events. */
public final class ShipServer {

    private ShipServer() {
    }

    /**
     * On server start: finish a transfer the last session left open (completed or rolled back from its journal entry,
     * so one copy of every block remains), then make sure every afloat ship's plot is held loaded.
     */
    public static void onServerStarted(MinecraftServer server) {
        clearSession();
        ShipTransfer.recover(server);
        ShipTransfer.holdAfloatPlots(server);
        ServerShipBodies.refresh(server);
    }

    /**
     * Each server tick, after the world has ticked: the open transfer's next slices, pilots, weight and draft, then
     * motion (carrying what rides each ship), then the
     * ships entities collide with next tick, then the players asleep or seated aboard, then what each player is sent.
     */
    public static void onServerTick(MinecraftServer server) {
        ShipTransfer.tick(server);
        ShipPilots.tick(server);
        ShipCombat.tick(server);
        ShipBuoyancy.tick(server);
        Dangers.tick(server);
        Pirates.tick(server);
        ShipSailing.tick(server);
        ShipSailing.prune(ShipStore.get(server));
        ServerShipBodies.refresh(server);
        BedSleep.tick(server);
        SeatsAboard.tick();
        ShipTracking.tick(server);
        HelmMenu.tick(server);
        Berths.tick(server);
        Ferries.tick(server);
        CargoHoists.tick(server);
        ShipFreight.tick(server);
        LaunchPreviews.tick(server);
        StarTravel.tick(server);
    }

    /** When the server stops: write every moving ship's pose and water, then forget all session memory. */
    public static void onServerStopping(MinecraftServer server) {
        ShipSailing.settleAll(server);
        ShipBuoyancy.saveAll(server);
        clearSession();
    }

    /**
     * Moors a ship at its live pose: its motion is settled into its record first, then {@link ShipTransfer#moor}. What
     * rode the ship (players aside, whose clients place them) is carried to the moored pose, snapped to the grid and the
     * nearest quarter turn like the blocks, once the mooring has finished (a large ship moors over several ticks).
     */
    public static ShipTransfer.Result moor(MinecraftServer server, int shipId) {
        return moor(server, shipId, null);
    }

    /** {@link #moor(MinecraftServer, int)}, telling {@code onDone} the final outcome once, whenever it comes. */
    public static ShipTransfer.Result moor(MinecraftServer server, int shipId,
            Consumer<ShipTransfer.Result> onDone) {
        String held = ShipStore.get(server).phase(shipId) == Flight.Phase.AIRBORNE ? "neroships.moor.airborne"
                : ShipCombat.fighting(server, shipId) ? "neroships.moor.fighting" : null;
        if (held != null) {
            ShipTransfer.Result refused = ShipTransfer.Result.fail(held);
            if (onDone != null) {
                onDone.accept(refused);
            }
            return refused;
        }
        ShipSailing.settle(server, shipId);
        ShipRecord ship = ShipStore.get(server).ship(shipId).filter(r -> r.state() == ShipLifecycle.AFLOAT)
                .orElse(null);
        ServerLevel level = ship == null ? null : ShipTransfer.levelOf(server, ship.dimension());
        ShipPose from = ship == null || level == null ? null : ShipSailing.presented(ship, level.getGameTime());
        if (from != null) {
            BedSleep.wakeAboard(level, ship);
            SeatsAboard.getOff(level, ship);
        }
        List<Entity> riders = from == null ? List.of() : ShipCarry.aboard(level, ship, from);
        List<SeatEntity> seats = from == null ? List.of() : ShipCarry.seats(level, ship, from);
        seats.forEach(SeatEntity::holdForMooring);
        return ShipTransfer.moor(server, shipId, ShipTransfer.StopAt.NONE, result -> {
            if (result.ok() && (!riders.isEmpty() || !seats.isEmpty())) {
                ShipPose rest = ship.pose();
                ShipPose moored = ShipPose.atCellCentre((int) Math.floor(rest.x()), (int) Math.floor(rest.y()),
                        (int) Math.floor(rest.z()), rest.nearestQuarterTurns());
                ShipCarry.move(riders, ship, from, moored);
                for (SeatEntity seat : seats) {
                    if (seat.isAlive() && seat.seatPos() != null) {
                        seat.setDown(ShipCarry.worldCell(ship, moored, seat.seatPos()));
                    }
                }
            } else if (!result.ok()) {
                seats.forEach(SeatEntity::release);
            }
            if (onDone != null) {
                onDone.accept(result);
            }
        });
    }

    private static void clearSession() {
        ShipTransfer.clearSession();
        ShipBuoyancy.clear();
        ShipBodies.clearSide(false);
        ShipPilots.clear();
        ShipSailing.clear();
        ShipTracking.clear();
        LaunchPreviews.clear();
        Berths.clear();
        Ferries.clear();
        CargoHoists.clear();
        StarTravel.clear();
        ShipCombat.clear();
        Guns.clear();
        Grapples.clear();
        Pirates.clear();
        SeaMonsters.clear();
        Dangers.clear();
        SeatsAboard.clear();
    }
}
