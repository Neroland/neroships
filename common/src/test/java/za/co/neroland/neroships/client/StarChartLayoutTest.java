package za.co.neroland.neroships.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.ship.star.StarChart;

class StarChartLayoutTest {

    private static final int W = HelmLayout.INNER;
    private static final int H = HelmLayout.STARS_CHART_H;

    private static StarChart.Body body(StarChart.Kind kind, int parent, int orbit) {
        return new StarChart.Body("b", false, kind, parent, orbit, 5, StarChart.Status.REACHABLE, "k", false, 0,
                false);
    }

    /** A sun with ten planets, the third with a moon and a place its stations circle, and four small systems. */
    private static List<StarChart.Body> sky(int stations) {
        List<StarChart.Body> out = new ArrayList<>();
        out.add(body(StarChart.Kind.STAR, -1, 0));
        for (int i = 0; i < 10; i++) {
            out.add(body(StarChart.Kind.PLANET, 0, i));
        }
        out.add(body(StarChart.Kind.MOON, 3, 1));
        out.add(body(StarChart.Kind.OTHER, 3, 0));
        for (int i = 0; i < stations; i++) {
            out.add(body(StarChart.Kind.STATION, 12, i));
        }
        for (int i = 0; i < 4; i++) {
            out.add(body(StarChart.Kind.STAR, -1, 0));
            out.add(body(StarChart.Kind.PLANET, out.size() - 1, 0));
        }
        return out;
    }

    @Test
    void everyBodyLiesWithinTheChart() {
        for (int stations : new int[] {0, 1, 5}) {
            List<StarChart.Body> bodies = sky(stations);
            StarChartLayout.Chart chart = StarChartLayout.lay(bodies, W, H);
            assertEquals(bodies.size(), chart.spots().size());
            for (StarChartLayout.Spot s : chart.spots()) {
                assertTrue(s.x() - s.r() >= 0 && s.x() + s.r() < W && s.y() - s.r() >= 0 && s.y() + s.r() < H,
                        s + " with " + stations + " stations");
            }
        }
    }

    @Test
    void noTwoWorldsLieOnEachOther() {
        List<StarChart.Body> bodies = sky(2);
        List<StarChartLayout.Spot> spots = StarChartLayout.lay(bodies, W, H).spots();
        for (int i = 0; i < spots.size(); i++) {
            for (int j = 0; j < i; j++) {
                StarChartLayout.Spot a = spots.get(i);
                StarChartLayout.Spot b = spots.get(j);
                assertTrue(Math.hypot(a.x() - b.x(), a.y() - b.y()) >= a.r() + b.r(), i + " " + a + ", " + j + " " + b);
            }
        }
    }

    @Test
    void namesTouchNeitherABodyNorEachOtherAndTheMostWantedIsThere() {
        List<StarChart.Body> bodies = sky(2);
        StarChartLayout.Chart chart = StarChartLayout.lay(bodies, W, H);
        List<Integer> order = IntStream.range(0, bodies.size()).map(i -> bodies.size() - 1 - i).boxed().toList();
        List<StarChartLayout.Name> names = StarChartLayout.names(chart, order, i -> 34, W, H);
        assertEquals(bodies.size() - 1, names.get(0).body());
        for (StarChartLayout.Name n : names) {
            assertTrue(n.x() >= 0 && n.x() + n.width() <= W && n.y() >= 0 && n.y() + StarChartLayout.NAME_HEIGHT <= H);
            for (StarChartLayout.Name o : names) {
                assertTrue(o == n || n.x() >= o.x() + o.width() || o.x() >= n.x() + n.width()
                        || Math.abs(n.y() - o.y()) >= StarChartLayout.NAME_HEIGHT, n + ", " + o);
            }
        }
    }

    @Test
    void oneWorldOrNoneIsAChartToo() {
        assertTrue(StarChartLayout.lay(List.of(), W, H).spots().isEmpty());
        assertEquals(2, StarChartLayout.lay(List.of(body(StarChart.Kind.PLANET, -1, 0),
                body(StarChart.Kind.OTHER, -1, 0)), W, H).spots().size());
    }
}
