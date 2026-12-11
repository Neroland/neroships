package za.co.neroland.neroships.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonElement;

import org.junit.jupiter.api.Test;

/**
 * Every registered NeroShips block is in exactly one {@code neroships:mass/*} block tag, so ShipBuoyancy never
 * weighs a NeroShips block at the default by accident: wood, canvas and rope are light, brass and steel heavy.
 */
class MassTagsTest {

    private static final List<String> CLASSES = List.of("light", "medium", "heavy", "very_heavy");

    private static Map<String, String> classOfNeroShipsBlocks() {
        Map<String, String> out = new HashMap<>();
        for (String cls : CLASSES) {
            JsonElement tag = RepoFiles.json(RepoFiles.resources().resolve("data/neroships/tags/block/mass/" + cls + ".json"));
            for (JsonElement v : tag.getAsJsonObject().getAsJsonArray("values")) {
                String id = v.isJsonObject() ? v.getAsJsonObject().get("id").getAsString() : v.getAsString();
                if (!id.startsWith("neroships:")) {
                    continue;
                }
                String before = out.put(id.substring("neroships:".length()), cls);
                assertEquals(null, before, id + " is in two mass tags: " + before + " and " + cls);
            }
        }
        return out;
    }

    @Test
    void everyRegisteredBlockHasAMassClass() {
        Map<String, String> classes = classOfNeroShipsBlocks();
        for (ContentTable.Row row : ContentTable.ROWS) {
            if (row.isBlock()) {
                assertTrue(classes.containsKey(row.id()), row.id() + " has no mass class");
            }
        }
    }

    @Test
    void massTagsNameOnlyRegisteredBlocks() {
        for (String id : classOfNeroShipsBlocks().keySet()) {
            assertTrue(ContentTable.row(id).map(ContentTable.Row::isBlock).orElse(false), id);
        }
    }

    @Test
    void woodAndCanvasAreLightBrassAndSteelHeavy() {
        Map<String, String> classes = classOfNeroShipsBlocks();
        for (ContentTable.Row row : ContentTable.ROWS) {
            if (!row.isBlock()) {
                continue;
            }
            if (Set.of("WOOD", "WOOL").contains(row.sound())) {
                assertEquals("light", classes.get(row.id()), row.id());
            }
            if (Set.of("METAL", "COPPER", "CHAIN").contains(row.sound())) {
                assertEquals("heavy", classes.get(row.id()), row.id());
            }
        }
    }
}
