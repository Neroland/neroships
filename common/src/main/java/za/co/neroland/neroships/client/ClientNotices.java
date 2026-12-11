package za.co.neroland.neroships.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerolandcore.client.notify.HudNotification;
import za.co.neroland.nerolandcore.client.notify.NeroNotifications;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.registry.ModItems;

/**
 * Shows a server notice as a card on Core's shared HUD notification stack, with the Ship Helm as its icon. When the
 * player switched Nero notifications off, the notice goes to the action bar instead. Client only.
 */
public final class ClientNotices {

    private static final int INFO = 0xFF52D9F2;
    private static final int GOOD = 0xFF6FE39A;
    private static final int WARN = 0xFFF2C94C;

    private ClientNotices() {
    }

    public static void show(ShipPayloads.ShipNotice notice) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        boolean body = !notice.body().getString().isEmpty();
        if (!NeroNotifications.enabled()) {
            mc.player.sendOverlayMessage(body
                    ? Component.empty().append(notice.title()).append(" - ").append(notice.body())
                    : notice.title());
            return;
        }
        int accent = switch (notice.tone()) {
            case ShipPayloads.ShipNotice.GOOD -> GOOD;
            case ShipPayloads.ShipNotice.WARN -> WARN;
            default -> INFO;
        };
        HudNotification.Builder card = HudNotification.builder(NeroShipsCommon.MOD_ID)
                .title(notice.title())
                .accent(accent)
                .icon(new ItemStack(ModItems.SHIP_HELM.get()));
        if (body) {
            card.body(notice.body());
        }
        NeroNotifications.post(card.build());
    }
}
