package za.co.neroland.neroships.client;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerolandcore.client.notify.NeroNotifications;

import za.co.neroland.neroships.NeroShipsCommon;
import za.co.neroland.neroships.network.ShipPayloads;
import za.co.neroland.neroships.ship.berth.BerthState;
import za.co.neroland.neroships.ship.motion.Compass;
import za.co.neroland.neroships.ship.motion.Flight;
import za.co.neroland.neroships.ship.motion.Throttle;

/**
 * The pilot panel: a steady card in the notification corner while this player has the wheel, with the bow's compass
 * point and bearing, the speed, the telegraph step, the anchor, and the ship's weight and draft (or a warning when it
 * is overloaded); below them the next stop of the route and the way to it, and the berth it is near.
 * Its room is reserved on Core's notification stack
 * ({@link NeroNotifications#reserve}), so notices stack below it instead of over it. Each loader draws it from one HUD
 * layer ({@link #render}). Client only; memory only.
 */
public final class PilotPanel {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(NeroShipsCommon.MOD_ID, "pilot_panel");

    private static final int MARGIN = 4;
    private static final int WIDTH = 132;
    private static final int LINE = 10;
    private static final int HEIGHT = 6 + 6 * LINE;
    /** Added below on a course: a rule, the stop's name, and the way to it. */
    private static final int COURSE_HEIGHT = 3 + 2 * LINE;
    /** Added below when the ship is near a berth: a rule, its name and state, and the way still to go. */
    private static final int BERTH_HEIGHT = 3 + 3 * LINE;
    /** Added below for a ship with Lift Drives: a rule, her height, the room under her and the drives' charge. */
    private static final int FLIGHT_HEIGHT = 3 + 3 * LINE;
    /** Added below for a ship with Deck Cannons: a rule and her loaded guns to each side. */
    private static final int GUNS_HEIGHT = 3 + LINE;
    /** The drives' charge below which the panel warns, in percent. */
    private static final int LOW_ENERGY = (int) (Flight.LOW_ENERGY * 100);
    /** Room for a line: the width less the text's left inset and a right margin. */
    private static final int TEXT_ROOM = WIDTH - 7 - 4;
    /** Bottom of the vanilla status-effect icons in the top-right corner. */
    private static final int EFFECTS_BOTTOM = 52;
    private static final int PANEL = 0xFF0D1322;
    private static final int EDGE = 0xFF26344F;
    private static final int ACCENT = 0xFF52D9F2;
    private static final int TEXT = 0xFFE6F2FF;
    private static final int SUBTLE = 0xFF93A4BF;
    private static final int WARN = 0xFFF2C94C;

    private static volatile ShipPayloads.PilotHud hud;
    private static volatile int bottom;
    private static NeroNotifications.Corner reservedCorner;

    private PilotPanel() {
    }

    /** The server's latest panel; cleared when this player leaves the wheel. */
    public static void update(ShipPayloads.PilotHud next) {
        hud = next;
    }

    public static void clear() {
        hud = null;
        bottom = 0;
    }

