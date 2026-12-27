package za.co.neroland.neroships.server;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.neroships.network.ShipNetwork;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.motion.Steering;
import za.co.neroland.neroships.ship.storage.ShipStore;

/**
 * Who pilots which ship, and the keys they hold. Session memory only: nothing here is saved, exported or logged, and it
 * is cleared when the server stops. One pilot per ship and one ship per pilot. A pilot is released by the sneak key,
 * the helm (using it again, or the helm screen), {@code /neroships pilot release}, by logging out, dying or changing
 * dimension, when they may no longer pilot the ship ({@link ShipAccess#mayPilot}, checked once a second), and when the
 * ship moors. A ship left without a pilot brakes and drops anchor ({@link ShipSailing}).
 */
public final class ShipPilots {

    /** At most this many input payloads per pilot per second are read; the rest are dropped. */
    public static final int INPUTS_PER_SECOND = 20;

    private static final class Session {
        final ServerPlayer player;
        final int shipId;
        int flags;
        boolean firing;
        long windowStart;
        int inWindow;

        Session(ServerPlayer player, int shipId) {
            this.player = player;
            this.shipId = shipId;
        }
    }

    private static final Map<UUID, Session> BY_PLAYER = new HashMap<>();
    private static final Map<Integer, UUID> BY_SHIP = new HashMap<>();

    private ShipPilots() {
    }

    /** Makes {@code player} the pilot of {@code ship}, replacing whoever piloted it and whatever they piloted. */
    public static void take(ServerPlayer player, ShipRecord ship) {
        release(player);
        UUID previous = BY_SHIP.get(ship.id());
        if (previous != null) {
            Session old = BY_PLAYER.remove(previous);
            BY_SHIP.remove(ship.id());
            if (old != null) {
                ShipNetwork.send(old.player, new ShipPayloads.PilotState(0));
            }
        }
        BY_PLAYER.put(player.getUUID(), new Session(player, ship.id()));
        BY_SHIP.put(ship.id(), player.getUUID());
        ShipNetwork.send(player, new ShipPayloads.PilotState(ship.id()));
    }

    /** Releases {@code player}'s ship, if any; true when they were piloting. */
    public static boolean release(ServerPlayer player) {
        Session s = BY_PLAYER.remove(player.getUUID());
        if (s == null) {
            return false;
        }
        BY_SHIP.remove(s.shipId);
        ShipNetwork.send(player, new ShipPayloads.PilotState(0));
        return true;
    }

    /** The ship {@code player} pilots. */
    public static Optional<Integer> shipOf(ServerPlayer player) {
        Session s = BY_PLAYER.get(player.getUUID());
        return s == null || s.player != player ? Optional.empty() : Optional.of(s.shipId);
    }

    /** Whether anyone pilots ship {@code shipId}. */
    public static boolean piloted(int shipId) {
        return BY_SHIP.containsKey(shipId);
    }

    /** The keys held for ship {@code shipId}; 0 when nobody pilots it. */
    public static int flagsFor(int shipId) {
        UUID who = BY_SHIP.get(shipId);
        Session s = who == null ? null : BY_PLAYER.get(who);
        return s == null ? 0 : s.flags;
    }

    /** The player piloting ship {@code shipId}, if any. */
    public static Optional<ServerPlayer> pilotOf(int shipId) {
        UUID who = BY_SHIP.get(shipId);
        Session s = who == null ? null : BY_PLAYER.get(who);
        return s == null ? Optional.empty() : Optional.of(s.player);
    }

    /**
     * Serverbound {@link ShipPayloads.PilotInput}: read only from the pilot themself, rate-limited. The release flag
     * (the sneak key) leaves the wheel.
     */
    public static void input(ShipPayloads.PilotInput payload, ServerPlayer sender) {
        Session s = BY_PLAYER.get(sender.getUUID());
        if (s == null || s.player != sender) {
            return;
        }
        if ((payload.flags() & Steering.RELEASE) != 0) {
            if (release(sender)) {
                ShipNotices.info(sender, Component.translatable("neroships.notice.left_wheel"),
                        Component.translatable("neroships.notice.left_wheel.body"));
            }
            return;
        }
        long now = System.nanoTime();
        if (now - s.windowStart >= 1_000_000_000L) {
            s.windowStart = now;
            s.inWindow = 0;
        }
        if (++s.inWindow > INPUTS_PER_SECOND) {
            return;
        }
        boolean fire = (payload.flags() & Steering.FIRE) != 0;
        if (fire && !s.firing) {
            Guns.broadside(sender);
        }
        s.firing = fire;
        s.flags = payload.flags() & Steering.MASK;
    }

    /** Sets the held keys directly (server-side drives such as tests). Ignored unless {@code player} pilots. */
    public static void setFlags(ServerPlayer player, int flags) {
        Session s = BY_PLAYER.get(player.getUUID());
        if (s != null && s.player == player) {
            s.flags = flags & Steering.MASK;
        }
    }

    /**
     * Each server tick: releases pilots who logged out, died, changed dimension, or whose ship is no longer afloat, and
     * once a second those who may no longer pilot their ship.
     */
    static void tick(MinecraftServer server) {
        if (BY_PLAYER.isEmpty()) {
            return;
        }
        boolean recheck = server.getTickCount() % 20 == 0;
        ShipStore store = ShipStore.get(server);
        Iterator<Map.Entry<UUID, Session>> it = BY_PLAYER.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Session> e = it.next();
            Session s = e.getValue();
            ServerPlayer online = server.getPlayerList().getPlayer(e.getKey());
            Optional<ShipRecord> ship = store.ship(s.shipId).filter(r -> r.state() == ShipLifecycle.AFLOAT);
            boolean keep = online == s.player && !s.player.isRemoved() && !s.player.isDeadOrDying()
                    && ship.isPresent()
                    && s.player.level().dimension().identifier().toString().equals(ship.get().dimension());
            boolean allowed = !keep || !recheck || ShipAccess.mayPilot(s.player, ship.get());
            if (!keep || !allowed) {
                it.remove();
                BY_SHIP.remove(s.shipId);
                if (online != null) {
                    ShipNetwork.send(online, new ShipPayloads.PilotState(0));
                    if (!allowed) {
                        ShipNotices.refused(online, "neroships.refuse.pilot");
                    }
                }
            }
        }
    }

    /** Forgets everything (server stopping). */
    static void clear() {
        BY_PLAYER.clear();
        BY_SHIP.clear();
    }
}
