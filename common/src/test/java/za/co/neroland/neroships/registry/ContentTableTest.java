package za.co.neroland.neroships.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;

/** The Java content table and {@code tools/content/manifest.json} must name the same content, row by row. */
class ContentTableTest {

    private static JsonObject manifest() {
        return RepoFiles.json(RepoFiles.root().resolve("tools/content/manifest.json")).getAsJsonObject();
    }

    @Test
    void sameIdsKindsAndOrder() {
        JsonArray entries = manifest().getAsJsonArray("entries");
        List<String> manifestIds = new ArrayList<>();
        for (JsonElement e : entries) {
            manifestIds.add(e.getAsJsonObject().get("id").getAsString());
        }
        assertEquals(manifestIds, ContentTable.ROWS.stream().map(ContentTable.Row::id).toList());
        for (int i = 0; i < entries.size(); i++) {
            JsonObject e = entries.get(i).getAsJsonObject();
            ContentTable.Row row = ContentTable.ROWS.get(i);
            assertEquals(i, e.get("tab_order").getAsInt(), row.id());
            assertEquals(e.get("kind").getAsString(), row.kind().name().toLowerCase(java.util.Locale.ROOT), row.id());
            assertEquals(e.get("group").getAsString(), row.group(), row.id());
        }
    }

    @Test
    void everyIdIsRegisteredInJava() {
        assertEquals("all", manifest().get("registered_in_java").getAsString(),
                "set REGISTERED_IN_JAVA = None in tools/gen_resources.py");
        assertEquals(manifest().get("count").getAsInt(), ContentTable.ROWS.size());
    }

    @Test
    void sameDetails() {
        for (JsonElement el : manifest().getAsJsonArray("entries")) {
            JsonObject e = el.getAsJsonObject();
            String id = e.get("id").getAsString();
            ContentTable.Row row = ContentTable.row(id).orElse(null);
            assertNotNull(row, id);
            assertEquals(e.get("archetype").getAsString(), row.archetype(), id);
            assertEquals(e.get("stack_size").getAsInt(), row.stackSize(), id);
            assertEquals(strings(e.getAsJsonArray("traits")), row.traits(), id);
            assertEquals(optString(e, "craft_remainder"), row.craftRemainder(), id);
            if (!row.isBlock()) {
                continue;
            }
            assertEquals(e.get("sound").getAsString(), row.sound(), id);
            assertEquals(e.get("map_color").getAsString(), row.mapColor(), id);
            assertEquals(e.get("hardness").getAsFloat(), row.hardness(), id);
            assertEquals(e.get("resistance").getAsFloat(), row.resistance(), id);
            JsonElement light = e.get("light");
            if (light.isJsonObject()) {
                assertTrue(row.litOnly(), id);
                assertEquals(light.getAsJsonObject().get("lit=true").getAsInt(), row.light(), id);
            } else {
                assertTrue(!row.litOnly(), id);
                assertEquals(light.getAsInt(), row.light(), id);
            }
            JsonElement shape = e.get("shape");
            if (shape.isJsonPrimitive()) {
                assertTrue(row.shape() == (shape.getAsString().equals("full") ? ContentTable.FULL : ContentTable.VANILLA),
                        id);
            } else {
                JsonArray boxes = shape.getAsJsonArray();
                assertEquals(boxes.size(), row.shape().length, id);
                for (int i = 0; i < boxes.size(); i++) {
                    int[] expected = new int[6];
                    for (int k = 0; k < 6; k++) {
                        expected[k] = boxes.get(i).getAsJsonArray().get(k).getAsInt();
                    }
                    assertTrue(Arrays.equals(expected, row.shape()[i]), id + " box " + i);
                }
            }
            assertEquals(e.get("waterloggable").getAsBoolean(), row.waterloggable(), id);
            assertEquals(optString(e, "facing_rule"), row.facingRule(), id);
            assertEquals(optString(e, "base"), row.base(), id);
            assertEquals(e.get("occludes").getAsBoolean(), row.occludes(), id);
            assertEquals(e.get("render_layer").getAsString(), row.renderLayer(), id);
            assertEquals("container_27".equals(optString(e, "block_entity")), row.has("container"), id);
        }
    }

    @Test
    void groupsInManifestOrder() {
        List<String> groups = new ArrayList<>();
        for (JsonElement g : manifest().getAsJsonArray("groups")) {
            groups.add(g.getAsJsonObject().get("id").getAsString());
        }
        assertEquals(groups, ContentTable.groups());
    }

    private static List<String> strings(JsonArray array) {
        List<String> out = new ArrayList<>();
        array.forEach(v -> out.add(v.getAsString()));
        return out;
    }

    private static String optString(JsonObject o, String key) {
        JsonElement v = o.get(key);
        return v == null || v.isJsonNull() ? null : v.getAsString();
    }
}
