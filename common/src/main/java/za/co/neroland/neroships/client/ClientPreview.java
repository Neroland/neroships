package za.co.neroland.neroships.client;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;

import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.platform.Services;

/** The launch preview the server last sent this player, if one is open. Client only; memory only. */
public final class ClientPreview {

    private static ShipPayloads.LaunchView view;
    private static List<PreviewLines.Line> lines = List.of();
    private static ClientLevel level;

    private ClientPreview() {
    }

    /** The open preview, or null. */
    public static ShipPayloads.LaunchView view() {
        return view;
    }

    static List<PreviewLines.Line> lines() {
        return lines;
    }

    static void receive(ShipPayloads.LaunchView next) {
        Minecraft mc = Minecraft.getInstance();
        view = next;
        lines = PreviewLines.of(next);
        level = mc.level;
        if (mc.gui.screen() instanceof PreviewScreen screen) {
            screen.onView();
        } else if (next.show() && mc.gui.screen() == null) {
            setScreen(mc, new PreviewScreen());
        }
    }

    /** The preview is over: nothing is drawn any more, and its panel closes. */
    static void end() {
        view = null;
        lines = List.of();
        level = null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof PreviewScreen) {
            setScreen(mc, null);
        }
    }

    /** Each client tick: a preview does not outlive its world. */
    static void tick() {
        if (view != null && Minecraft.getInstance().level != level) {
            end();
        }
    }

    static void send(int op, int side, int amount) {
        Services.NETWORK.sendToServer(new ShipPayloads.PreviewAction(op, side, amount));
    }

    static void setScreen(Minecraft mc, Screen screen) {
        //? if >=26.2 {
        mc.gui.setScreen(screen);
        //?} else {
        /*mc.setScreen(screen);
        *///?}
    }
}
