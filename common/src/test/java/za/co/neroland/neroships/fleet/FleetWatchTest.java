package za.co.neroland.neroships.fleet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import net.minecraft.resources.Identifier;

import za.co.neroland.neroships.progression.ShipMilestones;
import za.co.neroland.neroships.ship.crew.ShipCrew;

class FleetWatchTest {

    static final class Log implements FleetWatch.Effects {
        final List<String> lines = new ArrayList<>();

        @Override
        public void milestone(UUID player, Identifier gate) {
            lines.add("gate " + who(player) + " " + gate.getPath());
        }

        @Override
        public void event(UUID owner, String topic, FleetView ship) {
            lines.add("event " + who(owner) + " " + topic);
        }

        @Override
        public void alertAnchored(UUID owner, FleetView ship) {
            lines.add("alert " + who(owner));
        }

        @Override
        public void clearAlert(UUID owner, FleetView ship) {
            lines.add("clear " + who(owner));
        }

        @Override
        public void launches(String dimension, long value, long threshold) {
            lines.add("launches " + value + " " + threshold);
        }

        static String who(UUID id) {
            return id.equals(Fleets.OWNER) ? "owner" : id.equals(Fleets.CREW) ? "crew" : "other";
        }

        List<String> take() {
            List<String> out = new ArrayList<>(lines);
            lines.clear();
            return out;
        }
    }

    static FleetView boat(FleetState state, UUID pilot, int x) {
        return Fleets.ship(1, Fleets.OWNER, List.of(), "", x, 0, state, pilot);
    }

    @Test
    void theFirstTickIsABaselineOnly() {
        FleetWatch w = new FleetWatch();
        Log log = new Log();
        w.tick(List.of(boat(FleetState.AT_REST, null, 0)), 5, log);
        assertTrue(log.take().isEmpty());
        w.tick(List.of(boat(FleetState.AT_REST, null, 0)), 5, log);
        assertTrue(log.take().isEmpty(), "a ship afloat before the session is not a new launch");
    }

    @Test
    void aLaunchCreditsTheOwnerAndCrossesThresholds() {
        FleetWatch w = new FleetWatch();
        Log log = new Log();
        w.tick(List.of(), 0, log);
        w.tick(List.of(boat(FleetState.AT_REST, null, 0)), 1, log);
        assertEquals(List.of("gate owner first_launch", "launches 1 1"), log.take());
        w.tick(List.of(), 1, log);
        assertEquals(List.of("event owner ship_moored"), log.take());
        w.tick(List.of(Fleets.ship(2, Fleets.OWNER, List.of(), "", 0, 0, FleetState.AT_REST, null)), 10, log);
        assertEquals(List.of("launches 10 10"), log.take(), "the first launch is credited once");
    }

    @Test
    void anchoringAfterThePilotLeftRaisesAnAlertThatWeighingClears() {
        FleetWatch w = new FleetWatch();
        Log log = new Log();
        w.tick(List.of(boat(FleetState.SAILING, Fleets.OWNER, 0)), 1, log);
        w.tick(List.of(boat(FleetState.SAILING, null, 0)), 1, log);
        w.tick(List.of(boat(FleetState.ANCHORED, null, 0)), 1, log);
        assertEquals(List.of("event owner ship_anchored", "alert owner"), log.take());
        w.tick(List.of(boat(FleetState.SAILING, Fleets.CREW, 0)), 1, log);
        assertEquals(List.of("event owner ship_weighed", "gate crew weighed_anchor", "clear owner"), log.take());
    }

    @Test
    void anchoringAtTheWheelRaisesNoAlert() {
        FleetWatch w = new FleetWatch();
        Log log = new Log();
        w.tick(List.of(boat(FleetState.SAILING, Fleets.OWNER, 0)), 1, log);
        w.tick(List.of(boat(FleetState.ANCHORED, Fleets.OWNER, 0)), 1, log);
        assertEquals(List.of("event owner ship_anchored"), log.take());
    }

    @Test
    void aVoyageCountsOnlyRealSteps() {
        FleetWatch w = new FleetWatch();
        Log log = new Log();
        w.tick(List.of(boat(FleetState.SAILING, Fleets.OWNER, 0)), 1, log);
        w.tick(List.of(boat(FleetState.SAILING, Fleets.OWNER, 1000)), 1, log);
        assertEquals(0.0, w.voyageOf(Fleets.OWNER), "a jump is not sailing");
        int x = 1000;
        for (int i = 0; i < 30; i++) {
            x += 10;
            w.tick(List.of(boat(FleetState.SAILING, Fleets.OWNER, x)), 1, log);
        }
        assertTrue(log.take().contains("gate owner first_voyage"));
        w.forget(Fleets.OWNER);
        assertEquals(0.0, w.voyageOf(Fleets.OWNER));
    }

    @Test
    void namingCrewSizeAndCargo() {
        FleetWatch w = new FleetWatch();
        Log log = new Log();
        FleetView base = boat(FleetState.AT_REST, null, 0);
        w.tick(List.of(base), 1, log);
        ShipCrew crewed = new ShipCrew(Optional.of(Fleets.OWNER), List.of(), List.of(Fleets.CREW), true);
        FleetView next = new FleetView(1, base.dimension(), 0, 62, 0, 0, FleetState.SAILING, 0.3, 11, 5, 5, 2048,
                320, 1.5, false, "Seabird", crewed, Fleets.OWNER, FleetView.Trouble.NONE);
        w.tick(List.of(next), 1, log);
        List<String> lines = log.take();
        assertTrue(lines.contains("gate owner named_ship"), lines.toString());
        assertTrue(lines.contains("gate owner first_crew"), lines.toString());
        assertTrue(lines.contains("gate owner big_ship"), lines.toString());
        assertTrue(lines.contains("gate owner heavy_hauler"), lines.toString());
        assertEquals(17, ShipMilestones.ALL.size());
    }
}
