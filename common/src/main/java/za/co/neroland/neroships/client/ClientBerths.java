package za.co.neroland.neroships.client;

import java.util.List;

import net.minecraft.client.Minecraft;

import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.ship.berth.BerthState;

/**
 * The berths the server is showing this player: the one their ship is near ({@link #guide}) and the one whose marker
 * they are setting. Each lasts as long as its message says. Client only, session memory.
 */
public final class ClientBerths {

    /** One berth being shown, with its lines, relative to {@code (minX, y, minZ)}. */
    record Shown(ShipPayloads.BerthGuide berth, List<PreviewLines.Line> lines, long until) {
    }

    private static Shown guide;
    private static Shown plan;
    private static long clock;

    private ClientBerths() {
    }

    static void receive(ShipPayloads.BerthGuide p) {
        Shown shown = new Shown(p, p.state() == BerthState.DOCKED ? List.of()
                : BerthLines.of(p.maxX() - p.minX() + 1, p.maxZ() - p.minZ() + 1, p.bow(),
                        BerthLines.colour(p.state())), clock + p.ticks());
        if (p.state() == BerthState.PLAN) {
            plan = shown;
        } else {
            guide = shown;
        }
    }

    static void tick() {
        clock++;
        boolean gone = Minecraft.getInstance().level == null;
        if (guide != null && (gone || clock > guide.until())) {
            guide = null;
        }
        if (plan != null && (gone || clock > plan.until())) {
            plan = null;
        }
    }

    /** The berth near the ship {@code shipId} this player steers; null when there is none. */
    static ShipPayloads.BerthGuide guide(int shipId) {
        Shown g = guide;
        return g == null || g.berth().shipId() != shipId ? null : g.berth();
    }

    /** Forgets the pilot's guide (the wheel was left). */
    static void clearGuide() {
        guide = null;
    }

    /** Every berth to draw now. */
    static List<Shown> shown() {
        if (guide == null && plan == null) {
            return List.of();
        }
        return guide == null ? List.of(plan) : plan == null ? List.of(guide) : List.of(guide, plan);
    }
}
