package za.co.neroland.neroships.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import za.co.neroland.neroships.ship.star.StarChart;

/**
 * Where everything on the Star Chart goes: the largest system on the left, the others side by side beside it, every
 * body on its own ring and its moons close about it, and the names that fit without touching anything. Pure: the same
 * chart always looks the same.
 */
public final class StarChartLayout {

    /** The height of a name on the chart. */
    public static final int NAME_HEIGHT = 7;
    /** The part of the chart the largest system takes when there are others. */
    private static final double MAIN_SHARE = 0.6;
    /** Turning each ring's body this far on from the last keeps neighbours apart, however many there are. */
    private static final double TURN = Math.PI * (3 - Math.sqrt(5));
    private static final int MARGIN = 7;
    /** The deepest a moon of a moon is followed; a chart that circles itself stops there. */
    private static final int DEPTH = 8;

    /** Where a body is drawn: its middle and its radius; {@code r} 0 for a body that found no place. */
    public record Spot(int x, int y, int r) {
    }

    /** A ring a body moves on, round ({@code x}, {@code y}). */
    public record Ring(int x, int y, int rx, int ry) {
    }

    /** A name on the chart: which body's, and its top left corner. */
    public record Name(int body, int x, int y, int width) {
    }

    /** The chart as drawn, with one spot for each body. */
    public record Chart(List<Spot> spots, List<Ring> rings) {
    }

    /** How wide a body's name is. */
    public interface Widths {
        int of(int body);
    }

    private StarChartLayout() {
    }

    public static Chart lay(List<StarChart.Body> bodies, int width, int height) {
        Spot[] spots = new Spot[bodies.size()];
        List<Ring> rings = new ArrayList<>();
        List<Integer> roots = new ArrayList<>();
        for (int i = 0; i < bodies.size(); i++) {
            spots[i] = new Spot(0, 0, 0);
            if (bodies.get(i).parent() < 0) {
                roots.add(i);
            }
        }
        roots.sort(Comparator.comparingInt(i -> -family(bodies, i, 0)));
        if (!roots.isEmpty()) {
            int main = roots.size() == 1 ? width : (int) (width * MAIN_SHARE);
            system(bodies, roots.get(0), main / 2, height / 2, main / 2 - MARGIN, height / 2 - MARGIN, spots, rings);
            int others = roots.size() - 1;
            int columns = others <= 1 ? 1 : (int) Math.ceil(Math.sqrt(others));
            int rows = others == 0 ? 1 : (others + columns - 1) / columns;
            int w = (width - main) / columns;
            int h = height / rows;
            for (int k = 0; k < others; k++) {
                system(bodies, roots.get(k + 1), main + w * (k % columns) + w / 2, h * (k / columns) + h / 2,
                        Math.min(24, w / 2 - MARGIN), Math.min(18, h / 2 - MARGIN), spots, rings);
            }
        }
        for (int i = 0; i < spots.length; i++) {
            Spot s = spots[i];
            int r = s.r();
            spots[i] = r == 0 ? s : new Spot(clamp(s.x(), r, width - r - 1), clamp(s.y(), r, height - r - 1), r);
        }
        return new Chart(List.of(spots), List.copyOf(rings));
    }

    /** How large a body is drawn. */
    static int radius(StarChart.Body body) {
        return switch (body.kind()) {
            case STAR -> 3 + Math.min(16, body.size()) / 4;
            case PLANET -> 2 + Math.min(16, body.size()) / 4;
            case MOON, STATION, OTHER -> 2;
        };
    }

    private static int family(List<StarChart.Body> bodies, int of, int depth) {
        int n = 1;
        for (int child : children(bodies, of)) {
            n += depth < DEPTH ? family(bodies, child, depth + 1) : 0;
        }
        return n;
    }

