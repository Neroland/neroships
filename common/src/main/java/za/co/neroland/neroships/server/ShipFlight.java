package za.co.neroland.neroships.server;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.minecraft.core.Direction;

import za.co.neroland.neroships.block.BerthMarkerBlockEntity;
import za.co.neroland.neroships.config.NeroShipsConfig;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.progression.ShipMilestones;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.motion.Flight;
import za.co.neroland.neroships.ship.motion.MoveRule;
import za.co.neroland.neroships.ship.motion.Steering;
import za.co.neroland.neroships.ship.pose.Point3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.pose.ShipTransform;
import za.co.neroland.neroships.ship.storage.ShipStore;

/**
 * The height of a ship with Lift Drives: she takes off from the water or from land when her pilot climbs, hovers with no
 * key held, sets down on open ground and settles on water. Every step passes the same move test as steering, in loaded
 * chunks only. In the air she burns energy; when her drives cannot hold her she sinks slowly and still answers the
 * wheel. Lying at anchor in a tower berth she hangs from the tower: she burns nothing and does not sink. What the
 * ship's phase is is kept in {@link ShipStore#phase}; the rest is session memory.
 */
final class ShipFlight {

    /** Ticks between two notices of one ship. */
    private static final int NOTICE_COOLDOWN = 60;
    /** Seconds of climbing a ship must have energy for to take off. */
    private static final int TAKE_OFF_SECONDS = 5;
    /** The farthest ground looked for below the keel, in blocks. */
    static final int SOUNDING = 64;
    /** At most this many keel columns are looked under. */
    private static final int MAX_COLUMNS = 64;
    /** The furthest a floating height may be above a descending ship for the water to be the one she comes down on. */
    private static final double SPLASH_REACH = 1.0;
    /** Ticks between two looks at whether a tower still holds a ship. */
    private static final int TOWER_LOOK = 20;
    /** The shares of a blocked downward step tried after the whole block below. */
    private static final double[] SMALLER = {0.5, 0.25, 0.125};
    private static final MoveRule.Water NO_WATER = new MoveRule.Water(0, 0);

    private static final class Air {
        double rise;
        long lastNotice = Long.MIN_VALUE / 2;
        boolean warnedLow;
        boolean warnedFalling;
        /** The marker of the tower berth that holds her; null when none does. */
        BlockPos tower;
        long nextLook;
    }

    private static final Map<Integer, Air> AIR = new HashMap<>();

    private ShipFlight() {
    }

    static boolean airborne(ShipStore store, int shipId) {
        return store.phase(shipId) == Flight.Phase.AIRBORNE;
    }

    /**
     * One tick of height for {@code ship}. {@code keys} are the held climb and descend keys ({@link Steering#STOP},
     * {@link Steering#DESCEND}); 0 with nobody at the wheel.
     */
    static void tick(ShipStore store, ServerLevel level, ShipRecord ship, ShipBuoyancy.State buoy, int keys,
            boolean anchored, ServerPlayer pilot, long now) {
        Flight.Phase phase = store.phase(ship.id());
        if (phase != Flight.Phase.AIRBORNE) {
            if ((keys & Steering.STOP) != 0 && (keys & Steering.DESCEND) == 0 && !anchored && !buoy.lifts().isEmpty()) {
                takeOff(store, level, ship, buoy, pilot, now);
            }
            return;
        }
        Air air = AIR.computeIfAbsent(ship.id(), k -> new Air());
        ShipPose pose = ShipSailing.pose(ship);
        if (level.getChunkSource().getChunkNow((int) Math.floor(pose.x()) >> 4, (int) Math.floor(pose.z()) >> 4)
                == null) {
            // Nobody is near: she waits where she is and burns nothing.
            air.rise = 0;
            return;
        }
        if (towered(level, ship, air, anchored, now)) {
            air.rise = 0;
            air.warnedFalling = false;
            return;
        }
        double rate = NeroShipsConfig.liftEnergyRate();
        long stored = LiftDrives.stored(level, buoy.lifts());
        boolean light = Flight.holds(LiftDrives.lift(buoy.lifts()), buoy.tonnes());
        boolean held = light && (stored > 0 || rate == 0);
        Flight.Order order = Flight.order(keys, held, anchored);
        LiftDrives.burn(level, buoy.lifts(), Flight.burn(buoy.tonnes(), rate, order));
        warn(level, ship, buoy, air, light, held, stored, rate);
        air.rise = Flight.next(air.rise, order);
        if (air.rise > 0) {
            climb(store, level, ship, buoy, air, pose, pilot, now);
        } else if (air.rise < 0) {
            descend(store, level, ship, buoy, air, pose, order, pilot, now);
        }
    }

