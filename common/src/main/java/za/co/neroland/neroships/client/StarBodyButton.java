package za.co.neroland.neroships.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import za.co.neroland.neroships.ship.star.StarChart;

/**
 * A world on the helm screen's Star Chart: a disc to pick with the mouse or the keyboard. The rings, the stars nobody
 * lands on and the names are drawn by {@link #sky} and {@link #names}, under and over the discs.
 */
final class StarBodyButton extends HelmStyle.Painted {

    /** The least a disc's button measures, so a moon is as easy to hit as a planet. */
    private static final int LEAST = 9;
    private static final int RING = 0x40708FC0;
    private static final int HERE = HelmStyle.ACCENT;
    /** The stop she is heading for, and the stops of her route. */
    private static final int ROUTE = 0xFFFFD166;

    private final StarChart.Body body;
    private final int r;
    private final BooleanSupplier chosen;

    StarBodyButton(int left, int top, StarChartLayout.Spot at, StarChart.Body body, BooleanSupplier chosen,
            OnPress onPress) {
        super(left + at.x() - half(at), top + at.y() - half(at), half(at) * 2 + 1, half(at) * 2 + 1,
                Component.literal(name(body)), onPress);
        this.body = body;
        this.r = at.r();
        this.chosen = chosen;
        setTooltip(Tooltip.create(Component.literal(name(body))));
    }

    private static int half(StarChartLayout.Spot at) {
        return Math.max(LEAST / 2, at.r() + 2);
    }

    /** The world picked when the chart opens: where the route goes next, else the first she can leave for. */
    static StarChart.Body first(List<StarChart.Body> bodies) {
        StarChart.Body found = null;
        for (StarChart.Body b : bodies) {
            if (b.status() == StarChart.Status.REACHABLE && (b.next() || found == null)) {
                found = b;
                if (b.next()) {
                    return b;
                }
            }
        }
        return found != null ? found
                : bodies.stream().filter(b -> b.status() == StarChart.Status.HERE).findFirst().orElse(null);
    }

    static String name(StarChart.Body body) {
        return body.literal() ? body.name() : Component.translatable(body.name()).getString();
    }

    /** What there is to say about a world, below its name. */
    static String about(StarChart.Body body) {
        List<String> said = new ArrayList<>();
        switch (body.status()) {
            case HERE -> said.add("here");
            case UNVISITED -> said.add("unvisited");
            case REACHABLE -> said.add(body.airless() ? "airless" : "air");
            case NONE -> {
            }
        }
        if (body.next()) {
            said.add("next");
        } else if (body.stops() > 0) {
            said.add(body.stops() == 1 ? "stop" : "stops");
        }
        StringBuilder out = new StringBuilder();
        for (String key : said) {
            out.append(out.length() == 0 ? "" : " ")
                    .append(Component.translatable("neroships.helm.stars.about." + key, body.stops()).getString());
        }
        return out.toString();
    }

    @Override
    protected void draw(GuiGraphicsExtractor graphics) {
        int x = getX() + getWidth() / 2;
        int y = getY() + getHeight() / 2;
        if (chosen.getAsBoolean() || hot()) {
            corners(graphics, chosen.getAsBoolean() ? HelmStyle.TEXT : HelmStyle.SUBTLE);
        }
        if (body.status() == StarChart.Status.HERE) {
            HelmStyle.disc(graphics, x, y, r + 1, HERE);
        } else if (body.next()) {
            HelmStyle.disc(graphics, x, y, r + 1, ROUTE);
        }
        HelmStyle.disc(graphics, x, y, r, colour(body));
        if (body.stops() > 0) {
            int fx = getX() + getWidth() - 2;
            graphics.fill(fx, getY(), fx + 2, getY() + 2, ROUTE);
        }
    }

