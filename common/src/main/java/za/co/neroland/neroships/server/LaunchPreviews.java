package za.co.neroland.neroships.server;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import za.co.neroland.neroships.network.ShipNetwork;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.ship.Heading;
import za.co.neroland.neroships.ship.ShipBlocks;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.hull.HullOptions;
import za.co.neroland.neroships.ship.transfer.HullPairs;

/**
 * The launch previews now open: one a player, held in memory for the session and never saved or logged. A preview shows
 * its own player what would sail ({@link LaunchSurvey}) and changes no block. It follows the build while it is open and
 * ends when the player launches, cancels, walks away, leaves or loses interest.
 */
public final class LaunchPreviews {

    /** How far from the hull a player may go before the preview ends, in blocks. */
    private static final double MAX_DISTANCE = 32;
    /** A preview left alone this long ends (10 minutes). */
    private static final int IDLE_TICKS = 12_000;
    private static final int ACTIONS_PER_SECOND = 8;
    /** Least ticks between two surveys of one hull; more for a large one. */
    private static final int SURVEY_TICKS = 5;
    private static final int SURVEY_TICKS_LARGE = 20;
    private static final int LARGE_HULL = 16_384;
    /** Furthest one press may move a side. */
    public static final int MAX_TRIM = 16;

    private static final Map<UUID, Preview> OPEN = new LinkedHashMap<>();

    private static final class Preview {
        final ServerLevel level;
        final BlockPos helm;
        HullOptions options = HullOptions.NONE;
        LaunchSurvey.Result last;
        boolean dirty;
        int nextSurvey;
        int idleSince;
        int windowStart;
        int inWindow;

        Preview(ServerLevel level, BlockPos helm) {
            this.level = level;
            this.helm = helm;
        }
    }

    private LaunchPreviews() {
    }

    /**
     * Shows {@code player} the preview of the hull with its helm at {@code helm}, or brings its panel back when it is
     * already open. False when the player's client cannot show one (no NeroShips channel).
     */
    public static boolean open(ServerLevel level, BlockPos helm, ServerPlayer player) {
        Preview open = OPEN.get(player.getUUID());
        int now = level.getServer().getTickCount();
        boolean soon = open != null && now < open.nextSurvey;
        if (open == null || open.level != level || !open.helm.equals(helm)) {
            if (soon) {
                return true; // another helm within a moment of the last: the surveys stay spaced out
            }
            open = new Preview(level, helm.immutable());
        } else if (soon) {
            open.idleSince = now;
            return ShipNetwork.send(player, open.last.view().showing());
        }
        open.last = LaunchSurvey.of(level, helm, open.options, player);
        if (open.last == null || !ShipNetwork.send(player, open.last.view().showing())) {
            OPEN.remove(player.getUUID());
            return false;
        }
        open.dirty = false;
        open.idleSince = now;
        open.nextSurvey = now + surveyGap(open);
        OPEN.put(player.getUUID(), open);
        return true;
    }

    /** What {@code player} has chosen for the hull with its helm at {@code helm}; nothing without a preview of it. */
    public static HullOptions optionsFor(ServerLevel level, BlockPos helm, ServerPlayer player) {
        Preview p = OPEN.get(player.getUUID());
        return p != null && p.level == level && p.helm.equals(helm) ? p.options : HullOptions.NONE;
    }

    /** Ends {@code player}'s preview, if any, and tells their client. */
    public static void end(ServerPlayer player) {
        if (OPEN.remove(player.getUUID()) != null) {
            ShipNetwork.send(player, new ShipPayloads.LaunchViewEnd());
        }
    }

    /** Drops what is held for a player whose data is erased. */
    public static void forget(MinecraftServer server, UUID player) {
        ServerPlayer online = server == null ? null : server.getPlayerList().getPlayer(player);
        if (online != null) {
            end(online);
        }
        OPEN.remove(player);
    }

    /** Session end: forgets every preview. */
    public static void clear() {
        OPEN.clear();
    }

    /** A block changed: previews of a hull near it look again soon. */
    public static void blockChanged(Level level, BlockPos pos) {
        if (level.isClientSide() || OPEN.isEmpty()) {
            return;
        }
        for (Preview p : OPEN.values()) {
            if (p.level == level && !p.dirty && near(p, pos.getX(), pos.getY(), pos.getZ(), 1)) {
                p.dirty = true;
            }
        }
    }

    private static boolean near(Preview p, double x, double y, double z, double reach) {
        Cell min = p.last.view().min();
        Cell size = p.last.view().size();
        return x >= min.x() - reach && y >= min.y() - reach && z >= min.z() - reach && x <= min.x() + size.x() + reach
                && y <= min.y() + size.y() + reach && z <= min.z() + size.z() + reach;
    }