    /** Whether {@code ship} lies at anchor in a tower berth. A tower whose chunk is not loaded still holds her. */
    private static boolean towered(ServerLevel level, ShipRecord ship, Air air, boolean anchored, long now) {
        if (!anchored) {
            air.tower = null;
            air.nextLook = 0;
            return false;
        }
        if (now >= air.nextLook) {
            air.nextLook = now + TOWER_LOOK;
            if (air.tower == null || level.getChunkSource().getChunkNow(air.tower.getX() >> 4, air.tower.getZ() >> 4)
                    != null) {
                BerthMarkerBlockEntity marker = Berths.lyingAt(level, ship);
                air.tower = marker == null ? null : marker.getBlockPos();
            }
        }
        return air.tower != null;
    }

    /** Whether the ship neither rises nor falls: only then may a berth take her in. */
    static boolean steady(int shipId) {
        Air air = AIR.get(shipId);
        return air == null || air.rise == 0;
    }

    private static void takeOff(ShipStore store, ServerLevel level, ShipRecord ship, ShipBuoyancy.State buoy,
            ServerPlayer pilot, long now) {
        Air air = AIR.computeIfAbsent(ship.id(), k -> new Air());
        if (!Flight.holds(LiftDrives.lift(buoy.lifts()), buoy.tonnes())) {
            say(pilot, air, now, "neroships.notice.too_heavy");
            return;
        }
        long needed = Flight.burn(buoy.tonnes(), NeroShipsConfig.liftEnergyRate(), Flight.Order.CLIMB) * 20
                * TAKE_OFF_SECONDS;
        if (LiftDrives.stored(level, buoy.lifts()) < needed) {
            say(pilot, air, now, "neroships.notice.no_lift_energy");
            return;
        }
        air.rise = 0;
        air.warnedLow = false;
        air.warnedFalling = false;
        store.ship(ship.id()).ifPresent(r -> store.put(r.withWaterline(Double.NaN)));
        store.setPhase(ship.id(), Flight.Phase.AIRBORNE);
        if (pilot != null) {
            ShipMilestones.record(level.getServer(), pilot.getUUID(), ShipMilestones.FIRST_FLIGHT);
        }
    }

    private static void climb(ShipStore store, ServerLevel level, ShipRecord ship, ShipBuoyancy.State buoy, Air air,
            ShipPose pose, ServerPlayer pilot, long now) {
        double room = NeroShipsConfig.airshipCeiling() - bottom(ship, buoy, pose);
        double step = Math.min(air.rise, room);
        if (step <= 0) {
            air.rise = 0;
            say(pilot, air, now, "neroships.notice.ceiling");
            return;
        }
        ShipPose next = lifted(pose, step);
        if (clear(level, ship, buoy, next)) {
            ShipSailing.moveTo(store, ship, next);
        } else {
            air.rise = 0;
            say(pilot, air, now, "neroships.notice.overhead");
        }
    }

    private static void descend(ShipStore store, ServerLevel level, ShipRecord ship, ShipBuoyancy.State buoy, Air air,
            ShipPose pose, Flight.Order order, ServerPlayer pilot, long now) {
        if (splash(store, level, ship, buoy, air, pose, pilot)) {
            return;
        }
        double bottom = bottom(ship, buoy, pose);
        double step = Math.min(-air.rise, bottom - level.getMinY());
        if (step <= 0) {
            air.rise = 0;
            return;
        }
        ShipPose next = lifted(pose, -step);
        MoveRule.Verdict verdict = MoveRule.check(buoy.hull(), ship.pivot(), next, NO_WATER, new LevelMoveProbe(level));
        if (verdict == MoveRule.Verdict.CLEAR) {
            ShipSailing.moveTo(store, ship, next);
            return;
        }
        if (verdict == MoveRule.Verdict.UNLOADED) {
            air.rise = 0;
            return;
        }
        double whole = Flight.wholeBlockBelow(bottom, step);
        if (whole < bottom - 1.0e-6 && clear(level, ship, buoy, lifted(pose, whole - bottom))) {
            ShipSailing.moveTo(store, ship, lifted(pose, whole - bottom));
            return;
        }
        for (double share : SMALLER) {
            if (step * share > 1.0 / 64 && clear(level, ship, buoy, lifted(pose, -step * share))) {
                ShipSailing.moveTo(store, ship, lifted(pose, -step * share));
                return;
            }
        }
        air.rise = 0;
        if (footing(level, ship, buoy, pose)) {
            store.setPhase(ship.id(), Flight.Phase.LANDED);
            if (pilot != null) {
                ShipNotices.good(pilot, Component.translatable("neroships.notice.touched_down"),
                        Component.translatable("neroships.notice.touched_down.body"));
            }
        } else if (order == Flight.Order.DESCEND) {
            say(pilot, air, now, "neroships.notice.uneven");
        }
    }

