package za.co.neroland.neroships.ship.star;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Star Chart: every world a ship may reach, laid over the sky the planet mod draws. It takes that mod's system
 * chart as it is, marks where the ship is and which worlds her pilot may set off for, counts the stops of her route on
 * each and adds a place for any world the chart leaves out, so nothing she can reach is ever missing. Pure.
 */
public final class StarChart {

    /** The most bodies one chart holds. */
    public static final int MAX_BODIES = 128;

    /** What a body is. The ordinals go over the wire. */
    public enum Kind {
        STAR, PLANET, MOON, STATION, OTHER
    }

    /** What the pilot can do about a body. The ordinals go over the wire. */
    public enum Status {
        /** The ship is here. */
        HERE,
        /** The pilot may set off for it. */
        REACHABLE,
        /** A world the pilot has not been to yet. */
        UNVISITED,
        /** Nowhere to land: a star, or a place that is only drawn. */
        NONE
    }

    /**
     * One body of the planet mod's own chart.
     *
     * @param dimension the world it stands for, empty for none
     * @param parent    the body it circles, empty for none
     * @param name      a lang key, or its own name when {@code literal}
     */
    public record Source(String id, String dimension, String parent, int orbit, int size, Kind kind, String name,
            boolean literal) {
    }

    /**
     * Where the ship is and where her route goes. A place is a world's dimension, or a station's {@link StarWorld} key.
     *
     * @param here     the place she is in
     * @param hereName what to call it when neither the chart nor the places know it: a lang key
     * @param open     the dimension the stations float in, empty without one
     * @param stops    how many stops of her route each place has
     * @param next     the place of the stop she is heading for, empty without a course
     */
    public record Ship(String here, String hereName, String open, Map<String, Integer> stops, String next) {
    }

    /**
     * One body as it is drawn.
     *
     * @param parent the place in the list of the body it circles, or {@code -1}
     * @param key    the {@link StarWorld} key to set off with, empty unless {@link Status#REACHABLE}
     * @param stops  how many stops of the ship's route are there
     * @param next   whether the stop she is heading for is there
     */
    public record Body(String name, boolean literal, Kind kind, int parent, int orbit, int size, Status status,
            String key, boolean airless, int stops, boolean next) {
    }

    private StarChart() {
    }

    /** The place a world is, as {@link Ship} names it. */
    public static String place(StarWorld world) {
        return world.station().isPresent() ? world.key() : world.dimension();
    }

    /**
     * The chart for one viewer.
     *
     * @param sky    the planet mod's bodies; empty without one
     * @param places everywhere the pilot may go, the world the ship is in included when it is one of them
     * @param home   the Overworld's dimension
     */
    public static List<Body> build(List<Source> sky, List<StarWorld> places, String home, Ship ship) {
        List<StarWorld> left = new ArrayList<>(places);
        List<Source> kept = new ArrayList<>();
        List<StarWorld> worlds = new ArrayList<>();
        for (Source s : sky) {
            StarWorld world = take(left, s);
            // A station the pilot may not go to is somebody else's, and none of this ship's business.
            if (world != null || s.kind() != Kind.STATION) {
                kept.add(s);
                worlds.add(world);
            }
        }
        String sun = "";
        String orbit = "";
        for (Source s : kept) {
            if (s.dimension().equals(home)) {
                sun = s.parent();
            }
            if (!ship.open().isEmpty() && s.dimension().equals(ship.open()) && s.kind() != Kind.STATION) {
                orbit = s.id();
            }
        }
        for (StarWorld world : left) {
            boolean station = world.station().isPresent();
            String parent = station ? orbit : sun;
            kept.add(new Source(world.key(), world.dimension(), parent, outside(kept, parent), station ? 1 : 5,
                    station ? Kind.STATION : Kind.PLANET, world.name(), world.literal()));
            worlds.add(world);
        }
        List<String> at = new ArrayList<>();
        for (int i = 0; i < kept.size(); i++) {
            Source s = kept.get(i);
            at.add(worlds.get(i) != null ? place(worlds.get(i)) : s.kind() == Kind.STATION ? s.id() : s.dimension());
        }
        if (!at.contains(ship.here())) {
            kept.add(new Source(ship.here(), ship.here(), "", 0, 5, Kind.OTHER, ship.hereName(), false));
            worlds.add(null);
            at.add(ship.here());
        }
        return bodies(kept, worlds, at, ship);
    }

    private static List<Body> bodies(List<Source> kept, List<StarWorld> worlds, List<String> at, Ship ship) {
        int n = Math.min(MAX_BODIES, kept.size());
        Map<String, Integer> index = new HashMap<>();
        for (int i = 0; i < n; i++) {
            index.putIfAbsent(kept.get(i).id(), i);
        }
        List<Body> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            Source s = kept.get(i);
            StarWorld world = worlds.get(i);
            String place = at.get(i);
            Status status = !place.isEmpty() && place.equals(ship.here()) ? Status.HERE
                    : world != null ? Status.REACHABLE
                    : place.isEmpty() || place.equals(ship.open()) ? Status.NONE : Status.UNVISITED;
            int parent = s.parent().isEmpty() ? -1 : index.getOrDefault(s.parent(), -1);
            out.add(new Body(s.name(), s.literal(), s.kind(), parent == i ? -1 : parent, s.orbit(), s.size(), status,
                    status == Status.REACHABLE ? world.key() : "", world != null && world.airless(),
                    place.isEmpty() ? 0 : ship.stops().getOrDefault(place, 0),
                    !place.isEmpty() && place.equals(ship.next())));
        }
        return out;
    }

    /** Takes the place {@code s} stands for out of {@code left}: by its world, or by its name where it has none. */
    private static StarWorld take(List<StarWorld> left, Source s) {
        for (StarWorld w : left) {
            boolean same = w.station().isPresent()
                    ? s.kind() == Kind.STATION && tail(s.id(), '/').equals(tail(w.key(), ':'))
                    : s.kind() != Kind.STATION && (s.dimension().isEmpty() ? s.id().equals(w.key())
                    : s.dimension().equals(w.dimension()));
            if (same) {
                left.remove(w);
                return w;
            }
        }
        return null;
    }

    private static String tail(String text, char after) {
        return text.substring(text.lastIndexOf(after) + 1);
    }

    /** The first orbit round {@code parent} outside every body it already has. */
    private static int outside(List<Source> bodies, String parent) {
        int orbit = 0;
        for (Source s : bodies) {
            if (s.parent().equals(parent)) {
                orbit = Math.max(orbit, s.orbit() + 1);
            }
        }
        return orbit;
    }
}
