package za.co.neroland.neroships.menu;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.neroships.network.ShipNetwork;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.server.Ferries;
import za.co.neroland.neroships.server.ShipAccess;
import za.co.neroland.neroships.server.ShipBuoyancy;
import za.co.neroland.neroships.server.ShipCombat;
import za.co.neroland.neroships.server.ShipHelm;
import za.co.neroland.neroships.server.ShipPilots;
import za.co.neroland.neroships.server.ShipSailing;
import za.co.neroland.neroships.server.StarTravel;
import za.co.neroland.neroships.server.Voyages;
import za.co.neroland.neroships.ship.ShipRecord;
import za.co.neroland.neroships.ship.crew.Role;
import za.co.neroland.neroships.ship.crew.ShipCrew;
import za.co.neroland.neroships.ship.storage.ShipStore;

/**
 * The helm screen's menu. It holds no items: the screen shows a {@link ShipPayloads.HelmView} the server builds for
 * each viewer (when it opens, after each change, and every {@value #REFRESH_TICKS} ticks while it is open), and every
 * button ({@link #clickMenuButton}) and edit ({@link #edit}) is re-checked on the server: the menu is still open and
 * valid (the ship afloat, its helm in the player's reach), the player's rights ({@link ShipAccess}), and a rate
 * limit of {@value #ACTIONS_PER_SECOND} actions a second. Names on the lists are resolved when the view is built
 * and never stored.
 */
public class HelmMenu extends AbstractContainerMenu {

    public static final int BUTTON_ANCHOR = 0;
    public static final int BUTTON_WEIGH = 1;
    public static final int BUTTON_MOOR = 2;
    public static final int BUTTON_WHEEL = 3;
    public static final int BUTTON_CLAIM = 4;
    public static final int BUTTON_BOARDING = 5;
    public static final int BUTTON_PEACE = 6;

    /** Most actions (buttons and edits) a viewer's menu accepts per second. */
    public static final int ACTIONS_PER_SECOND = 8;
    /** Ticks between view refreshes while the screen is open. */
    public static final int REFRESH_TICKS = 10;
    /** Extra reach past the player's block interaction range before the menu closes. */
    private static final double REACH_BUFFER = 4.0;

    private final int shipId;
    private final BlockPos helm;
    /** Whether the screen was opened from a Chart Table, so it shows the Star Chart first. */
    private final boolean chart;
    private final int blocks;
    private Component status = Component.empty();
    private long windowStart;
    private int inWindow;

