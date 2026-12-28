package za.co.neroland.neroships.fleet;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.neroships.server.ShipBuoyancy;
import za.co.neroland.neroships.server.ShipCombat;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.combat.SeaLife;
import za.co.neroland.neroships.ship.motion.Compass;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.ShipStore;

/**
 * Builds {@link FleetView}s from the ship store and the session state (live poses, buoyancy, pilots), and holds the
 * running server for the link module, whose requests carry only a player id. Server thread only; nothing stored.
 */
public final class ServerFleet {

    private static volatile @Nullable MinecraftServer server;

    private ServerFleet() {
    }

    /** The running server, or {@code null} between servers. */
    public static @Nullable MinecraftServer server() {
        return server;
    }

    /** A server started: remember it and rotate the ship handles. */
    public static void started(MinecraftServer started) {
        server = started;
        ShipHandles.rotate();
    }

    /** The server is stopping: forget it (only if it is the one remembered). */
    public static void stopping(MinecraftServer stopping) {
        if (server == stopping) {
            server = null;
        }
    }

    /** Every afloat ship (and every ship mid-transfer) on {@code srv}, in id order. */
    public static List<FleetView> views(@Nullable MinecraftServer srv) {
        if (srv == null) {
            return List.of();
        }
        List<FleetView> out = new ArrayList<>();
        for (ShipRecord ship : ShipStore.get(srv).snapshot()) {
            out.add(view(srv, ship));
        }
        out.sort((a, b) -> Integer.compare(a.id(), b.id()));
        return out;
    }

    /** One ship's view. */
    public static FleetView view(MinecraftServer srv, ShipRecord ship) {
        ShipPose pose = ShipSailing.pose(ship);
        double speed = ShipSailing.speed(ship.id());
        FleetState state;
        if (ship.state() != ShipLifecycle.AFLOAT) {
            state = FleetState.IN_TRANSFER;
        } else if (ship.anchored()) {
            state = FleetState.ANCHORED;
        } else if (Math.abs(speed) > 1.0e-4) {
            state = FleetState.SAILING;
        } else {
            state = FleetState.AT_REST;
        }
        ShipBuoyancy.State b = ShipBuoyancy.known(ship.id());
        int blocks = -1;
        double tonnes = Double.NaN;
        double draft = Double.NaN;
        boolean overloaded = false;
        boolean flooding = false;
        boolean sinking = false;
        if (b != null) {
            try {
                blocks = b.blocks();
                tonnes = b.tonnes();
                draft = b.shownDraft();
                overloaded = b.overloaded();
                flooding = b.flooding();
                sinking = b.sinking();
            } catch (RuntimeException e) {
                // Not counted yet (no floating solution): shown as unknown.
                blocks = -1;
                tonnes = Double.NaN;
                draft = Double.NaN;
                overloaded = false;
                flooding = false;
                sinking = false;
            }
        }
        SeaLife sea = ShipStore.get(srv).sea(ship.id());
        FleetView.Trouble trouble = new FleetView.Trouble(sea.damage().holes(), flooding, sinking, sea.peaceful(),
                ShipCombat.fighting(srv, ship.id()));
        UUID pilot = ShipPilots.pilotOf(ship.id()).map(ServerPlayer::getUUID).orElse(null);
        return new FleetView(ship.id(), ship.dimension(), (int) Math.floor(pose.x()), (int) Math.floor(pose.y()),
                (int) Math.floor(pose.z()), Compass.bearing(ship.bow(), pose.yaw()), state, speed, ship.size().x(),
                ship.size().y(), ship.size().z(), blocks, tonnes, draft, overloaded, ship.name(), ship.crew(), pilot,
                trouble);
    }
}
