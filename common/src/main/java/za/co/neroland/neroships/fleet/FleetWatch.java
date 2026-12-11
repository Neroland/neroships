package za.co.neroland.neroships.fleet;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.resources.Identifier;

import za.co.neroland.neroships.progression.LaunchThresholds;
import za.co.neroland.neroships.progression.ShipMilestones;

/**
 * Watches the fleet from tick to tick and turns changes into milestones, link events, map alerts and the launch
 * threshold channel. Pure: the world goes in as {@link FleetView}s and a launch total, the outcomes go out through
 * {@link Effects}, so every rule is tested on a plain JVM.
 *
 * <p>Everything here is session memory: the last view of each ship, the blocks each pilot has sailed this session and
 * which milestones were already handed out. Nothing is saved; {@link #forget(UUID)} drops a player on erasure and
 * {@link #reset()} drops everything when the server changes. The first tick after a reset only takes a baseline, so a
 * restart never replays old changes.
 */
public final class FleetWatch {

    /** Where the outcomes go. */
    public interface Effects {
        /** Opens a record gate for a player (idempotent). */
        void milestone(UUID player, Identifier gate);

        /** A link event about {@code ship} for its owner: {@code topic} is one of the module's event topics. */
        void event(UUID owner, String topic, FleetView ship);

        /** A located map alert for the owner: their ship anchored on its own after its pilot left the wheel. */
        void alertAnchored(UUID owner, FleetView ship);

        /** Clears that alert. */
        void clearAlert(UUID owner, FleetView ship);

        /** The world's launch total crossed {@code threshold}; {@code dimension} is where the newest ship sails. */
        void launches(String dimension, long value, long threshold);
    }

    /** Link event topics. */
    public static final String TOPIC_ANCHORED = "ship_anchored";
    public static final String TOPIC_WEIGHED = "ship_weighed";
    public static final String TOPIC_MOORED = "ship_moored";

    /** A move longer than this in one tick is a jump (a set pose), not sailing. */
    static final double MAX_STEP = 16.0;

    private static final class Seen {
        FleetView last;
        boolean pilotLeft;
        @Nullable UUID alertOwner;
        boolean launchCredited;
        boolean bigCredited;

        Seen(FleetView last) {
            this.last = last;
        }
    }

    private final Map<Integer, Seen> seen = new HashMap<>();
    private final Map<UUID, Double> voyage = new HashMap<>();
    private final Set<String> credited = new HashSet<>();
    private boolean baselined;
    private long launches = -1;

    /** Drops everything (a new server). */
    public void reset() {
        seen.clear();
        voyage.clear();
        credited.clear();
        baselined = false;
        launches = -1;
    }

    /** Drops every trace of {@code player} (erasure). The ships' own views refresh from the store next tick. */
    public void forget(UUID player) {
        voyage.remove(player);
        credited.removeIf(k -> k.startsWith(player + "|"));
        for (Seen s : seen.values()) {
            if (player.equals(s.alertOwner)) {
                s.alertOwner = null;
            }
        }
    }

    /** Blocks {@code player} has sailed as pilot this session (tests). */
    double voyageOf(UUID player) {
        return voyage.getOrDefault(player, 0.0);
    }

    /** One tick: the fleet now and the world's launch total. */
    public void tick(List<FleetView> now, long launchTotal, Effects fx) {
        if (!baselined) {
            for (FleetView v : now) {
                Seen s = new Seen(v);
                s.launchCredited = true;
                seen.put(v.id(), s);
            }
            launches = launchTotal;
            baselined = true;
            return;
        }
        Set<Integer> present = new HashSet<>();
        String newestDimension = null;
        for (FleetView v : now) {
            present.add(v.id());
            Seen s = seen.get(v.id());
            if (s == null) {
                s = new Seen(v);
                seen.put(v.id(), s);
                newestDimension = v.dimension();
                credits(s, v, fx);
                continue;
            }
            changes(s, s.last, v, fx);
            credits(s, v, fx);
            s.last = v;
        }
        for (Iterator<Map.Entry<Integer, Seen>> it = seen.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Integer, Seen> e = it.next();
            if (present.contains(e.getKey())) {
                continue;
            }
            Seen s = e.getValue();
            UUID owner = FleetRules.ownerOf(s.last);
            if (owner != null) {
                fx.event(owner, TOPIC_MOORED, s.last);
            }
            if (s.alertOwner != null) {
                fx.clearAlert(s.alertOwner, s.last);
            }
            it.remove();
        }
        if (launchTotal > launches) {
            String dim = newestDimension != null ? newestDimension : now.isEmpty() ? "minecraft:overworld"
                    : now.get(now.size() - 1).dimension();
            for (long t : LaunchThresholds.crossed(launches, launchTotal)) {
                fx.launches(dim, launchTotal, t);
            }
        }
        launches = Math.max(launches, launchTotal);
    }

