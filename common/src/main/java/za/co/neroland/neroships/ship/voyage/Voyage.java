package za.co.neroland.neroships.ship.voyage;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Where a ship is bound: its home berth, the stops of its route in the order she calls at them, and the one she is
 * heading for. Docking at that stop sets the course for the next, and after the last for the first again, so a ferry
 * goes round until the course is cleared. Holds no player. Immutable and pure.
 *
 * @param course the stop she is heading for, or {@value #NONE} or {@value #HOME}
 * @param calls  stops called at in turn since the course was last set by hand
 */
public record Voyage(Optional<Stop> home, List<Stop> stops, int course, int calls) {

    /** Heading nowhere in particular. */
    public static final int NONE = -1;
    /** Heading for the home berth. */
    public static final int HOME = -2;
    /** Most stops on one route. */
    public static final int MAX_STOPS = 8;

    public static final Voyage EMPTY = new Voyage(Optional.empty(), List.of(), NONE, 0);

    public static final Codec<Voyage> CODEC = RecordCodecBuilder.create(i -> i.group(
            Stop.CODEC.optionalFieldOf("home").forGetter(Voyage::home),
            Stop.CODEC.listOf().optionalFieldOf("stops", List.of()).forGetter(Voyage::stops),
            Codec.INT.optionalFieldOf("course", NONE).forGetter(Voyage::course),
            Codec.INT.optionalFieldOf("calls", 0).forGetter(Voyage::calls))
            .apply(i, Voyage::new));

    /** What came of docking at a berth: the voyage after it, and whether that finished a whole round of the route. */
    public record Arrival(Voyage voyage, boolean onCourse, boolean roundDone) {
    }

    public Voyage {
        stops = List.copyOf(stops.size() > MAX_STOPS ? stops.subList(0, MAX_STOPS) : stops);
        boolean valid = course == HOME ? home.isPresent() : course >= 0 && course < stops.size();
        course = valid ? course : NONE;
        calls = Math.max(0, calls);
    }

    public boolean isEmpty() {
        return home.isEmpty() && stops.isEmpty();
    }

    /** Every berth she knows: her home, when she has one, and the stops of her route. */
    public List<Stop> berths() {
        List<Stop> out = new ArrayList<>(stops);
        home.ifPresent(out::add);
        return out;
    }

    /** The berth she is heading for. */
    public Optional<Stop> target() {
        return course == HOME ? home : course == NONE ? Optional.empty() : Optional.of(stops.get(course));
    }

    /** The stop at {@code index} on the route, or the home berth for {@value #HOME}. */
    public Optional<Stop> at(int index) {
        return index == HOME ? home : index >= 0 && index < stops.size() ? Optional.of(stops.get(index))
                : Optional.empty();
    }

    /** With {@code order} for the hoists at {@link #at at(index)}; unchanged when there is no such stop. */
    public Voyage withCargo(int index, CargoOrder order) {
        if (at(index).isEmpty()) {
            return this;
        }
        if (index == HOME) {
            return new Voyage(home.map(h -> h.withCargo(order)), stops, course, calls);
        }
        List<Stop> next = new ArrayList<>(stops);
        next.set(index, next.get(index).withCargo(order));
        return new Voyage(home, next, course, calls);
    }

    /** What the hoists at {@code berth} do for her: the route's order there, or else the home berth's. */
    public CargoOrder cargoAt(Stop berth) {
        int i = indexOf(berth);
        CargoOrder order = i == NONE ? CargoOrder.NONE : stops.get(i).cargo();
        return order != CargoOrder.NONE ? order
                : home.filter(berth::sameBerth).map(Stop::cargo).orElse(CargoOrder.NONE);
    }

    /** The place of {@code stop} on the route, or {@value #NONE}. */
    public int indexOf(Stop stop) {
        for (int i = 0; i < stops.size(); i++) {
            if (stops.get(i).sameBerth(stop)) {
                return i;
            }
        }
        return NONE;
    }

    public boolean full() {
        return stops.size() >= MAX_STOPS;
    }

    /** With {@code berth} as her home berth; empty for none. */
    public Voyage withHome(Optional<Stop> berth) {
        return new Voyage(berth, stops, course == HOME && berth.isEmpty() ? NONE : course, calls);
    }

    /** With {@code stop} added at the end; unchanged when it is on the route already or the route is full. */
    public Voyage with(Stop stop) {
        if (full() || indexOf(stop) != NONE) {
            return this;
        }
        List<Stop> next = new ArrayList<>(stops);
        next.add(stop);
        return new Voyage(home, next, course, calls);
    }

    /** Without the stop at {@code index}. A course for it is cleared; any other course keeps its berth. */
    public Voyage without(int index) {
        if (index < 0 || index >= stops.size()) {
            return this;
        }
        List<Stop> next = new ArrayList<>(stops);
        next.remove(index);
        int to = course == index ? NONE : course > index ? course - 1 : course;
        return new Voyage(home, next, to, 0);
    }

    /** Heading for {@code to}: a stop's place, {@value #HOME} or {@value #NONE}. */
    public Voyage headingFor(int to) {
        return new Voyage(home, stops, to, 0);
    }

    /** She has docked at {@code berth}: its name is brought up to date, and the course moves on if it was for here. */
    public Arrival arrived(Stop berth) {
        Voyage v = renamed(berth);
        if (v.target().filter(berth::sameBerth).isEmpty()) {
            return new Arrival(v, false, false);
        }
        if (v.course == HOME || v.stops.size() < 2) {
            return new Arrival(v.headingFor(NONE), true, false);
        }
        int done = v.calls + 1;
        boolean round = done >= v.stops.size();
        return new Arrival(new Voyage(v.home, v.stops, (v.course + 1) % v.stops.size(), round ? 0 : done), true, round);
    }

    private Voyage renamed(Stop berth) {
        List<Stop> next = new ArrayList<>(stops);
        next.replaceAll(s -> s.sameBerth(berth) ? s.named(berth.name()) : s);
        return new Voyage(home.map(h -> h.sameBerth(berth) ? h.named(berth.name()) : h), next, course, calls);
    }
}
