package za.co.neroland.neroships.server;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;

import za.co.neroland.neroships.menu.HelmMenu;
import za.co.neroland.neroships.menu.MenuOpener;
import za.co.neroland.neroships.progression.ShipMilestones;
import za.co.neroland.neroships.ship.ShipLifecycle;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.crew.ShipNames;
import za.co.neroland.neroships.ship.hull.Cell;
import za.co.neroland.neroships.ship.hull.HullOptions;
import za.co.neroland.neroships.ship.storage.ShipStore;
import za.co.neroland.neroships.ship.transfer.ShipTransfer;

/**
 * Everything the Ship Helm does, on the server. Using a moored helm launches its hull (the launcher owns the ship);
 * using an afloat helm takes or leaves the wheel; sneaking and using it with empty hands opens the helm screen. The
 * screen's buttons and edits land here too. Every action asks {@link ShipAccess} first; a refusal is a notice or the
 * screen's status line, never a log line.
 */
public final class ShipHelm {

    /** What one helm action came to: whether it happened, and the line for the screen's status. */
    public record Outcome(boolean ok, Component status) {
        static Outcome ok(String key, Object... args) {
            return new Outcome(true, Component.translatable(key, args));
        }

        static Outcome no(String key, Object... args) {
            return new Outcome(false, Component.translatable(key, args));
        }

        /** {@code key}, or that pirates hold the ship when they do. */
        static Outcome denied(ServerPlayer player, ShipRecord ship, String key) {
            return no(ShipAccess.hostile(player, ship) ? "neroships.refuse.pirates" : key);
        }
    }

    private ShipHelm() {
    }

    /** The helm block was used with empty hands at {@code pos} ({@code sneaking}: open the screen). */
    public static void use(ServerLevel level, BlockPos pos, ServerPlayer player, boolean sneaking) {
        Optional<ShipRecord> afloat = ShipAccess.shipAt(level, pos);
        if (afloat.isEmpty()) {
            // The preview first; sneaking launches at once, and so does a client that cannot show a preview.
            if (sneaking || !LaunchPreviews.open(level, pos, player)) {
                launch(level, pos, LaunchPreviews.optionsFor(level, pos, player), player);
            }
            return;
        }
        ShipRecord ship = afloat.get();
        if (sneaking) {
            openScreen(player, ship, pos);
            return;
        }
        Outcome out = wheel(player, ship);
        if (!out.ok()) {
            ShipNotices.warn(player, Component.translatable("neroships.notice.not_allowed"), out.status());
        }
    }

    /** Launches the moored hull with its helm at {@code pos} as {@code options} leave it, and tells {@code player}. */
    static void launch(ServerLevel level, BlockPos pos, HullOptions options, ServerPlayer player) {
        // The outcome is told once, when it comes: at once for a small ship, after the last slice for a large one.
        ShipTransfer.Result result = ShipTransfer.launch(level, pos, options, ShipTransfer.StopAt.NONE, player,
                done -> launched(player, done));
        if (result.ok() || result.pending()) {
            LaunchPreviews.end(player);
        }
        if (result.pending()) {
            ShipNotices.info(player, Component.translatable("neroships.notice.launching"), result.message());
        }
    }

    private static void launched(ServerPlayer player, ShipTransfer.Result result) {
        if (player.isRemoved()) {
            return;
        }
        if (result.ok()) {
            ShipNotices.good(player, Component.translatable("neroships.notice.launched"),
                    Component.translatable("neroships.notice.launched.body"));
        } else {
            ShipNotices.warn(player, Component.translatable("neroships.notice.launch_failed"), result.message());
        }
    }

    /** Opens the helm screen for {@code ship}, whose helm is at plot position {@code helm}. */
    public static void openScreen(ServerPlayer player, ShipRecord ship, BlockPos helm) {
        openScreen(player, ship, helm, false);
    }

    /** Opens the helm screen for {@code ship} at plot position {@code at}, on the Star Chart with {@code chart}. */
    public static void openScreen(ServerPlayer player, ShipRecord ship, BlockPos at, boolean chart) {
        ServerLevel level = ShipTransfer.levelOf(player.level().getServer(), ship.dimension());
        int blocks = level == null ? 0 : countBlocks(level, ship);
        MenuOpener.open(player, new SimpleMenuProvider(
                (id, inventory, p) -> new HelmMenu(id, inventory, ship.id(), at.immutable(), blocks, chart),
                Component.translatable("container.neroships.helm")));
        if (player.containerMenu instanceof HelmMenu menu && menu.shipId() == ship.id()) {
            menu.sendView(player);
        }
    }

    /** Takes the wheel, or leaves it when {@code player} already has it. */
    public static Outcome wheel(ServerPlayer player, ShipRecord ship) {
        if (ShipPilots.shipOf(player).filter(id -> id == ship.id()).isPresent()) {
            ShipPilots.release(player);
            return Outcome.ok("neroships.helm.status.left_wheel");
        }
        if (!ShipAccess.mayPilot(player, ship)) {
            return Outcome.denied(player, ship, "neroships.refuse.pilot");
        }
        Optional<ServerPlayer> other = ShipPilots.pilotOf(ship.id());
        if (other.isPresent() && other.get() != player && !ShipAccess.isOperator(player)) {
            return Outcome.no("neroships.refuse.wheel_taken");
        }
        ShipPilots.take(player, ship);
        ShipNotices.info(player, Component.translatable("neroships.notice.at_wheel"),
                Component.translatable(ship.anchored() ? "neroships.notice.at_wheel.anchored"
                        : "neroships.notice.at_wheel.body"));
        return Outcome.ok("neroships.helm.status.at_wheel");
    }