    private void credits(Seen s, FleetView v, Effects fx) {
        UUID owner = FleetRules.ownerOf(v);
        if (owner == null || v.state() == FleetState.IN_TRANSFER) {
            return;
        }
        if (!s.launchCredited) {
            s.launchCredited = true;
            once(owner, ShipMilestones.FIRST_LAUNCH, fx);
        }
        if (!s.bigCredited && v.blocks() >= ShipMilestones.BIG_SHIP_BLOCKS) {
            s.bigCredited = true;
            once(owner, ShipMilestones.BIG_SHIP, fx);
        }
    }

    private void changes(Seen s, FleetView prev, FleetView v, Effects fx) {
        UUID owner = FleetRules.ownerOf(v);
        boolean wasAnchored = prev.state() == FleetState.ANCHORED;
        boolean isAnchored = v.state() == FleetState.ANCHORED;

        if (!wasAnchored && isAnchored && v.state() != FleetState.IN_TRANSFER) {
            if (owner != null) {
                fx.event(owner, TOPIC_ANCHORED, v);
                if (v.pilot() == null && s.pilotLeft) {
                    fx.alertAnchored(owner, v);
                    s.alertOwner = owner;
                }
            }
            s.pilotLeft = false;
        } else if (wasAnchored && !isAnchored && v.state() != FleetState.IN_TRANSFER) {
            if (owner != null) {
                fx.event(owner, TOPIC_WEIGHED, v);
            }
            UUID who = v.pilot() != null ? v.pilot() : owner;
            if (who != null) {
                once(who, ShipMilestones.WEIGHED_ANCHOR, fx);
            }
            if (s.alertOwner != null) {
                fx.clearAlert(s.alertOwner, v);
                s.alertOwner = null;
            }
        }

        if (prev.pilot() != null && v.pilot() == null && !isAnchored) {
            s.pilotLeft = true;
        } else if (v.pilot() != null) {
            s.pilotLeft = false;
        }

        if (owner != null && prev.name().isEmpty() && !v.name().isEmpty()) {
            once(owner, ShipMilestones.NAMED_SHIP, fx);
        }
        if (owner != null && v.crewCount() > prev.crewCount() && Objects.equals(owner, FleetRules.ownerOf(prev))) {
            once(owner, ShipMilestones.FIRST_CREW, fx);
        }

        UUID pilot = v.pilot();
        if (pilot != null && pilot.equals(prev.pilot()) && prev.dimension().equals(v.dimension())) {
            double step = Math.hypot(v.x() - prev.x(), v.z() - prev.z());
            if (step > 0 && step <= MAX_STEP) {
                double sailed = voyage.merge(pilot, step, Double::sum);
                if (sailed >= ShipMilestones.VOYAGE_BLOCKS) {
                    once(pilot, ShipMilestones.FIRST_VOYAGE, fx);
                }
            }
        }
        if (pilot != null && v.state() == FleetState.SAILING && !v.overloaded() && v.counted()
                && v.tonnes() >= ShipMilestones.HEAVY_TONNES) {
            once(pilot, ShipMilestones.HEAVY_HAULER, fx);
        }
    }

    private void once(UUID player, Identifier gate, Effects fx) {
        if (credited.add(player + "|" + gate)) {
            fx.milestone(player, gate);
        }
    }

    /** The ids being watched (tests). */
    List<Integer> watched() {
        return new ArrayList<>(seen.keySet());
    }
}