    /** The client's menu (the view arrives by payload). */
    public HelmMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, 0, BlockPos.ZERO, 0, false);
    }

    /**
     * The server's menu for ship {@code shipId}, opened at plot position {@code helm}: her helm, or with {@code chart}
     * a Chart Table aboard.
     */
    public HelmMenu(int containerId, Inventory inventory, int shipId, BlockPos helm, int blocks, boolean chart) {
        super(ModMenus.HELM.get(), containerId);
        this.shipId = shipId;
        this.helm = helm;
        this.chart = chart;
        this.blocks = blocks;
    }

    public int shipId() {
        return shipId;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return true;
        }
        if (!serverPlayer.isAlive() || shipId == 0) {
            return false;
        }
        Optional<ShipRecord> ship = ShipHelm.afloat(serverPlayer.level().getServer(), shipId);
        return ship.isPresent()
                && serverPlayer.level().dimension().identifier().toString().equals(ship.get().dimension())
                && serverPlayer.isWithinBlockInteractionRange(helm, REACH_BUFFER);
    }

    private boolean charge() {
        long now = System.nanoTime();
        if (now - windowStart >= 1_000_000_000L) {
            windowStart = now;
            inWindow = 0;
        }
        return ++inWindow <= ACTIONS_PER_SECOND;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer sp) || !stillValid(sp) || !charge()) {
            return false;
        }
        MinecraftServer server = sp.level().getServer();
        Optional<ShipRecord> found = ShipHelm.afloat(server, shipId);
        if (found.isEmpty()) {
            return false;
        }
        ShipRecord ship = found.get();
        ShipHelm.Outcome out = switch (id) {
            case BUTTON_ANCHOR -> ShipHelm.anchor(sp, ship);
            case BUTTON_WEIGH -> ShipHelm.weigh(sp, ship);
            case BUTTON_MOOR -> ShipHelm.moor(sp, ship);
            case BUTTON_WHEEL -> ShipHelm.wheel(sp, ship);
            case BUTTON_CLAIM -> ShipHelm.claim(sp, ship);
            case BUTTON_BOARDING -> ShipHelm.togglePublicBoarding(sp, ship);
            case BUTTON_PEACE -> ShipHelm.togglePeace(sp, ship);
            default -> null;
        };
        if (out == null) {
            return false;
        }
        status = out.status();
        refreshShip(server, shipId);
        return true;
    }

    /** Serverbound {@link ShipPayloads.HelmEdit}: one rename, list edit or route change on the sender's open helm screen. */
    public static void edit(ShipPayloads.HelmEdit p, ServerPlayer sender) {
        if (!(sender.containerMenu instanceof HelmMenu menu) || menu.containerId != p.containerId()
                || !menu.stillValid(sender) || !menu.charge()) {
            return;
        }
        MinecraftServer server = sender.level().getServer();
        Optional<ShipRecord> found = ShipHelm.afloat(server, menu.shipId);
        if (found.isEmpty()) {
            return;
        }
        ShipRecord ship = found.get();
        ShipHelm.Outcome out;
        if (p.op() == ShipPayloads.HelmEdit.RENAME) {
            out = ShipHelm.rename(sender, ship, p.text());
        } else if (p.op() == ShipPayloads.HelmEdit.FERRY_OPEN || p.op() == ShipPayloads.HelmEdit.FERRY_FARE
                || p.op() == ShipPayloads.HelmEdit.FERRY_PAYEE) {
            out = Ferries.edit(sender, ship, p.op(), p.index());
        } else if (p.op() == ShipPayloads.HelmEdit.STAR_GO || p.op() == ShipPayloads.HelmEdit.STAR_STAY) {
            out = StarTravel.edit(sender, ship, p.op(), p.text());
        } else if (p.op() >= ShipPayloads.HelmEdit.SET_HOME) {
            out = Voyages.edit(sender, ship, p.op(), p.index());
        } else if (!ShipAccess.mayManage(sender, ship)) {
            out = new ShipHelm.Outcome(false, Component.translatable("neroships.refuse.manage"));
        } else {
            out = editList(server, ship, p);
        }
        menu.status = out.status();
        refreshShip(server, menu.shipId);
    }

    private static ShipHelm.Outcome editList(MinecraftServer server, ShipRecord ship, ShipPayloads.HelmEdit p) {
        ShipCrew crew = ship.crew();
        switch (p.op()) {
            case ShipPayloads.HelmEdit.ADD_CAPTAIN, ShipPayloads.HelmEdit.ADD_CREW -> {
                ServerPlayer target = server.getPlayerList().getPlayerByName(p.text().trim());
                if (target == null) {
                    return new ShipHelm.Outcome(false, Component.translatable("neroships.helm.status.not_online"));
                }
                Role role = p.op() == ShipPayloads.HelmEdit.ADD_CAPTAIN ? Role.CAPTAIN : Role.CREW;
                ShipCrew.Change change = crew.with(target.getUUID(), role);
                if (change.outcome() == ShipCrew.Outcome.ADDED) {
                    ShipStore.get(server).put(ship.withCrew(change.crew()));
                }
                String key = switch (change.outcome()) {
                    case ADDED -> role == Role.CAPTAIN ? "neroships.helm.status.captain_added"
                            : "neroships.helm.status.crew_added";
                    case ALREADY -> "neroships.helm.status.already";
                    case FULL -> "neroships.helm.status.full";
                    case IS_OWNER -> "neroships.helm.status.is_owner";
                };
                return new ShipHelm.Outcome(change.outcome() == ShipCrew.Outcome.ADDED, Component.translatable(key));
            }
            case ShipPayloads.HelmEdit.REMOVE_CAPTAIN, ShipPayloads.HelmEdit.REMOVE_CREW -> {
                List<UUID> list = p.op() == ShipPayloads.HelmEdit.REMOVE_CAPTAIN ? crew.captains() : crew.crew();
                if (p.index() < 0 || p.index() >= list.size()) {
                    return new ShipHelm.Outcome(false, Component.empty());
                }
                ShipStore.get(server).put(ship.withCrew(crew.without(list.get(p.index()))));
                return new ShipHelm.Outcome(true, Component.translatable("neroships.helm.status.removed"));
            }
            default -> {
                return new ShipHelm.Outcome(false, Component.empty());
            }
        }
    }

    /** Sends every open helm screen of ship {@code shipId} its fresh view. */
    public static void refreshShip(MinecraftServer server, int shipId) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.containerMenu instanceof HelmMenu menu && menu.shipId == shipId) {
                menu.sendView(p);
            }
        }
    }

    /** Every {@value #REFRESH_TICKS} ticks: refreshes every open helm screen (the anchor, the wheel, the lists). */
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % REFRESH_TICKS != 0) {
            return;
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.containerMenu instanceof HelmMenu menu && menu.shipId != 0) {
                menu.sendView(p);
            }
        }
    }

    /** Builds and sends {@code viewer}'s view of this menu's ship. */
    public void sendView(ServerPlayer viewer) {
        MinecraftServer server = viewer.level().getServer();
        Optional<ShipRecord> found = ShipHelm.afloat(server, shipId);
        if (found.isEmpty()) {
            return;
        }
        ShipRecord ship = found.get();
        ShipCrew crew = ship.crew();
        boolean op = ShipAccess.isOperator(viewer);
        Role role = crew.roleOf(viewer.getUUID());
        boolean manage = ShipAccess.mayManage(viewer, ship);
        int flags = 0;
        if (crew.owned()) {
            flags |= ShipPayloads.HelmView.OWNED;
        }
        if (crew.publicBoarding()) {
            flags |= ShipPayloads.HelmView.PUBLIC_BOARDING;
        }
        //? if >=1.21.6 {
        if (ShipCombat.dangerous(viewer.level())) {
        //?} else {
        /*if (ShipCombat.dangerous(viewer.serverLevel())) {
        *///?}
            flags |= ShipPayloads.HelmView.DANGEROUS_SEAS;
        }
        if (ShipStore.get(server).sea(ship.id()).peaceful()) {
            flags |= ShipPayloads.HelmView.PEACEFUL;
        }
        if (ship.anchored()) {
            flags |= ShipPayloads.HelmView.ANCHORED;
        } else if (ShipSailing.anchoring(ship)) {
            flags |= ShipPayloads.HelmView.ANCHORING;
        }
        Optional<ServerPlayer> pilot = ShipPilots.pilotOf(ship.id());
        if (pilot.isPresent()) {
            flags |= ShipPayloads.HelmView.PILOTED;
            if (pilot.get() == viewer) {
                flags |= ShipPayloads.HelmView.YOU_PILOT;
            }
        }
        if (ShipAccess.mayPilot(viewer, ship)) {
            flags |= ShipPayloads.HelmView.CAN_COMMAND;
        }
        if (manage) {
            flags |= ShipPayloads.HelmView.CAN_MANAGE;
        }
        //? if >=1.21.6 {
        if (!crew.owned() && ShipAccess.mayClaim(viewer, ship, viewer.level())) {
        //?} else {
        /*// Before 1.21.6 a server player's level is typed as Level.
        if (!crew.owned() && ShipAccess.mayClaim(viewer, ship, viewer.serverLevel())) {
        *///?}
            flags |= ShipPayloads.HelmView.CAN_CLAIM;
        }
        ShipBuoyancy.State buoy = ShipBuoyancy.known(ship.id());
        float tonnes = buoy == null ? 0f : (float) buoy.tonnes();
        float draft = buoy == null ? 0f : (float) buoy.draft();
        if (buoy != null && buoy.overloaded()) {
            flags |= ShipPayloads.HelmView.OVERLOADED;
        }
        if (buoy != null && buoy.flooding()) {
            flags |= ShipPayloads.HelmView.FLOODING;
        }
        if (buoy != null && buoy.sinking()) {
            flags |= ShipPayloads.HelmView.SINKING;
        }
        String owner = crew.owner().isPresent() && (op || role != Role.NONE)
                ? nameOf(server, crew.owner().get()) : "";
        List<String> captains = manage ? names(server, crew.captains()) : List.of();
        List<String> hands = manage ? names(server, crew.crew()) : List.of();
        ShipNetwork.send(viewer, new ShipPayloads.HelmView(containerId, ship.id(), ship.name(), flags, role.ordinal(),
                blocks, ship.size(), tonnes, draft, owner, captains, hands, status));
        if (Voyages.maySee(viewer, ship)) {
            ShipNetwork.send(viewer, Voyages.view(server, ship, containerId));
            ShipNetwork.send(viewer, Ferries.view(server, ship, containerId, viewer));
            if (StarTravel.fitted(ship)) {
                ShipNetwork.send(viewer, StarTravel.view(viewer, ship, containerId, chart));
            }
        }
    }

    private static List<String> names(MinecraftServer server, List<UUID> ids) {
        List<String> out = new ArrayList<>(ids.size());
        for (UUID id : ids) {
            out.add(nameOf(server, id));
        }
        return out;
    }

    /** A player's current name, for display now only: online first, else the server's name cache. Never stored. */
    private static String nameOf(MinecraftServer server, UUID id) {
        ServerPlayer online = server.getPlayerList().getPlayer(id);
        if (online != null) {
            return online.getGameProfile().name();
        }
        try {
            //? if >=1.21.10 {
            return server.services().nameToIdCache().get(id).map(n -> n.name()).orElse("?");
            //?} else {
            /*// On 1.21.8 and older the name cache is the server's profile cache.
            net.minecraft.server.players.GameProfileCache cache = server.getProfileCache();
            return cache == null ? "?" : cache.get(id).map(p -> p.getName()).orElse("?");
            *///?}
        } catch (RuntimeException e) {
            return "?";
        }
    }
}