    public static Outcome anchor(ServerPlayer player, ShipRecord ship) {
        if (!ShipAccess.mayAnchor(player, ship)) {
            return Outcome.denied(player, ship, "neroships.refuse.anchor");
        }
        if (ship.anchored()) {
            return Outcome.no("neroships.helm.status.already_anchored");
        }
        ShipSailing.anchor(player.level().getServer(), ship.id());
        return Outcome.ok("neroships.helm.status.anchoring");
    }

    /** Weighs anchor; with nobody at the wheel, {@code player} takes it (a ship nobody steers anchors again). */
    public static Outcome weigh(ServerPlayer player, ShipRecord ship) {
        if (!ShipAccess.mayAnchor(player, ship)) {
            return Outcome.denied(player, ship, "neroships.refuse.anchor");
        }
        MinecraftServer server = player.level().getServer();
        if (ShipPilots.pilotOf(ship.id()).isEmpty()) {
            ShipPilots.take(player, ship);
        }
        ShipSailing.weigh(server, ship.id());
        ShipNotices.info(player, Component.translatable("neroships.notice.weighed"),
                Component.translatable("neroships.notice.weighed.body"));
        return Outcome.ok("neroships.helm.status.weighed");
    }

    public static Outcome moor(ServerPlayer player, ShipRecord ship) {
        if (!ShipAccess.mayMoor(player, ship)) {
            return Outcome.denied(player, ship, "neroships.refuse.moor");
        }
        ShipTransfer.Result result = ShipServer.moor(player.level().getServer(), ship.id(), done -> {
            if (done.ok()) {
                ShipMilestones.record(player.level().getServer(), player.getUUID(), ShipMilestones.FIRST_MOORING);
            }
            if (done.ok() && !player.isRemoved()) {
                ShipNotices.good(player, Component.translatable("neroships.notice.moored"),
                        Component.translatable("neroships.notice.moored.body"));
            }
        });
        if (result.pending()) {
            ShipNotices.info(player, Component.translatable("neroships.notice.mooring"), result.message());
        }
        return new Outcome(result.ok(), result.message());
    }

    public static Outcome claim(ServerPlayer player, ShipRecord ship) {
        ServerLevel level = ShipTransfer.levelOf(player.level().getServer(), ship.dimension());
        if (level == null || !ShipAccess.mayClaim(player, ship, level)) {
            return Outcome.denied(player, ship, ship.crew().owned() ? "neroships.refuse.claim_owned"
                    : "neroships.refuse.claim_land");
        }
        ShipStore.get(level.getServer()).put(ship.withCrew(ship.crew().claimedBy(player.getUUID())));
        Pirates.claimed(level.getServer(), player, ship.id());
        ShipNotices.good(player, Component.translatable("neroships.notice.claimed"),
                Component.translatable("neroships.notice.claimed.body"));
        return Outcome.ok("neroships.helm.status.claimed");
    }

    public static Outcome togglePublicBoarding(ServerPlayer player, ShipRecord ship) {
        if (!ShipAccess.mayManage(player, ship)) {
            return Outcome.no("neroships.refuse.manage");
        }
        boolean on = !ship.crew().publicBoarding();
        ShipStore.get(player.level().getServer()).put(ship.withCrew(ship.crew().withPublicBoarding(on)));
        return Outcome.ok(on ? "neroships.helm.status.boarding_on" : "neroships.helm.status.boarding_off");
    }

    /** Sails in peace or not. Not while she is in a fight: nobody switches out of one. */
    public static Outcome togglePeace(ServerPlayer player, ShipRecord ship) {
        if (!ShipAccess.mayManage(player, ship)) {
            return Outcome.no("neroships.refuse.manage");
        }
        MinecraftServer server = player.level().getServer();
        ShipStore store = ShipStore.get(server);
        boolean on = !store.sea(ship.id()).peaceful();
        if (on && ShipCombat.fighting(server, ship.id())) {
            return Outcome.no("neroships.refuse.peace_fighting");
        }
        store.setSea(ship.id(), store.sea(ship.id()).withPeaceful(on));
        return Outcome.ok(on ? "neroships.helm.status.peace_on" : "neroships.helm.status.peace_off");
    }

    public static Outcome rename(ServerPlayer player, ShipRecord ship, String typed) {
        if (!ShipAccess.mayManage(player, ship)) {
            return Outcome.no("neroships.refuse.manage");
        }
        String name = ShipNames.clean(typed);
        ShipStore.get(player.level().getServer()).put(ship.withName(name));
        return Outcome.ok(name.isEmpty() ? "neroships.helm.status.name_cleared" : "neroships.helm.status.renamed");
    }

    /** The afloat record of ship {@code shipId}, fresh from the store. */
    public static Optional<ShipRecord> afloat(MinecraftServer server, int shipId) {
        return ShipStore.get(server).ship(shipId).filter(r -> r.state() == ShipLifecycle.AFLOAT);
    }

    /** How many blocks ship {@code ship} has (read from its plot). */
    public static int countBlocks(ServerLevel level, ShipRecord ship) {
        int n = 0;
        Cell o = ship.plotOrigin();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = 0; y < ship.size().y(); y++) {
            for (int x = 0; x < ship.size().x(); x++) {
                for (int z = 0; z < ship.size().z(); z++) {
                    if (!level.getBlockState(cursor.set(o.x() + x, o.y() + y, o.z() + z)).isAir()) {
                        n++;
                    }
                }
            }
        }
        return n;
    }
}
