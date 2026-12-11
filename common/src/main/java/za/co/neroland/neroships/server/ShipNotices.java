package za.co.neroland.neroships.server;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.neroships.network.ShipNetwork;
import za.co.neroland.neroships.network.ShipPayloads;

/**
 * One-shot notices for one player: a card on Core's shared HUD notification stack (drawn by the client), or the action
 * bar for a client without NeroShips' channel. The text is for that player alone and is never logged.
 */
public final class ShipNotices {

    private ShipNotices() {
    }

    public static void info(ServerPlayer player, Component title, Component body) {
        send(player, title, body, ShipPayloads.ShipNotice.INFO);
    }

    public static void good(ServerPlayer player, Component title, Component body) {
        send(player, title, body, ShipPayloads.ShipNotice.GOOD);
    }

    public static void warn(ServerPlayer player, Component title, Component body) {
        send(player, title, body, ShipPayloads.ShipNotice.WARN);
    }

    /** A refusal: "Not allowed" with the reason. */
    public static void refused(ServerPlayer player, String reasonKey) {
        warn(player, Component.translatable("neroships.notice.not_allowed"), Component.translatable(reasonKey));
    }

    public static void send(ServerPlayer player, Component title, Component body, int tone) {
        if (player == null) {
            return;
        }
        Component b = body == null ? Component.empty() : body;
        if (!ShipNetwork.send(player, new ShipPayloads.ShipNotice(title, b, tone))) {
            player.sendOverlayMessage(b.getString().isEmpty() ? title : Component.empty().append(title)
                    .append(Component.literal(" - ")).append(b));
        }
    }
}
