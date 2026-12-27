package za.co.neroland.neroships.server;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.protection.ClaimChecks;
import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.deck.ShipBodies;
import za.co.neroland.neroships.fleet.BerthView;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.combat.CombatRules.Attacker;
import za.co.neroland.neroships.ship.combat.DangerRules;
import za.co.neroland.neroships.ship.combat.DangerRules.Danger;
import za.co.neroland.neroships.ship.combat.PirateKind;
import za.co.neroland.neroships.ship.motion.Flight;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;
import za.co.neroland.neroships.ship.voyage.Stop;

/**
 * Sends danger after ships that sail the open sea with somebody at the wheel. How far each has come toward the next one
 * is session memory and says nothing about a player. A warning comes ten seconds ahead.
 */
public final class Dangers {

    private static final int CHECK = 20;
    private static final int WARNING = 200;
    /** Ticks before a danger that found no room is tried again. */
    private static final int AGAIN = 300;
    private static final int TRIES = 4;

    private static final class Watch {
        private double count;
        private Danger due;
        private long at;
        private int tries;
    }

    private static final Map<Integer, Watch> WATCHED = new HashMap<>();

    private Dangers() {
    }

    static void clear() {
        WATCHED.clear();
    }

    static void tick(MinecraftServer server) {
        long now = server.getTickCount();
        if (now % CHECK != 0) {
            return;
        }
        ShipStore store = ShipStore.get(server);
        WATCHED.keySet().removeIf(id -> store.ship(id).isEmpty());
        for (ShipRecord ship : store.snapshot()) {
            if (ship.state() != ShipLifecycle.AFLOAT || !ShipPilots.piloted(ship.id())) {
                continue;
            }
            ServerLevel level = ShipTransfer.levelOf(server, ship.dimension());
            ShipBodies.Body body = level == null ? null : Guns.body(level, ship.id());
            ShipBuoyancy.State buoy = ShipBuoyancy.known(ship.id());
            if (body == null || buoy == null || Double.isNaN(ship.waterline()) || store.phase(ship.id()) != Flight.Phase.WATER
                    || !ShipCombat.mayDamage(level, ship, Attacker.MONSTER, 0)) {
                WATCHED.remove(ship.id());
                continue;
            }
            watch(server, store, level, ship, body, buoy, now);
        }
    }

    private static void watch(MinecraftServer server, ShipStore store, ServerLevel level, ShipRecord ship,
            ShipBodies.Body body, ShipBuoyancy.State buoy, long now) {
        Watch w = WATCHED.computeIfAbsent(ship.id(), k -> new Watch());
        Vec3 at = body.bounds().getCenter();
        boolean storm = level.isThundering();
        if (w.due != null) {
            if (now < w.at) {
                return;
            }
            if (ShipCombat.fighting(server, ship.id()) || !open(store, level, ship, at)) {
                // Safe in harbour, or busy enough: it is let off.
                w.due = null;
                w.count = 0.5;
            } else if (send(level, ship, buoy, w.due) || ++w.tries >= TRIES) {
                w.due = null;
                w.count = DangerRules.afresh(level.getRandom().nextDouble());
            } else {
                w.at = now + AGAIN;
            }
            return;
        }
        double way = ShipSailing.speed(ship.id()) * CHECK;
        if (way == 0 || !open(store, level, ship, at)) {
            return;
        }
        w.count += DangerRules.gain(way, level.getBiome(BlockPos.containing(at)).is(BiomeTags.IS_DEEP_OCEAN), night(level),
                storm, NeroShipsConfig.dangerRate());
        if (w.count >= 1) {
            w.due = DangerRules.choose(level.getRandom().nextDouble(), buoy.blocks(), storm, SeaMonsters.allowed(level),
                    Pirates.allowed(level));
            w.at = now + WARNING;
            w.tries = 0;
            if (w.due == null) {
                w.count = 0;
            } else {
                ShipBuoyancy.tellAboard(level, ship.id(), w.due == Danger.PIRATES ? "neroships.notice.danger_sail"
                        : "neroships.notice.danger_deep");
            }
        }
    }

    private static boolean night(ServerLevel level) {
        return level.isDarkOutside();
    }

    /** Sends {@code danger} after {@code ship}; false when there is no room for it now. */
    public static boolean send(ServerLevel level, ShipRecord ship, ShipBuoyancy.State buoy, Danger danger) {
        ServerPlayer pilot = ShipPilots.pilotOf(ship.id()).orElse(null);
        return switch (danger) {
            case RAZORFINS -> SeaMonsters.send(level, SeaMonsters.Kind.RAZORFIN, ship, pilot);
            case GRASPER -> SeaMonsters.send(level, SeaMonsters.Kind.GRASPER, ship, pilot);
            case TIDEWYRM -> SeaMonsters.send(level, SeaMonsters.Kind.TIDEWYRM, ship, pilot);
            case PIRATES -> Pirates.send(level, PirateKind.against(buoy.blocks(), buoy.guns().size(),
                    level.getRandom().nextDouble()), ship);
        };
    }

    /** Sends {@code danger} after the ship {@code player} is aboard; false for none, or when it can't come. */
    public static boolean sendTo(ServerPlayer player, Danger danger) {
        ServerLevel level = (ServerLevel) player.level();
        for (ShipBodies.Body body : ShipBodies.bodies(level)) {
            ShipBuoyancy.State buoy = ShipBuoyancy.known(body.shipId());
            ShipRecord ship = ShipStore.get(level.getServer()).ship(body.shipId()).orElse(null);
            if (buoy != null && ship != null && ShipBuoyancy.aboard(level, body.shipId()).contains(player)) {
                return send(level, ship, buoy, danger);
            }
        }
        return false;
    }

    /** Whether {@code at} is open sea: an ocean, deep enough, and out of reach of every harbour that is known. */
    static boolean open(ShipStore store, ServerLevel level, ShipRecord ship, Vec3 at) {
        BlockPos pos = BlockPos.containing(at.x, ship.waterline(), at.z);
        if (!level.getBiome(pos).is(BiomeTags.IS_OCEAN)
                || !(ship.waterline() - SeaMonsters.floor(level, at.x, ship.waterline(), at.z) >= DangerRules.DEPTH)) {
            return false;
        }
        double safe = NeroShipsConfig.harbourSafeRadius();
        for (BerthView berth : Berths.views(level)) {
            if (Math.hypot(berth.x() - at.x, berth.z() - at.z) < safe) {
                return false;
            }
        }
        // Her own berths count while nobody is there to load them.
        for (Stop stop : store.voyage(ship.id()).berths()) {
            if (stop.dimension().equals(ship.dimension())
                    && Math.hypot(stop.marker().x() - at.x, stop.marker().z() - at.z) < safe) {
                return false;
            }
        }
        BlockPos spawn = spawn(level);
        if (spawn != null && Math.hypot(spawn.getX() - at.x, spawn.getZ() - at.z) < safe) {
            return false;
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos near = pos.offset(x * 40, 0, z * 40);
                if (level.hasChunk(near.getX() >> 4, near.getZ() >> 4) && ClaimChecks.isProtected(level, near)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The world spawn, where it is in this level. */
    private static BlockPos spawn(ServerLevel level) {
        //? if >=1.21.9 {
        var spawn = level.getServer().getRespawnData();
        return spawn.dimension().equals(level.dimension()) ? spawn.pos() : null;
        //?} else {
        /*return level == level.getServer().overworld() ? level.getSharedSpawnPos() : null;
        *///?}
    }
}
