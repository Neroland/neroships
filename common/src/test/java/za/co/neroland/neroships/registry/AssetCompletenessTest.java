package za.co.neroland.neroships.registry;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;

/**
 * Every content id has its name and tooltip in {@code en_us.json}, an item definition, and (a block) a blockstate and a
 * loot table; every model those name exists, and every texture a model names is painted.
 */
class AssetCompletenessTest {

    private static final String NS = "neroships";

    @Test
    void everyIdHasItsResources() {
        Path res = RepoFiles.resources();
        Path assets = res.resolve("assets/" + NS);
        JsonObject lang = RepoFiles.json(assets.resolve("lang/en_us.json")).getAsJsonObject();
        List<String> missing = new ArrayList<>();
        for (ContentTable.Row row : ContentTable.ROWS) {
            String kind = row.isBlock() ? "block" : "item";
            String key = kind + "." + NS + "." + row.id();
            for (String k : List.of(key, key + ".tooltip")) {
                if (!lang.has(k) || lang.get(k).getAsString().isBlank()) {
                    missing.add("lang " + k);
                }
            }
            Path item = assets.resolve("items/" + row.id() + ".json");
            if (!Files.isRegularFile(item)) {
                missing.add("item definition " + row.id());
            } else {
                collectModels(RepoFiles.json(item), missing, assets);
            }
            if (row.isBlock()) {
                Path state = assets.resolve("blockstates/" + row.id() + ".json");
                if (!Files.isRegularFile(state)) {
                    missing.add("blockstate " + row.id());
                } else {
                    collectModels(RepoFiles.json(state), missing, assets);
                }
                if (!Files.isRegularFile(res.resolve("data/" + NS + "/loot_table/blocks/" + row.id() + ".json"))) {
                    missing.add("loot table " + row.id());
                }
            }
        }
        if (!missing.isEmpty()) {
            fail("missing resources:\n" + String.join("\n", missing));
        }
    }

    @Test
    void helmTagListsTheThreeHelms() {
        JsonObject tag = RepoFiles.json(RepoFiles.resources().resolve("data/" + NS + "/tags/block/helms.json"))
                .getAsJsonObject();
        List<String> values = new ArrayList<>();
        tag.getAsJsonArray("values").forEach(v -> values.add(v.getAsString()));
        for (ContentTable.Row row : ContentTable.ROWS) {
            assertTrue(values.contains(NS + ":" + row.id()) == row.has("helm"), row.id());
        }
    }

    /** Checks every {@code "model": "ns:path"} under {@code node}, and the textures of each model found. */
    private static void collectModels(JsonElement node, List<String> missing, Path assets) {
        if (node.isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : node.getAsJsonObject().entrySet()) {
                if (e.getKey().equals("model") && e.getValue().isJsonPrimitive()) {
                    checkModel(e.getValue().getAsString(), missing, assets);
                } else {
                    collectModels(e.getValue(), missing, assets);
                }
            }
        } else if (node.isJsonArray()) {
            node.getAsJsonArray().forEach(v -> collectModels(v, missing, assets));
        }
    }

    private static void checkModel(String ref, List<String> missing, Path assets) {
        if (!ref.startsWith(NS + ":")) {
            return;
        }
        Path model = assets.resolve("models/" + ref.substring(NS.length() + 1) + ".json");
        if (!Files.isRegularFile(model)) {
            missing.add("model " + ref);
            return;
        }
        JsonObject json = RepoFiles.json(model).getAsJsonObject();
        if (json.has("parent")) {
            checkModel(json.get("parent").getAsString(), missing, assets);
        }
        if (json.has("textures")) {
            for (Map.Entry<String, JsonElement> t : json.getAsJsonObject("textures").entrySet()) {
                String tex = t.getValue().getAsString();
                if (tex.startsWith(NS + ":")
                        && !Files.isRegularFile(assets.resolve("textures/" + tex.substring(NS.length() + 1) + ".png"))) {
                    missing.add("texture " + tex + " (" + ref + ")");
                }
            }
        }
    }
}