    /** Settles the ship on the water once her next step down would put her below her floating height. */
    private static boolean splash(ShipStore store, ServerLevel level, ShipRecord ship, ShipBuoyancy.State buoy, Air air,
            ShipPose pose, ServerPlayer pilot) {
        double surface = ShipBuoyancy.waterlineUnder(level, ship.withPose(pose), buoy);
        if (Double.isNaN(surface)) {
            return false;
        }
        double rest = surface - buoy.shownDraft() + ship.pivot().y();
        if (pose.y() + air.rise > rest || rest - pose.y() > SPLASH_REACH || !clear(level, ship, buoy,
                new ShipPose(pose.x(), rest, pose.z(), pose.yaw()))) {
            return false;
        }
        air.rise = 0;
        store.setPhase(ship.id(), Flight.Phase.WATER);
        store.ship(ship.id()).ifPresent(r -> store.put(r.withWaterline(surface)));
        if (pilot != null) {
            ShipNotices.good(pilot, Component.translatable("neroships.notice.afloat"),
                    Component.translatable("neroships.notice.afloat.body"));
        }
        return true;
    }

    /** Whether there is ground close under enough of the keel to carry the ship. */
    private static boolean footing(ServerLevel level, ShipRecord ship, ShipBuoyancy.State buoy, ShipPose pose) {
        int[] columns = columns(ship, buoy, pose);
        double bottom = bottom(ship, buoy, pose);
        int near = 0;
        for (int i = 0; i + 1 < columns.length; i += 2) {
            if (bottom - ground(level, columns[i], columns[i + 1], bottom, 2, false) <= Flight.FOOTING) {
                near++;
            }
        }
        return Flight.footprint(near, columns.length / 2);
    }

    /** The least height of the keel above ground or water, or -1 when there is none within {@value #SOUNDING}. */
    private static int clearance(ServerLevel level, ShipRecord ship, ShipBuoyancy.State buoy, ShipPose pose) {
        int[] columns = columns(ship, buoy, pose);
        double bottom = bottom(ship, buoy, pose);
        double least = Double.POSITIVE_INFINITY;
        for (int i = 0; i + 1 < columns.length; i += 2) {
            least = Math.min(least, bottom - ground(level, columns[i], columns[i + 1], bottom, SOUNDING, true));
        }
        return least > SOUNDING ? -1 : (int) Math.max(0, Math.floor(least + 1.0e-3));
    }

    /** The top of the first block below {@code from} in a column, at most {@code depth} down; else minus infinity. */
    private static double ground(ServerLevel level, int x, int z, double from, int depth, boolean water) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
        if (chunk == null) {
            return Double.NEGATIVE_INFINITY;
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int top = (int) Math.floor(from - 1.0e-3);
        for (int y = top; y >= top - depth && y >= level.getMinY(); y--) {
            BlockState state = chunk.getBlockState(p.set(x, y, z));
            if (state.isAir()) {
                continue;
            }
            VoxelShape shape = state.getCollisionShape(level, p);
            if (!shape.isEmpty()) {
                return y + shape.max(Direction.Axis.Y);
            }
            if (water && !state.getFluidState().isEmpty()) {
                return y + 1.0;
            }
        }
        return Double.NEGATIVE_INFINITY;
    }

