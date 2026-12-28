package za.co.neroland.neroships.link;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerolandcore.link.LinkActionResult;
import za.co.neroland.neroships.fleet.FleetView;
import za.co.neroland.neroships.fleet.Fleets;
import za.co.neroland.neroships.fleet.ShipHandles;

/** The link module answers only about the requester's own and crewed ships, and names nobody and no place. */
class ShipLinkTest {

    static final Pattern UUID_TEXT =
            Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    static final class Fake implements ShipLinkSource {
        final List<FleetView> ships = new ArrayList<>(Fleets.seeded());
        final Set<UUID> online = new HashSet<>(Set.of(Fleets.OWNER, Fleets.CREW, Fleets.STRANGER));
        final List<Integer> anchored = new ArrayList<>();

        @Override
        public List<FleetView> ships() {
            return ships;
        }

        @Override
        public boolean online(UUID player) {
            return online.contains(player);
        }

        @Override
        public AnchorOutcome anchor(UUID player, int shipId) {
            anchored.add(shipId);
            return AnchorOutcome.ANCHORING;
        }
    }

    static void assertClean(JsonObject json) {
        String text = json.toString();
        assertFalse(UUID_TEXT.matcher(text).find(), "a UUID in " + text);
        assertFalse(text.contains(Fleets.THIRD_NAME), text);
        for (String key : List.of("\"x\":10", "\"z\":10", "pos", "position", "coord", "dimension")) {
            assertFalse(text.contains(key), key + " in " + text);
        }
    }

    @Test
    void aStrangerGetsNothing() {
        ShipLinkSnapshots snaps = new ShipLinkSnapshots(new Fake());
        JsonObject ships = snaps.snapshot(Fleets.STRANGER, "ships", Map.of());
        assertEquals(0, ships.getAsJsonArray("ships").size());
        JsonObject summary = snaps.snapshot(Fleets.STRANGER, "fleet_summary", Map.of());
        assertEquals(0, summary.get("ships").getAsInt());
        assertClean(ships);
        assertClean(summary);
    }

    @Test
    void ownerAndCrewSeeTheirShipWithoutIdentityOrPlace() {
        ShipLinkSnapshots snaps = new ShipLinkSnapshots(new Fake());
        for (UUID who : List.of(Fleets.OWNER, Fleets.CREW)) {
            JsonObject json = snaps.snapshot(who, "ships", Map.of());
            JsonArray rows = json.getAsJsonArray("ships");
            assertEquals(1, rows.size());
            JsonObject row = rows.get(0).getAsJsonObject();
            assertEquals(ShipHandles.of(1), row.get("ship").getAsString());
            assertEquals("Seabird", row.get("name").getAsString());
            assertEquals(who.equals(Fleets.OWNER), row.get("may_anchor").getAsBoolean());
            assertClean(json);
            JsonObject summary = snaps.snapshot(who, "fleet_summary", Map.of());
            assertEquals(1, summary.get("ships").getAsInt());
            assertClean(summary);
        }
        assertEquals(0, snaps.snapshot(Fleets.OWNER, "ships", Map.of("ship", ShipHandles.of(2)))
                .getAsJsonArray("ships").size(), "another player's handle filters to nothing");
        assertEquals(0, snaps.snapshot(Fleets.OWNER, "unknown", Map.of()).size());
    }

    @Test
    void aShipInTroubleSaysSoToHerOwnPeopleOnly() {
        Fake fake = new Fake();
        fake.ships.set(0, Fleets.with(fake.ships.get(0), new FleetView.Trouble(3, true, false, false, true)));
        fake.ships.set(1, Fleets.with(fake.ships.get(1), new FleetView.Trouble(9, true, true, false, true)));
        ShipLinkSnapshots snaps = new ShipLinkSnapshots(fake);
        JsonArray rows = snaps.snapshot(Fleets.CREW, "ships", Map.of()).getAsJsonArray("ships");
        assertEquals(1, rows.size());
        JsonObject row = rows.get(0).getAsJsonObject();
        assertEquals(3, row.get("holes").getAsInt());
        assertTrue(row.get("flooding").getAsBoolean());
        assertFalse(row.get("sinking").getAsBoolean());
        assertTrue(row.get("fighting").getAsBoolean());
        assertFalse(row.get("peaceful").getAsBoolean());
        assertClean(row);
    }