    /** Each server tick: ends previews that are over and surveys changed hulls again. */
    public static void tick(MinecraftServer server) {
        if (OPEN.isEmpty()) {
            return;
        }
        int now = server.getTickCount();
        Iterator<Map.Entry<UUID, Preview>> it = OPEN.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Preview> e = it.next();
            Preview p = e.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(e.getKey());
            boolean over = player == null || !player.isAlive() || player.level() != p.level
                    || !near(p, player.getX(), player.getY(), player.getZ(), MAX_DISTANCE)
                    || now - p.idleSince > IDLE_TICKS;
            if (!over && p.dirty && now >= p.nextSurvey) {
                over = !resurvey(p, player, now);
            }
            if (over) {
                it.remove();
                if (player != null) {
                    ShipNetwork.send(player, new ShipPayloads.LaunchViewEnd());
                }
            }
        }
    }

    private static int surveyGap(Preview p) {
        return p.last.view().blocks() > LARGE_HULL ? SURVEY_TICKS_LARGE : SURVEY_TICKS;
    }

    /** Surveys again and sends what changed; false when the helm is gone. */
    private static boolean resurvey(Preview p, ServerPlayer player, int now) {
        LaunchSurvey.Result next = LaunchSurvey.of(p.level, p.helm, p.options, player);
        if (next == null) {
            return false;
        }
        boolean same = next.view().sameAs(p.last.view());
        p.last = next;
        p.dirty = false;
        p.nextSurvey = now + surveyGap(p);
        if (!same) {
            ShipNetwork.send(player, next.view());
        }
        return true;
    }

    private static boolean charge(Preview p, int now) {
        p.idleSince = now;
        if (now - p.windowStart >= 20) {
            p.windowStart = now;
            p.inWindow = 0;
        }
        return ++p.inWindow <= ACTIONS_PER_SECOND;
    }

    /** Serverbound {@link ShipPayloads.PreviewAction}: one press on the sender's own preview panel. */
    public static void action(ShipPayloads.PreviewAction a, ServerPlayer sender) {
        Preview p = OPEN.get(sender.getUUID());
        if (p == null || p.level != sender.level() || !sender.isAlive()) {
            return;
        }
        int now = p.level.getServer().getTickCount();
        if (a.op() == ShipPayloads.PreviewAction.CANCEL) {
            end(sender);
            return;
        }
        if (!charge(p, now)) {
            return;
        }
        switch (a.op()) {
            case ShipPayloads.PreviewAction.LAUNCH -> launch(p, sender, now);
            case ShipPayloads.PreviewAction.TURN_BOW -> change(p, p.options.withBowTurned());
            case ShipPayloads.PreviewAction.RESET -> change(p, p.options.reset());
            case ShipPayloads.PreviewAction.TRIM -> {
                HullOptions.Side side = HullOptions.Side.byOrdinal(a.side());
                Heading bow = LaunchSurvey.bow(p.level, p.helm, p.options);
                if (side != null && bow != null && a.amount() != 0 && Math.abs(a.amount()) <= MAX_TRIM) {
                    ShipPayloads.LaunchView v = p.last.view();
                    change(p, p.options.trimmed(side.outward(bow), a.amount(), ShipBlocks.cell(p.helm), v.min(),
                            v.min().plus(v.size()).offset(-1, -1, -1)));
                }
            }
            default -> { }
        }
    }

    private static void change(Preview p, HullOptions next) {
        if (!next.equals(p.options)) {
            p.options = next;
            p.dirty = true;
        }
    }

    /** Launches what the player sees: a hull that changed since is shown again first. */
    private static void launch(Preview p, ServerPlayer player, int now) {
        ShipPayloads.LaunchView seen = p.last.view();
        if (!resurvey(p, player, now)) {
            end(player);
            return;
        }
        if (!p.last.view().sameHull(seen)) {
            ShipNotices.info(player, Component.translatable("neroships.notice.preview_changed"),
                    Component.translatable("neroships.notice.preview_changed.body"));
            return;
        }
        if (!p.last.view().ready()) {
            List<Component> blockers = p.last.view().blockers();
            ShipNotices.warn(player, Component.translatable("neroships.notice.launch_failed"), blockers.get(0));
            return;
        }
        ShipHelm.launch(p.level, p.helm, p.options, player);
    }

    /**
     * A sneaking use with an empty hand on {@code pos}: cuts that block out of the previewed hull, or puts it back.
     * False when it is no business of a preview. The helm itself cannot be cut.
     */
    public static boolean toggleCut(ServerPlayer player, Level level, BlockPos pos, boolean mainHand) {
        Preview p = OPEN.isEmpty() ? null : OPEN.get(player.getUUID());
        if (p == null || p.level != level || pos.equals(p.helm)) {
            return false;
        }
        Cell cell = ShipBlocks.cell(pos);
        boolean cut = p.options.cuts().contains(cell);
        if (!cut && !p.last.hull().contains(cell)) {
            return false;
        }
        if (!mainHand || !charge(p, p.level.getServer().getTickCount())) {
            return true;
        }
        Set<Cell> both = HullPairs.with(level, cell);
        if (!cut && p.options.cuts().size() + both.size() > HullOptions.MAX_CUTS) {
            ShipNotices.warn(player, Component.translatable("neroships.notice.cuts_full"),
                    Component.translatable("neroships.notice.cuts_full.body", HullOptions.MAX_CUTS));
            return true;
        }
        change(p, p.options.withCut(both, !cut));
        return true;
    }
}
