package za.co.neroland.neroships.client;

import net.minecraft.client.Minecraft;

import za.co.neroland.neroships.network.ShipPayloads;

/** The latest helm view, route and ferry settings for the open helm screen. Client only; memory only. */
public final class ClientHelm {

    private static volatile ShipPayloads.HelmView view;
    private static volatile ShipPayloads.HelmRoute route;
    private static volatile ShipPayloads.HelmFerry ferry;
    private static volatile ShipPayloads.HelmStars stars;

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

    public static void receive(ShipPayloads.HelmFerry next) {
        ferry = next;
        if (Minecraft.getInstance().gui.screen() instanceof HelmScreen screen) {
            screen.onFerry(next);
        }
    }

    public static void receive(ShipPayloads.HelmStars next) {
        stars = next;
        if (Minecraft.getInstance().gui.screen() instanceof HelmScreen screen) {
            screen.onStars(next);
        }
    }

    /** Where the Star Drives reach for helm menu {@code containerId}, or null without one aboard. */
    public static ShipPayloads.HelmStars stars(int containerId) {
        ShipPayloads.HelmStars s = stars;
        return s != null && s.containerId() == containerId ? s : null;
    }

    /** The ferry settings for helm menu {@code containerId}, or null when this player may not see them. */
    public static ShipPayloads.HelmFerry ferry(int containerId) {
        ShipPayloads.HelmFerry f = ferry;
        return f != null && f.containerId() == containerId ? f : null;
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
        ferry = null;
        stars = null;
    }
}
