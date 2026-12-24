package za.co.neroland.neroships.client;

import net.minecraft.client.Minecraft;

import za.co.neroland.neroships.network.ShipPayloads;

/** The latest helm view and route for the open helm screen. Client only; memory only. */
public final class ClientHelm {

    private static volatile ShipPayloads.HelmView view;
    private static volatile ShipPayloads.HelmRoute route;

    private ClientHelm() {
    }

    public static void receive(ShipPayloads.HelmView next) {
        view = next;
        if (Minecraft.getInstance().gui.screen() instanceof HelmScreen screen) {
            screen.onView(next);
        }
    }

    public static void receive(ShipPayloads.HelmRoute next) {
        route = next;
        if (Minecraft.getInstance().gui.screen() instanceof HelmScreen screen) {
            screen.onRoute(next);
        }
    }

    /** The route for helm menu {@code containerId}, or null when this player may not see it. */
    public static ShipPayloads.HelmRoute route(int containerId) {
        ShipPayloads.HelmRoute r = route;
        return r != null && r.containerId() == containerId ? r : null;
    }

    /** The view for helm menu {@code containerId}, or null. */
    public static ShipPayloads.HelmView view(int containerId) {
        ShipPayloads.HelmView v = view;
        return v != null && v.containerId() == containerId ? v : null;
    }

    public static void clear() {
        view = null;
        route = null;
    }
}
