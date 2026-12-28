package za.co.neroland.neroships.command.fixture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.command.fixture.ShipPlan.Part;
import za.co.neroland.neroships.registry.ContentTable;
import za.co.neroland.neroships.ship.buoyancy.MassClass;
import za.co.neroland.neroships.ship.combat.PirateKind;

/**
 * Every block a gallery ship's style names exists, and the mass class the style claims for it is the one the shipped
 * {@code neroships:mass/*} tags give it (vanilla tag references resolved from the game's own tags), so the plans'
 * weight and draft estimates match what the server counts.
 */
class FixtureStyleTest {

    private static final Map<String, MassClass> TAGS = Map.of("light", MassClass.LIGHT, "medium", MassClass.MEDIUM,
            "heavy", MassClass.HEAVY, "very_heavy", MassClass.VERY_HEAVY);

    private static JsonObject resource(String path) {
        InputStream in = FixtureStyleTest.class.getClassLoader().getResourceAsStream(path);
        if (in == null) {
            return null;
        }
        try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(path, e);
        }
    }

    /** Every block id a tag reaches, following {@code #namespace:tag} references. */
    private static void members(String namespace, String tag, Set<String> out, Set<String> seen) {
        if (!seen.add(namespace + ":" + tag)) {
            return;
        }
        JsonObject json = resource("data/" + namespace + "/tags/block/" + tag + ".json");
        if (json == null) {
            // Before 1.21 the tag folders are plural (the game's own, and this mod's after the legacy data rewrite).
            json = resource("data/" + namespace + "/tags/blocks/" + tag + ".json");
        }
        assertNotNull(json, "no tag " + namespace + ":" + tag);
        for (JsonElement v : json.getAsJsonArray("values")) {
            String id = v.isJsonObject() ? v.getAsJsonObject().get("id").getAsString() : v.getAsString();
            if (id.startsWith("#")) {
                String[] parts = id.substring(1).split(":", 2);
                members(parts[0], parts[1], out, seen);
            } else {
                out.add(id.contains(":") ? id : "minecraft:" + id);
            }
        }
    }

    private static Map<String, MassClass> massOfEveryTaggedBlock() {
        Map<String, MassClass> out = new HashMap<>();
        for (Map.Entry<String, MassClass> e : TAGS.entrySet()) {
            Set<String> ids = new HashSet<>();
            members("neroships", "mass/" + e.getKey(), ids, new HashSet<>());
            for (String id : ids) {
                MassClass before = out.put(id, e.getValue());
                assertTrue(before == null || before == e.getValue(), id + " is in two mass classes");
            }
        }
        return out;
    }

    private static boolean exists(String id) {
        if (id.startsWith("neroships:")) {
            return ContentTable.row(id.substring("neroships:".length())).map(ContentTable.Row::isBlock).orElse(false);
        }
        String[] parts = id.split(":", 2);
        return resource("assets/" + parts[0] + "/blockstates/" + parts[1] + ".json") != null;
    }

    @Test
    void everyChoiceExistsAndWeighsWhatTheTagsSay() {
        Map<String, MassClass> tagged = massOfEveryTaggedBlock();
        for (FixtureStyle style : List.of(FixtureStyle.coaster(), FixtureStyle.tallShip(), FixtureStyle.steamer(),
                FixtureStyle.airship(), FixtureStyle.pirate())) {
            for (Map.Entry<Part, FixtureStyle.Choice> e : style.choices().entrySet()) {
                FixtureStyle.Choice c = e.getValue();
                assertTrue(exists(c.block()), style.name() + " " + e.getKey() + ": no block " + c.block());
                assertEquals(tagged.getOrDefault(c.block(), MassClass.DEFAULT), c.mass(),
                        style.name() + " " + e.getKey() + " " + c.block());
            }
        }
    }

    @Test
    void everyPartAPlanUsesHasABlock() {
        for (ShipPlan plan : List.of(Coaster.plan(), TallShip.plan(), Steamer.plan(), Airship.plan(),
                PirateShip.plan(PirateKind.GALLEON))) {
            for (ShipPlan.Piece piece : plan.cells().values()) {
                assertNotNull(plan.style().choices().get(piece.part()), plan.key() + " has no block for " + piece.part());
            }
        }
    }

    @Test
    void eachShipHasItsOwnHelm() {
        assertEquals("neroships:brass_helm", FixtureStyle.coaster().of(Part.HELM).block());
        assertEquals("neroships:ship_helm", FixtureStyle.tallShip().of(Part.HELM).block());
        assertEquals("neroships:steel_helm", FixtureStyle.steamer().of(Part.HELM).block());
        assertEquals("neroships:funnel", Steamer.plan().style().of(Part.FUNNEL_TOP).block());
        assertTrue(TallShip.plan().cells().values().stream().anyMatch(p -> p.part() == Part.FIGUREHEAD));
        assertTrue(TallShip.plan().cells().values().stream().anyMatch(p -> p.part() == Part.PENNANT));
    }
}