    /** The HUD layer. */
    public static void render(GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        ShipPayloads.PilotHud h = hud;
        NeroNotifications.Corner corner = NeroNotifications.corner();
        if (corner != reservedCorner) {
            reservedCorner = corner;
            NeroNotifications.reserve(ID, corner, () -> bottom);
        }
        if (h == null || mc.player == null || ClientShips.pilotShip() != h.shipId() || mc.gui.hud.isHidden()) {
            bottom = 0;
            return;
        }
        boolean right = corner == NeroNotifications.Corner.TOP_RIGHT;
        int y = MARGIN;
        if (right && !mc.player.getActiveEffects().isEmpty()) {
            y = EFFECTS_BOTTOM;
        }
        int x = right ? graphics.guiWidth() - MARGIN - WIDTH : MARGIN;
        ShipPayloads.BerthGuide berth = ClientBerths.guide(h.shipId());
        int height = berth == null ? HEIGHT : HEIGHT + BERTH_HEIGHT - (showsWay(berth) ? 0 : LINE)
                + (showsRise(berth) ? LINE : 0);
        if (h.course().set()) {
            height += COURSE_HEIGHT;
        }
        if (h.flight().set()) {
            height += FLIGHT_HEIGHT;
        }
        if (h.guns().set()) {
            height += GUNS_HEIGHT;
        }
        bottom = y + height;
        graphics.fill(x, y, x + WIDTH, y + height, PANEL);
        graphics.fill(x, y, x + WIDTH, y + 1, EDGE);
        graphics.fill(x, y + height - 1, x + WIDTH, y + height, EDGE);
        graphics.fill(x + WIDTH - 1, y, x + WIDTH, y + height, EDGE);
        graphics.fill(x, y, x + 2, y + height, ACCENT);
        Font font = mc.font;
        int tx = x + 7;
        int ty = y + 4;
        line(graphics, font, Component.translatable("neroships.pilot.panel.title"), tx, ty, ACCENT);
        ty += LINE;
        double bearing = h.bearing();
        line(graphics, font, Component.translatable("neroships.pilot.panel.heading",
                Component.translatable(Compass.pointKey(bearing)),
                String.format(Locale.ROOT, "%03d", (int) Math.round(bearing) % 360)), tx, ty, TEXT);
        ty += LINE;
        line(graphics, font, Component.translatable("neroships.pilot.panel.speed",
                String.format(Locale.ROOT, "%.1f", h.speed())), tx, ty, TEXT);
        ty += LINE;
        line(graphics, font, Component.translatable("neroships.pilot.panel.throttle",
                Component.translatable(Throttle.byOrdinal(h.throttle()).langKey())), tx, ty, TEXT);
        ty += LINE;
        String anchorKey = switch (h.anchor()) {
            case ShipPayloads.PilotHud.ANCHORED -> "neroships.pilot.panel.anchored";
            case ShipPayloads.PilotHud.ANCHORING -> "neroships.pilot.panel.anchoring";
            default -> "neroships.pilot.panel.under_way";
        };
        line(graphics, font, Component.translatable(anchorKey), tx, ty,
                h.anchor() == ShipPayloads.PilotHud.UNDER_WAY ? SUBTLE : WARN);
        ty += LINE;
        ShipPayloads.ShipBuoy buoy = buoyOf(h.shipId());
        if (buoy == null) {
            line(graphics, font, Component.translatable("neroships.pilot.panel.weighing"), tx, ty, SUBTLE);
        } else if (buoy.sinking()) {
            line(graphics, font, Component.translatable("neroships.pilot.panel.sinking",
                    String.format(Locale.ROOT, "%.0f", buoy.flood())), tx, ty, WARN);
        } else if (buoy.flooding()) {
            line(graphics, font, Component.translatable("neroships.pilot.panel.flooding",
                    String.format(Locale.ROOT, "%.0f", buoy.flood())), tx, ty, WARN);
        } else if (buoy.overloaded()) {
            line(graphics, font, Component.translatable("neroships.pilot.panel.overloaded",
                    String.format(Locale.ROOT, "%.0f", buoy.tonnes())), tx, ty, WARN);
        } else {
            line(graphics, font, Component.translatable("neroships.pilot.panel.weight",
                    String.format(Locale.ROOT, "%.0f", buoy.tonnes()),
                    String.format(Locale.ROOT, "%.1f", buoy.draft())), tx, ty, SUBTLE);
        }
        ty += LINE;
        if (h.flight().set()) {
            graphics.fill(tx, ty, x + WIDTH - 5, ty + 1, EDGE);
            flight(graphics, font, h.flight(), tx, ty + 3);
            ty += FLIGHT_HEIGHT;
        }
        if (h.guns().set()) {
            graphics.fill(tx, ty, x + WIDTH - 5, ty + 1, EDGE);
            boolean ready = h.guns().port() + h.guns().starboard() > 0;
            line(graphics, font, Component.translatable("neroships.pilot.panel.guns", h.guns().port(),
                    h.guns().starboard()), tx, ty + 3, ready ? TEXT : SUBTLE);
            ty += GUNS_HEIGHT;
        }
        if (h.course().set()) {
            graphics.fill(tx, ty, x + WIDTH - 5, ty + 1, EDGE);
            course(graphics, font, h.course(), bearing, tx, ty + 3);
            ty += COURSE_HEIGHT;
        }
        if (berth != null) {
            graphics.fill(tx, ty, x + WIDTH - 5, ty + 1, EDGE);
            berth(graphics, font, berth, tx, ty + 3);
        }
    }

    /** The keel's height, what is under it, and what the drives have left. */
    private static void flight(GuiGraphicsExtractor graphics, Font font, ShipPayloads.PilotFlight f, int x, int y) {
        line(graphics, font, Component.translatable("neroships.pilot.panel.altitude", f.altitude()), x, y, TEXT);
        Component under = switch (f.phase()) {
            case WATER -> Component.translatable("neroships.pilot.panel.on_water");
            case LANDED -> Component.translatable("neroships.pilot.panel.landed");
            case AIRBORNE -> f.clearance() < 0 ? Component.translatable("neroships.pilot.panel.clear_below")
                    : Component.translatable("neroships.pilot.panel.clearance", f.clearance());
        };
        line(graphics, font, under, x, y + LINE, f.phase() == Flight.Phase.AIRBORNE ? TEXT : SUBTLE);
        line(graphics, font, Component.translatable("neroships.pilot.panel.lift", f.energy(), f.lift()), x,
                y + 2 * LINE, f.energy() <= LOW_ENERGY ? WARN : SUBTLE);
    }

