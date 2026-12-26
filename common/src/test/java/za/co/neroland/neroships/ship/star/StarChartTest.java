package za.co.neroland.neroships.ship.star;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.pose.Point3;

class StarChartTest {

    private static final String HOME = "minecraft:overworld";
    private static final String VOID = "sky:station";
    private static final List<StarChart.Source> SKY = List.of(
            source("sol", "", "", 0, StarChart.Kind.STAR), source("earth", HOME, "sol", 2, StarChart.Kind.PLANET),
            source("orbit", VOID, "earth", 0, StarChart.Kind.OTHER),
            source("moon", "sky:moon", "earth", 1, StarChart.Kind.MOON),
            source("jupiter", "", "sol", 5, StarChart.Kind.PLANET),
            source("station/7", VOID, "orbit", 0, StarChart.Kind.STATION),
            source("station/8", VOID, "orbit", 1, StarChart.Kind.STATION));

    private static StarChart.Source source(String id, String dimension, String parent, int orbit,
            StarChart.Kind kind) {
        return new StarChart.Source(id, dimension, parent, orbit, 5, kind, "name." + id, false);
    }

    private static StarWorld world(String key, String dimension) {
        return new StarWorld(key, dimension, "world." + key, false, true, Optional.empty());
    }

    private static StarChart.Ship at(String here) {
        return new StarChart.Ship(here, "name.here", VOID, Map.of(), "");
    }

    private static StarChart.Body named(List<StarChart.Body> bodies, String name) {
        return bodies.stream().filter(b -> b.name().equals(name)).findFirst().orElseThrow();
    }

    @Test
    void eachBodySaysWhatThePilotCanDoAboutIt() {
        List<StarChart.Body> bodies = StarChart.build(SKY,
                List.of(world(HOME, HOME), world("jupiter", "sky:jupiter")), HOME, at(HOME));
        assertEquals(StarChart.Status.NONE, named(bodies, "name.sol").status());
        assertEquals(StarChart.Status.HERE, named(bodies, "name.earth").status());
        assertEquals("", named(bodies, "name.earth").key());
        assertEquals(StarChart.Status.UNVISITED, named(bodies, "name.moon").status());
        assertEquals(StarChart.Status.NONE, named(bodies, "name.orbit").status());
        // A body that names no world is found by its name.
        assertEquals("jupiter", named(bodies, "name.jupiter").key());
        assertEquals(StarChart.Status.REACHABLE, named(bodies, "name.jupiter").status());
        assertTrue(named(bodies, "name.jupiter").airless());
    }

    @Test
    void onlyThePilotsOwnStationsAreOnIt() {
        StarWorld mine = new StarWorld("station:7", VOID, "Mine", true, true, Optional.of(new Point3(0, 70, 0)));
        List<StarChart.Body> bodies = StarChart.build(SKY, List.of(mine), HOME, at("station:7"));
        assertEquals(1, bodies.stream().filter(b -> b.kind() == StarChart.Kind.STATION).count());
        assertEquals(StarChart.Status.HERE, named(bodies, "name.station/7").status());
    }

    @Test
    void aWorldTheChartLeavesOutStillGetsAPlace() {
        List<StarChart.Body> bodies = StarChart.build(SKY, List.of(world("pluto", "sky:pluto")), HOME, at(HOME));
        StarChart.Body pluto = named(bodies, "world.pluto");
        assertEquals("name.sol", bodies.get(pluto.parent()).name());
        assertEquals(6, pluto.orbit(), "outside every planet there is");
        assertEquals("pluto", pluto.key());
    }

    @Test
    void anUnknownWorldIsWhereSheIs() {
        List<StarChart.Body> bodies = StarChart.build(List.of(), List.of(world(HOME, HOME)), HOME, at("other:deep"));
        assertEquals(2, bodies.size());
        assertEquals(StarChart.Status.HERE, named(bodies, "name.here").status());
        assertEquals(StarChart.Status.REACHABLE, named(bodies, "world." + HOME).status());
    }

    @Test
    void theStopsOfHerRouteAreMarked() {
        List<StarChart.Body> bodies = StarChart.build(SKY, List.of(world("sky:moon", "sky:moon")), HOME,
                new StarChart.Ship(HOME, "name.here", VOID, Map.of("sky:moon", 2, HOME, 1), "sky:moon"));
        assertEquals(2, named(bodies, "name.moon").stops());
        assertTrue(named(bodies, "name.moon").next());
        assertEquals(1, named(bodies, "name.earth").stops());
        assertEquals(0, named(bodies, "name.sol").stops());
    }

    @Test
    void aChartIsNeverLongerThanItsLimitAndEveryParentIsOnIt() {
        List<StarChart.Source> many = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            many.add(source("b" + i, "d" + i, i == 0 ? "" : "b" + (299 - i), i, StarChart.Kind.MOON));
        }
        List<StarChart.Body> bodies = StarChart.build(many, List.of(), HOME, at("d0"));
        assertEquals(StarChart.MAX_BODIES, bodies.size());
        assertTrue(bodies.stream().allMatch(b -> b.parent() < bodies.size()));
    }
}
