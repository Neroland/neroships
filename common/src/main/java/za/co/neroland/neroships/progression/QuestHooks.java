package za.co.neroland.neroships.progression;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerolandcore.event.CoreEvents;
import za.co.neroland.nerolandcore.progression.GateScope;
import za.co.neroland.nerolandcore.progression.ProgressionGates;
import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.registry.ModItems;
import za.co.neroland.neroships.server.ShipNotices;

/**
 * The <b>hook gate</b> a quest mod opens when a player finishes the quest that rewards it
 * ({@code data/neroships/neroland_gates/hook/starter_rigging.json}, named by the pack's {@code mod_hook} reward).
 * NeroShips never imports the quest mod: it only hears Core's progression events.
 *
 * <p>{@code neroships:hook/starter_rigging} hands the player a small bundle of new items (rope coils and canvas
 * bolts), then closes the gate again to re-arm it. A hook that opened while the player was offline is delivered on
 * their next login, detected from the server tick.
 *
 * <p><b>Privacy:</b> the change's target is the player's UUID string, used only to find the online player and to
 * close the gate; never logged or broadcast. The online set kept for join detection is session memory, holds UUIDs
 * only, and is dropped when the server changes.
 */
public final class QuestHooks {

    public static final Identifier STARTER_RIGGING =
            Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, "hook/starter_rigging");

    /** What the bundle holds. */
    public static final int ROPE_COILS = 6;
    public static final int CANVAS_BOLTS = 3;

    private static final int JOIN_SWEEP_INTERVAL = 20;

    private static volatile @Nullable MinecraftServer server;
    private static final Set<UUID> ONLINE = new HashSet<>();
    private static @Nullable MinecraftServer sweptServer;
    private static boolean listening;

    private QuestHooks() {
    }

    /** Registers the progression listener; called once from common init. */
    public static synchronized void init() {
        if (listening) {
            return;
        }
        listening = true;
        CoreEvents.onProgression(change -> {
            if (!change.open() || change.scope() != GateScope.PLAYER || !STARTER_RIGGING.equals(change.gate())) {
                return;
            }
            MinecraftServer running = server;
            if (running == null) {
                return;
            }
            UUID id;
            try {
                id = UUID.fromString(change.target());
            } catch (IllegalArgumentException e) {
                return;
            }
            ServerPlayer player = running.getPlayerList().getPlayer(id);
            if (player == null) {
                return;
            }
            give(player);
            ProgressionGates.close(running, id, STARTER_RIGGING);
        });
    }

    /** Server tick: remember the server and, once a second, deliver pending hooks to players who just logged in. */
    public static void tick(MinecraftServer running) {
        server = running;
        if (running.getTickCount() % JOIN_SWEEP_INTERVAL != 0) {
            return;
        }
        if (sweptServer != running) {
            ONLINE.clear();
            sweptServer = running;
        }
        Set<UUID> now = new HashSet<>();
        for (ServerPlayer player : running.getPlayerList().getPlayers()) {
            now.add(player.getUUID());
            if (ONLINE.add(player.getUUID()) && ProgressionGates.isOpen(player, STARTER_RIGGING)) {
                give(player);
                ProgressionGates.close(player, STARTER_RIGGING);
            }
        }
        ONLINE.retainAll(now);
    }

    /** The server is stopping: forget it and the online set. */
    public static void stopping() {
        server = null;
        ONLINE.clear();
        sweptServer = null;
    }

    /** Drops one player from the online set (erasure). */
    public static void forget(UUID player) {
        ONLINE.remove(player);
    }

    static void give(ServerPlayer player) {
        place(player, new ItemStack(ModItems.item("rope_coil"), ROPE_COILS));
        place(player, new ItemStack(ModItems.item("canvas_bolt"), CANVAS_BOLTS));
        ShipNotices.good(player, Component.translatable("neroships.notice.starter_rigging"),
                Component.translatable("neroships.notice.starter_rigging.body"));
    }

    private static void place(ServerPlayer player, ItemStack stack) {
        //? if >=26.3 {
        player.getInventory().placeItemBackInInventory(stack, net.minecraft.util.Prediction.SERVER_ONLY);
        //?} else {
        /*// Before 26.3 the one-argument form sends the slot to the client itself.
        player.getInventory().placeItemBackInInventory(stack);
        *///?}
    }
}