    /** The next stop: its name, how far, in which direction, and how far off the bow it lies. */
    private static void course(GuiGraphicsExtractor graphics, Font font, ShipPayloads.PilotCourse c, double bearing,
            int x, int y) {
        Component name = c.name().isEmpty() ? Component.translatable("neroships.pilot.panel.berth")
                : Component.literal(c.name());
        line(graphics, font, Component.translatable("neroships.pilot.panel.course", name), x, y, ACCENT);
        if (!c.world().isEmpty()) {
            Component world = Component.translatable(c.world());
            line(graphics, font, c.climb() < 0 ? world
                    : c.climb() == 0 ? Component.translatable("neroships.pilot.panel.course.leave", world)
                    : Component.translatable("neroships.pilot.panel.course.climb", c.climb(), world), x, y + LINE,
                    c.climb() < 0 ? SUBTLE : TEXT);
            return;
        }
        int turn = (int) Math.round(Compass.turn(bearing, c.bearing()));
        Component way = Component.translatable("neroships.helm.route.way",
                String.format(Locale.ROOT, "%,d", Math.round(c.distance())),
                Component.translatable(Compass.pointKey(c.bearing())));
        line(graphics, font, turn == 0 ? way : Component.translatable("neroships.pilot.panel.course.way", way,
                Component.translatable(turn < 0 ? "neroships.pilot.panel.berth.port"
                        : "neroships.pilot.panel.berth.starboard", Math.abs(turn) + "°")), x, y + LINE, TEXT);
    }

    /** The berth the ship is near: its name, its state, and how far ahead or astern, to which side and how to turn. */
    private static void berth(GuiGraphicsExtractor graphics, Font font, ShipPayloads.BerthGuide b, int x, int y) {
        line(graphics, font, b.name().isEmpty() ? Component.translatable("neroships.pilot.panel.berth")
                : Component.literal(b.name()), x, y, ACCENT);
        line(graphics, font, Component.translatable(b.state().key()), x, y + LINE, BerthLines.colour(b.state()));
        if (!showsWay(b)) {
            return;
        }
        int ahead = Math.round(b.ahead());
        int side = Math.round(b.side());
        int turn = Math.round(b.turn());
        Component along = Component.translatable(ahead < 0 ? "neroships.pilot.panel.berth.astern"
                : "neroships.pilot.panel.berth.ahead", Math.abs(ahead));
        Component across = Component.translatable(side < 0 ? "neroships.pilot.panel.berth.port"
                : "neroships.pilot.panel.berth.starboard", Math.abs(side));
        Component way = turn == 0 ? Component.translatable("neroships.pilot.panel.berth.way_square", along, across)
                : Component.translatable("neroships.pilot.panel.berth.way", along, across,
                        Component.translatable(turn < 0 ? "neroships.pilot.panel.berth.turn_port"
                                : "neroships.pilot.panel.berth.turn_starboard", Math.abs(turn)));
        line(graphics, font, way, x, y + 2 * LINE, TEXT);
        if (showsRise(b)) {
            int up = Math.round(b.up());
            line(graphics, font, Component.translatable(up < 0 ? "neroships.pilot.panel.berth.down"
                    : "neroships.pilot.panel.berth.up", Math.abs(up)), x, y + 3 * LINE, TEXT);
        }
    }

    /** Whether the panel says how far to climb or descend to a tower berth. */
    private static boolean showsRise(ShipPayloads.BerthGuide b) {
        return showsWay(b) && Math.round(b.up()) != 0;
    }

    /** Whether the panel gives the way to the berth: not once docked, nor for a berth too small for the ship. */
    private static boolean showsWay(ShipPayloads.BerthGuide b) {
        return b.state() != BerthState.TOO_LARGE && b.state() != BerthState.DOCKED;
    }

    /** One line, shrunk or cut to the panel's width so a long value never runs past its edge. */
    private static void line(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int color) {
        HelmStyle.fitted(graphics, font, text.getString(), x, y, TEXT_ROOM, color, HelmStyle.Align.LEFT);
    }

    private static ShipPayloads.ShipBuoy buoyOf(int shipId) {
        for (ClientShips.Ship ship : ClientShips.ships()) {
            if (ship.id() == shipId) {
                return ship.buoy();
            }
        }
        return null;
    }
}