    /** The bodies round {@code of}, innermost first. */
    private static List<Integer> children(List<StarChart.Body> bodies, int of) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < bodies.size(); i++) {
            if (bodies.get(i).parent() == of && i != of) {
                out.add(i);
            }
        }
        out.sort(Comparator.comparingInt(i -> bodies.get(i).orbit()));
        return out;
    }

    /** One system: its star in the middle, a ring for each of its planets out to {@code rx} by {@code ry}. */
    private static void system(List<StarChart.Body> bodies, int star, int x, int y, int rx, int ry, Spot[] spots,
            List<Ring> rings) {
        int r = radius(bodies.get(star));
        spots[star] = new Spot(x, y, r);
        List<Integer> planets = children(bodies, star);
        for (int k = 0; k < planets.size(); k++) {
            double out = (k + 1.0) / planets.size();
            int ringX = (int) Math.round(r + 4 + Math.max(0, rx - r - 4) * out);
            int ringY = (int) Math.round(r + 3 + Math.max(0, ry - r - 3) * out);
            rings.add(new Ring(x, y, ringX, ringY));
            double turn = 0.6 + k * TURN;
            int planet = planets.get(k);
            spots[planet] = new Spot((int) Math.round(x + Math.cos(turn) * ringX),
                    (int) Math.round(y + Math.sin(turn) * ringY), radius(bodies.get(planet)));
            moons(bodies, planet, spots, 1);
        }
    }

    /** The bodies round a planet, evenly about it, a full turn at a time. */
    private static void moons(List<StarChart.Body> bodies, int planet, Spot[] spots, int depth) {
        if (depth > DEPTH) {
            return;
        }
        Spot at = spots[planet];
        List<Integer> moons = children(bodies, planet);
        for (int k = 0; k < moons.size(); k++) {
            int moon = moons.get(k);
            int r = radius(bodies.get(moon));
            double off = at.r() + r + 3 + k / 6 * 6;
            double turn = 0.4 + depth + Math.PI * 2 * (k % 6) / Math.min(6, moons.size());
            spots[moon] = new Spot((int) Math.round(at.x() + Math.cos(turn) * off),
                    (int) Math.round(at.y() + Math.sin(turn) * off), r);
            moons(bodies, moon, spots, depth + 1);
        }
    }

    /**
     * The names to write, for the bodies in {@code order} (most wanted first): each under, over or beside its body,
     * wherever it touches no other name or body; one that fits nowhere is left out.
     */
    public static List<Name> names(Chart chart, List<Integer> order, Widths widths, int width, int height) {
        List<Name> out = new ArrayList<>();
        for (int body : order) {
            Spot s = chart.spots().get(body);
            int w = widths.of(body);
            int[][] tries = {{s.x() - w / 2, s.y() + s.r() + 4}, {s.x() - w / 2, s.y() - s.r() - 3 - NAME_HEIGHT},
                    {s.x() + s.r() + 5, s.y() - NAME_HEIGHT / 2}, {s.x() - s.r() - 4 - w, s.y() - NAME_HEIGHT / 2}};
            for (int[] at : tries) {
                int x = clamp(at[0], 0, width - w);
                if (s.r() > 0 && at[1] >= 0 && at[1] + NAME_HEIGHT <= height && free(chart, out, x, at[1], w)) {
                    out.add(new Name(body, x, at[1], w));
                    break;
                }
            }
        }
        return out;
    }

    private static boolean free(Chart chart, List<Name> names, int x, int y, int w) {
        for (Spot s : chart.spots()) {
            if (s.r() > 0 && s.x() + s.r() >= x && s.x() - s.r() < x + w && s.y() + s.r() >= y
                    && s.y() - s.r() < y + NAME_HEIGHT) {
                return false;
            }
        }
        for (Name n : names) {
            if (n.x() < x + w + 2 && x < n.x() + n.width() + 2 && n.y() < y + NAME_HEIGHT
                    && y < n.y() + NAME_HEIGHT) {
                return false;
            }
        }
        return true;
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(Math.max(min, max), v));
    }
}