    static JsonObject anchor(String handle, String requestId) {
        JsonObject p = new JsonObject();
        p.addProperty("ship", handle);
        if (requestId != null) {
            p.addProperty("requestId", requestId);
        }
        return p;
    }

    @Test
    void onlyAnOwnerOrCaptainMayAnchor() {
        Fake fake = new Fake();
        ShipLinkActions actions = new ShipLinkActions(fake, () -> 0L);
        LinkActionResult stranger = actions.execute(Fleets.STRANGER, "anchor", anchor(ShipHandles.of(1), null));
        assertEquals(LinkActionResult.Error.NOT_OWNER, stranger.error());
        LinkActionResult crew = actions.execute(Fleets.CREW, "anchor", anchor(ShipHandles.of(1), null));
        assertEquals(LinkActionResult.Error.NOT_OWNER, crew.error());
        LinkActionResult others = actions.execute(Fleets.OWNER, "anchor", anchor(ShipHandles.of(2), null));
        assertEquals(LinkActionResult.Error.NOT_OWNER, others.error(), "someone else's ship reads as unknown");
        assertTrue(fake.anchored.isEmpty());
        LinkActionResult ok = actions.execute(Fleets.OWNER, "anchor", anchor(ShipHandles.of(1), null));
        assertTrue(ok.ok());
        assertEquals("anchoring", ok.state().get("anchor").getAsString());
        assertClean(ok.state());
        assertEquals(List.of(1), fake.anchored);
    }

    @Test
    void offlineMalformedDuplicateAndFlood() {
        Fake fake = new Fake();
        fake.online.remove(Fleets.OWNER);
        long[] now = {0};
        ShipLinkActions actions = new ShipLinkActions(fake, () -> now[0]);
        assertEquals(LinkActionResult.Error.PLAYER_OFFLINE_REQUIRED,
                actions.execute(Fleets.OWNER, "anchor", anchor(ShipHandles.of(1), null)).error());
        fake.online.add(Fleets.OWNER);
        assertEquals(LinkActionResult.Error.VALIDATION,
                actions.execute(Fleets.OWNER, "anchor", anchor("../x", null)).error());
        assertEquals(LinkActionResult.Error.VALIDATION,
                actions.execute(Fleets.OWNER, "weigh", anchor(ShipHandles.of(1), null)).error());

        now[0] = 120_000;
        LinkActionResult first = actions.execute(Fleets.OWNER, "anchor", anchor(ShipHandles.of(1), "r1"));
        LinkActionResult again = actions.execute(Fleets.OWNER, "anchor", anchor(ShipHandles.of(1), "r1"));
        assertTrue(first.ok());
        assertEquals(first, again);
        assertEquals(1, fake.anchored.size(), "a repeated request id runs once");
        JsonObject older = anchor(ShipHandles.of(1), null);
        older.addProperty("request_id", "r1");
        assertEquals(first, actions.execute(Fleets.OWNER, "anchor", older));
        assertEquals(1, fake.anchored.size(), "the older parameter name still works");
        for (int i = 0; i < ShipLinkActions.PER_MINUTE; i++) {
            actions.execute(Fleets.OWNER, "anchor", anchor(ShipHandles.of(1), null));
        }
        assertEquals(LinkActionResult.Error.ACTION_DISABLED,
                actions.execute(Fleets.OWNER, "anchor", anchor(ShipHandles.of(1), null)).error());
    }

    @Test
    void eventPayloadsCarryAHandleAndACountOnly() {
        JsonObject p = ShipLinkEvents.payload(Fleets.seeded().get(1));
        assertEquals(Set.of("ship", "crew"), p.keySet());
        assertClean(p);
    }
}
