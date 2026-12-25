package za.co.neroland.neroships.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.SimpleMenuProvider;

import za.co.neroland.neroships.block.BerthMarkerBlockEntity;
import za.co.neroland.neroships.block.Nameplates;
import za.co.neroland.neroships.fleet.BerthView;
import za.co.neroland.neroships.menu.BerthMenu;
import za.co.neroland.neroships.menu.MenuOpener;
import za.co.neroland.neroships.network.ShipNetwork;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.berth.Berth;
import za.co.neroland.neroships.ship.berth.BerthState;
import za.co.neroland.neroships.ship.berth.Docking;
import za.co.neroland.neroships.ship.motion.MoveRule;
import za.co.neroland.neroships.ship.pose.Box3;
import za.co.neroland.neroships.ship.pose.ShipPose;
import za.co.neroland.neroships.ship.storage.ShipStore;

/**
 * The berths of the loaded world: which Berth Markers there are, which one a ship is near and what its pilot is told
 * about it. Markers report themselves as their chunks load and unload, so no chunk is ever loaded or searched for one.
 * Session memory only, positions of blocks only; nothing here is logged. {@link ShipSailing} does the docking.
 */
public final class Berths {

    /** How near a berth a pilot is guided to it, in blocks from the ship's place in it. */
    static final double GUIDE_RANGE = 48.0;
    /** Farthest a marker can be from a ship it guides: the range, and the longest berth with the ship in it. */
    private static final double REACH = GUIDE_RANGE + 160;
    /** How near before the water and the way in are looked at. */
    private static final double SURVEY_RANGE = 24.0;
    /** Ticks a berth's outline stays up after its marker's screen is closed. */
    public static final int OUTLINE_AFTER = 200;
    /** Ticks the pilot's guide lasts without a new one. */
    private static final int GUIDE_TICKS = 20;
    /** How far below a marker its water is looked for. */
    private static final int WATER_BELOW = 12;

    private static final Map<ServerLevel, Map<BlockPos, BerthMarkerBlockEntity>> LOADED = new IdentityHashMap<>();

    private Berths() {
    }

    /**
     * A ship and the berth it is being guided to.
     *
     * @param place   where it would lie; null when it does not fit
     * @param offsets how far it still has to go; null when it does not fit
     */
    record Approach(BerthMarkerBlockEntity marker, Berth berth, Berth.Place place, BerthState state,
            Docking.Offsets offsets) {
    }

    // --- The markers ----------------------------------------------------------------------------------------

    public static void add(ServerLevel level, BerthMarkerBlockEntity marker) {
        LOADED.computeIfAbsent(level, k -> new HashMap<>()).put(marker.getBlockPos().immutable(), marker);
    }

    public static void remove(ServerLevel level, BerthMarkerBlockEntity marker) {
        Map<BlockPos, BerthMarkerBlockEntity> here = LOADED.get(level);
        if (here != null) {
            here.remove(marker.getBlockPos(), marker);
        }
    }

    static void clear() {
        LOADED.clear();
    }

    /** A use of the marker at {@code pos}: opens its screen for a player who may set it. */
    public static void use(ServerLevel level, BlockPos pos, ServerPlayer player) {
        if (!usable(level, pos, player)) {
            return;
        }
        if (level.getBlockEntity(pos) instanceof BerthMarkerBlockEntity marker) {
            MenuOpener.open(player, new SimpleMenuProvider((id, inventory, p) -> new BerthMenu(id, marker),
                    title(marker)));
        }
    }

    /** Names the berth at {@code pos}, for a player who may set it. */
    public static void name(ServerLevel level, BlockPos pos, ServerPlayer player, String typed) {
        if (!usable(level, pos, player)) {
            return;
        }
        if (level.getBlockEntity(pos) instanceof BerthMarkerBlockEntity marker) {
            marker.setName(typed);
            player.sendOverlayMessage(marker.name().isEmpty() ? Component.translatable("neroships.berth.unnamed")
                    : Component.translatable("neroships.berth.named", marker.name()));
        }
    }

    /** Whether the marker can be set here by this player; tells them why not. */
    private static boolean usable(ServerLevel level, BlockPos pos, ServerPlayer player) {
        if (ShipAccess.shipAt(level, pos).isPresent()) {
            ShipNotices.refused(player, "neroships.refuse.berth_aboard");
            return false;
        }
        if (!Nameplates.mayLetter(level, pos, player)) {
            ShipNotices.refused(player, "neroships.refuse.berth");
            return false;
        }
        return true;
    }