    /** World x and z of the blocks under the keel's columns, at most {@value #MAX_COLUMNS} of them. */
    private static int[] columns(ShipRecord ship, ShipBuoyancy.State buoy, ShipPose pose) {
        ShipTransform t = new ShipTransform(pose, ship.pivot());
        int[] keel = buoy.hull().keel();
        int pairs = keel.length / 2;
        int step = Math.max(1, (pairs + MAX_COLUMNS - 1) / MAX_COLUMNS);
        int[] out = new int[(pairs + step - 1) / step * 2];
        int n = 0;
        for (int i = 0; i < pairs; i += step) {
            Point3 w = t.toWorld(new Point3(keel[2 * i] + 0.5, buoy.hull().bottomY(), keel[2 * i + 1] + 0.5));
            out[n++] = (int) Math.floor(w.x());
            out[n++] = (int) Math.floor(w.z());
        }
        return out;
    }

    /** The keel's world height at {@code pose}. */
    static double bottom(ShipRecord ship, ShipBuoyancy.State buoy, ShipPose pose) {
        return pose.y() - ship.pivot().y() + buoy.hull().bottomY();
    }

    private static ShipPose lifted(ShipPose pose, double by) {
        return new ShipPose(pose.x(), pose.y() + by, pose.z(), pose.yaw());
    }

    static boolean clear(ServerLevel level, ShipRecord ship, ShipBuoyancy.State buoy, ShipPose pose) {
        return MoveRule.check(buoy.hull(), ship.pivot(), pose, NO_WATER, new LevelMoveProbe(level))
                == MoveRule.Verdict.CLEAR;
    }

    /** Tells those aboard once when the energy runs low, and once when the drives no longer hold the ship. */
    private static void warn(ServerLevel level, ShipRecord ship, ShipBuoyancy.State buoy, Air air, boolean light,
            boolean held, long stored, double rate) {
        if (!held) {
            if (!air.warnedFalling) {
                air.warnedFalling = true;
                ShipBuoyancy.tellAboard(level, ship.id(),
                        light ? "neroships.notice.lift_empty" : "neroships.notice.lift_overloaded");
            }
            return;
        }
        air.warnedFalling = false;
        int percent = LiftDrives.percent(stored, buoy.lifts().size());
        boolean low = rate > 0 && percent <= Flight.LOW_ENERGY * 100;
        if (low && !air.warnedLow) {
            air.warnedLow = true;
            ShipBuoyancy.tellAboard(level, ship.id(), "neroships.notice.lift_low");
        } else if (percent >= Flight.LOW_ENERGY * 100 + 10) {
            air.warnedLow = false;
        }
    }

    private static void say(ServerPlayer pilot, Air air, long now, String key) {
        if (pilot != null && now - air.lastNotice >= NOTICE_COOLDOWN) {
            air.lastNotice = now;
            ShipNotices.warn(pilot, Component.translatable(key), Component.translatable(key + ".body"));
        }
    }

    /** The pilot panel's flight part; {@link ShipPayloads.PilotFlight#NONE} for a ship that does not fly. */
    static ShipPayloads.PilotFlight panel(ShipStore store, ServerLevel level, ShipRecord ship) {
        ShipBuoyancy.State buoy = ShipBuoyancy.known(ship.id());
        Flight.Phase phase = store.phase(ship.id());
        if (level == null || buoy == null || phase == Flight.Phase.WATER && buoy.lifts().isEmpty()) {
            return ShipPayloads.PilotFlight.NONE;
        }
        ShipPose pose = ShipSailing.pose(ship);
        return new ShipPayloads.PilotFlight(true, phase, (int) Math.floor(bottom(ship, buoy, pose) + 1.0e-3),
                phase == Flight.Phase.AIRBORNE ? clearance(level, ship, buoy, pose) : 0,
                LiftDrives.percent(LiftDrives.stored(level, buoy.lifts()), buoy.lifts().size()),
                (int) Math.round(LiftDrives.lift(buoy.lifts())));
    }

    /** Forgets the motion of ships that no longer exist. */
    static void prune(ShipStore store) {
        AIR.keySet().removeIf(id -> store.ship(id).isEmpty());
    }

    /** Forgets ship {@code id}'s motion: she has come out over another world, at rest. */
    static void forget(int id) {
        AIR.remove(id);
    }

    static void clear() {
        AIR.clear();
    }
}
