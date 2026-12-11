package za.co.neroland.neroships.colony;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.testkit.Resources;

/** The Harbour blueprints are pure mod buildings: own, Core, NeroColonies or air blocks, no block entity, no helm. */
class ColonyBlueprintsTest {

    static Path dir() {
        return Resources.data().resolve("nerocolonies/blueprints");
    }

    static Map<String, JsonObject> manifest() {
        Map<String, JsonObject> out = new HashMap<>();
        for (JsonElement e : Resources.manifest().getAsJsonArray("entries")) {
            JsonObject o = e.getAsJsonObject();
            out.put("neroships:" + o.get("id").getAsString(), o);
        }
        return out;
    }

    @Test
    void threeLevelsInOneChain() {
        List<Path> files = Resources.jsonFiles(dir());
        assertEquals(3, files.size());
        JsonObject lang = Resources.lang();
        for (int level = 1; level <= 3; level++) {
            JsonObject b = Resources.object(dir().resolve("harbour_" + level + ".json"));
            assertEquals(level, b.get("level").getAsInt());
            assertTrue(lang.has(b.get("name").getAsString()));
            assertEquals(level < 3, b.has("upgrade_to"));
            if (level < 3) {
                assertEquals("neroships:harbour_" + (level + 1), b.get("upgrade_to").getAsString());
            }
            assertEquals("nerocolonies:fisher", b.getAsJsonArray("unlocks").get(0).getAsString());
            assertFalse(b.getAsJsonArray("materials").isEmpty());
        }
    }

    @Test
    void placesOnlyPlainBlocksAndNeverAHelm() {
        Map<String, JsonObject> manifest = manifest();
        for (Path f : Resources.jsonFiles(dir())) {
            JsonObject b = Resources.object(f);
            for (Map.Entry<String, JsonElement> p : b.getAsJsonObject("palette").entrySet()) {
                String state = p.getValue().getAsString();
                String block = state.contains("[") ? state.substring(0, state.indexOf('[')) : state;
                String ns = block.substring(0, block.indexOf(':'));
                assertTrue(List.of("neroships", "nerolandcore", "nerocolonies").contains(ns)
                        || block.equals("minecraft:air"), f + " " + block);
                if (ns.equals("neroships")) {
                    JsonObject e = manifest.get(block);
                    assertNotNull(e, block);
                    assertFalse(e.has("block_entity") && !e.get("block_entity").isJsonNull(), block);
                    assertFalse(e.get("group").getAsString().equals("helms"), "no helm in a colony building");
                }
            }
            for (JsonElement m : b.getAsJsonArray("materials")) {
                String item = m.getAsJsonObject().get("item").getAsString();
                assertTrue(item.startsWith("neroships:") || item.startsWith("nerolandcore:")
                        || item.startsWith("nerocolonies:"), item);
            }
        }
    }

    @Test
    void moraleRisesWithTheLevel() {
        JsonObject m = Resources.object(Resources.data().resolve("nerocolonies/morale/harbour.json"));
        int last = 0;
        for (JsonElement e : m.getAsJsonArray("buildings")) {
            int bonus = e.getAsJsonObject().get("bonus").getAsInt();
            assertTrue(bonus > last && bonus <= 10);
            last = bonus;
        }
    }
}