    /** The berth's name, or "Berth Marker". */
    static MutableComponent title(BerthMarkerBlockEntity marker) {
        return marker.name().isEmpty() ? Component.translatable("block.neroships.berth_marker")
                : Component.literal(marker.name());
    }

    /** Keeps the outline up for everyone with a marker's screen open. */
    static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.containerMenu instanceof BerthMenu menu) {
                menu.tick(p);
            }
        }
    }

    /** Shows {@code player} the outline of {@code marker}'s berth for {@code ticks}. */
    public static void sendPlan(ServerPlayer player, BerthMarkerBlockEntity marker, int ticks) {
        if (!(marker.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Berth berth = marker.berth();
        Berth.Rect r = berth.rect();
        ShipNetwork.send(player, new ShipPayloads.BerthGuide(0, BerthState.PLAN, marker.name(), r.minX(), r.minZ(),
                r.maxX(), r.maxZ(), surface(level, marker, r), berth.bow(), 0, 0, 0, 0, ticks));
    }

    /**
     * The height a berth is outlined at: of the water in front of its marker, or the marker's own at a tower and when
     * there is no water near below it.
     */
    private static double surface(ServerLevel level, BerthMarkerBlockEntity marker, Berth.Rect r) {
        BlockPos pos = marker.getBlockPos();
        int x = (r.minX() + r.maxX()) / 2;
        int z = (r.minZ() + r.maxZ()) / 2;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        if (!marker.plan().tower() && level.hasChunk(x >> 4, z >> 4)) {
            for (int y = pos.getY() + 1; y >= pos.getY() - WATER_BELOW; y--) {
                if (level.getFluidState(at.set(x, y, z)).is(FluidTags.WATER)) {
                    return y + 0.9;
                }
            }
        }
        return pos.getY();
    }

    // --- Guiding a ship -------------------------------------------------------------------------------------

    /**
     * The berth {@code ship} is nearest to: the nearest it fits, else the nearest it does not. Null when none is in
     * range. A ship in the air is guided to tower berths only, any other to berths on the water only. The water and the
     * way in are looked at only close by.
     */
    static Approach nearest(ServerLevel level, ShipStore store, ShipRecord ship, ShipPose pose,
            ShipBuoyancy.State buoy, MoveRule.Water water, double speed) {
        Map<BlockPos, BerthMarkerBlockEntity> here = LOADED.get(level);
        if (here == null || here.isEmpty()) {
            return null;
        }
        boolean airborne = ShipFlight.airborne(store, ship.id());
        BerthMarkerBlockEntity best = null;
        BerthMarkerBlockEntity tight = null;
        double bestAt = GUIDE_RANGE;
        double tightAt = SURVEY_RANGE;
        for (BerthMarkerBlockEntity marker : here.values()) {
            BlockPos pos = marker.getBlockPos();
            if (marker.plan().tower() != airborne || airborne && Math.abs(pos.getY() - pose.y()) > GUIDE_RANGE
                    || Math.abs(pos.getX() - pose.x()) > REACH || Math.abs(pos.getZ() - pose.z()) > REACH
                    || ShipAccess.shipAt(level, pos).isPresent()) {
                continue;
            }
            Berth.Place place = marker.berth().place(ship.size(), ship.helm(), ship.bow());
            if (place == null) {
                double d = Math.hypot(pos.getX() - pose.x(), pos.getZ() - pose.z());
                if (d < tightAt) {
                    tightAt = d;
                    tight = marker;
                }
                continue;
            }
            double d = Math.hypot(place.x() - pose.x(), place.z() - pose.z());
            if (d < bestAt) {
                bestAt = d;
                best = marker;
            }
        }
        if (best == null) {
            return tight == null ? null
                    : new Approach(tight, tight.berth(), null, BerthState.TOO_LARGE, null);
        }
        Berth berth = best.berth();
        Berth.Place place = berth.place(ship.size(), ship.helm(), ship.bow());
        Docking.Offsets offsets = Docking.offsets(pose, ship.bow(), place);
        return new Approach(best, berth, place, state(level, store, ship, pose, buoy, water, place, offsets, speed),
                offsets);
    }

    /** The marker of the berth {@code ship} lies in, square and in its place; null when it lies in none. */
    static BerthMarkerBlockEntity lyingAt(ServerLevel level, ShipRecord ship) {
        ShipPose pose = ShipSailing.pose(ship);
        boolean airborne = ShipFlight.airborne(ShipStore.get(level.getServer()), ship.id());
        for (BerthMarkerBlockEntity marker : LOADED.getOrDefault(level, Map.of()).values()) {
            BlockPos pos = marker.getBlockPos();
            if (marker.plan().tower() != airborne || Math.abs(pos.getX() - pose.x()) > REACH
                    || Math.abs(pos.getZ() - pose.z()) > REACH) {
                continue;
            }
            Berth.Place place = marker.berth().place(ship.size(), ship.helm(), ship.bow());
            if (place != null && Docking.offsets(pose, ship.bow(), place).there()) {
                return marker;
            }
        }
        return null;
    }

    /** The marker of the nearest berth a Cargo Hoist at {@code hoist} serves; null when it reaches none. */
    static BerthMarkerBlockEntity servedBy(ServerLevel level, BlockPos hoist) {
        BerthMarkerBlockEntity best = null;
        for (BerthMarkerBlockEntity marker : LOADED.getOrDefault(level, Map.of()).values()) {
            if (CargoHoists.serves(marker, hoist) && ShipAccess.shipAt(level, marker.getBlockPos()).isEmpty()
                    && (best == null || marker.getBlockPos().distSqr(hoist) < best.getBlockPos().distSqr(hoist))) {
                best = marker;
            }
        }
        return best;
    }

    /** What the map shows of the berths standing in {@code level}'s loaded chunks. */
    public static List<BerthView> views(ServerLevel level) {
        List<BerthView> out = new ArrayList<>();
        String dimension = level.dimension().identifier().toString();
        for (BerthMarkerBlockEntity marker : LOADED.getOrDefault(level, Map.of()).values()) {
            BlockPos pos = marker.getBlockPos();
            if (ShipAccess.shipAt(level, pos).isEmpty()) {
                out.add(new BerthView(dimension, pos.getX(), pos.getY(), pos.getZ(), marker.name()));
            }
        }
        return out;
    }

    private static BerthState state(ServerLevel level, ShipStore store, ShipRecord ship, ShipPose pose,
            ShipBuoyancy.State buoy, MoveRule.Water water, Berth.Place place, Docking.Offsets offsets, double speed) {
        if (offsets.there()) {
            return BerthState.DOCKED;
        }
        double y = place.tower() ? place.y() : pose.y();
        if (occupied(store, ship, place.hull(), y - ship.pivot().y())) {
            return BerthState.OCCUPIED;
        }
        if (offsets.distance() <= SURVEY_RANGE) {
            MoveRule.Verdict verdict = MoveRule.check(buoy.hull(), ship.pivot(),
                    new ShipPose(place.x(), y, place.z(), place.turns() * 90.0), water,
                    new LevelMoveProbe(level));
            if (verdict == MoveRule.Verdict.BLOCKED) {
                return BerthState.BLOCKED;
            }
            if (verdict == MoveRule.Verdict.SHALLOW) {
                return BerthState.SHALLOW;
            }
        }
        return offsets.inReach(speed) ? BerthState.READY : BerthState.OPEN;
    }

    /** Whether another afloat ship's box reaches into {@code ship}'s, lying in {@code hull} with its keel at {@code y}. */
    private static boolean occupied(ShipStore store, ShipRecord ship, Berth.Rect hull, double y) {
        for (ShipRecord other : store.ships()) {
            if (other.id() == ship.id() || other.state() != ShipLifecycle.AFLOAT
                    || !other.dimension().equals(ship.dimension())) {
                continue;
            }
            Box3 box = other.withPose(ShipSailing.pose(other)).transform()
                    .boxToWorld(new Box3(0.1, 0, 0.1, other.size().x() - 0.1, other.size().y(), other.size().z() - 0.1));
            if (hull.overlaps(box.minX(), box.minZ(), box.maxX(), box.maxZ()) && box.minY() < y + ship.size().y()
                    && box.maxY() > y) {
                return true;
            }
        }
        return false;
    }

    /** Sends {@code pilot} how their ship lies against {@code approach}. */
    static void sendGuide(ServerPlayer pilot, ShipRecord ship, Approach approach) {
        Berth.Rect r = approach.place() == null ? approach.berth().rect() : approach.place().hull();
        Docking.Offsets o = approach.offsets() == null ? new Docking.Offsets(0, 0, 0) : approach.offsets();
        double y = Double.isNaN(ship.waterline())
                ? surface((ServerLevel) approach.marker().getLevel(), approach.marker(), r) : ship.waterline();
        ShipNetwork.send(pilot, new ShipPayloads.BerthGuide(ship.id(), approach.state(), approach.marker().name(),
                r.minX(), r.minZ(), r.maxX(), r.maxZ(), y, approach.berth().bow(), (float) o.ahead(),
                (float) o.side(), (float) o.turn(), (float) o.up(), GUIDE_TICKS));
    }
}