    /** Four corners round the picked world. */
    private void corners(GuiGraphicsExtractor graphics, int color) {
        int x = getX() - 1;
        int y = getY() - 1;
        int r1 = getX() + getWidth() + 1;
        int b1 = getY() + getHeight() + 1;
        for (int cx : new int[] {x, r1 - 3}) {
            graphics.fill(cx, y, cx + 3, y + 1, color);
            graphics.fill(cx, b1 - 1, cx + 3, b1, color);
        }
        for (int cy : new int[] {y, b1 - 3}) {
            graphics.fill(x, cy, x + 1, cy + 3, color);
            graphics.fill(r1 - 1, cy, r1, cy + 3, color);
        }
    }

    /** The rings, and the bodies nobody can land on. */
    static void sky(GuiGraphicsExtractor graphics, StarChartLayout.Chart chart, List<StarChart.Body> bodies, int left,
            int top) {
        HelmStyle.frame(graphics, left, top, HelmLayout.INNER, HelmLayout.STARS_CHART_H, HelmStyle.FIELD,
                HelmStyle.EDGE);
        for (StarChartLayout.Ring ring : chart.rings()) {
            int dots = Math.max(12, (ring.rx() + ring.ry()) / 2);
            for (int i = 0; i < dots; i++) {
                double a = Math.PI * 2 * i / dots;
                int x = left + ring.x() + (int) Math.round(Math.cos(a) * ring.rx());
                int y = top + ring.y() + (int) Math.round(Math.sin(a) * ring.ry());
                graphics.fill(x, y, x + 1, y + 1, RING);
            }
        }
        for (int i = 0; i < bodies.size(); i++) {
            StarChartLayout.Spot at = chart.spots().get(i);
            if (bodies.get(i).status() == StarChart.Status.NONE && at.r() > 0) {
                HelmStyle.disc(graphics, left + at.x(), top + at.y(), at.r(), colour(bodies.get(i)));
            }
        }
    }

    /** The worlds' names, wherever they fit: the picked one first, then where she is and where she is going. */
    static void names(GuiGraphicsExtractor graphics, Font font, StarChartLayout.Chart chart,
            List<StarChart.Body> bodies, StarChart.Body chosen, int left, int top, int width, int height) {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < bodies.size(); i++) {
            if (bodies.get(i).status() != StarChart.Status.NONE) {
                order.add(i);
            }
        }
        order.sort(Comparator.comparingInt(i -> {
            StarChart.Body b = bodies.get(i);
            return b.equals(chosen) ? 0 : b.status() == StarChart.Status.HERE ? 1 : b.next() ? 2
                    : b.status() == StarChart.Status.REACHABLE ? 3 : 4;
        }));
        for (StarChartLayout.Name n : StarChartLayout.names(chart, order,
                i -> (int) Math.ceil(font.width(name(bodies.get(i))) * HelmLayout.MIN_SCALE), width, height)) {
            StarChart.Body b = bodies.get(n.body());
            int color = b.equals(chosen) ? HelmStyle.TEXT : b.status() == StarChart.Status.HERE ? HERE
                    : b.next() ? ROUTE : b.status() == StarChart.Status.REACHABLE ? HelmStyle.SUBTLE : 0xFF5C6B85;
            HelmStyle.text(graphics, font, name(b), left + n.x(), top + n.y(), color, HelmLayout.MIN_SCALE);
        }
    }

    private static int colour(StarChart.Body body) {
        int c = switch (body.kind()) {
            case STAR -> 0xFFFFC94D;
            case PLANET -> 0xFF6EC1E4;
            case MOON -> 0xFFB8BEC6;
            case STATION -> 0xFF7C8CFF;
            case OTHER -> 0xFFC792EA;
        };
        return body.status() == StarChart.Status.UNVISITED
                || body.status() == StarChart.Status.NONE && body.kind() != StarChart.Kind.STAR
                ? 0xFF000000 | (c >> 1 & 0x7F7F7F) - (c >> 3 & 0x1F1F1F) : c;
    }
}
