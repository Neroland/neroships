package za.co.neroland.neroships.progression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;

import za.co.neroland.neroships.testkit.Resources;

/** The NeroQuests pack follows the quest-pack contract: own namespace, keys not text, items and XP only. */
class QuestPackTest {

    static final String NS = "neroships";
    static final Set<String> OBJECTIVES = Set.of("neroquests:craft_item", "neroquests:obtain_item",
            "neroquests:gate_open", "neroquests:custom_event");
    static final Set<String> REWARDS = Set.of("neroquests:xp", "neroquests:item", "neroquests:mod_hook");
    static final Pattern KEY = Pattern.compile("[a-z0-9_.]+");

    static Path pack() {
        return Resources.data().resolve("neroquests");
    }

    @Test
    void chapterListsEveryQuestOnce() {
        JsonObject chapter = Resources.object(pack().resolve("chapters/ships_log.json"));
        assertFalse(chapter.has("allow_server_scope"));
        Set<String> listed = new HashSet<>();
        for (JsonElement e : chapter.getAsJsonArray("quests")) {
            assertTrue(listed.add(e.getAsJsonObject().get("quest").getAsString()));
        }
        List<Path> files = Resources.jsonFiles(pack().resolve("quests/ships_log"));
        assertEquals(files.size(), listed.size());
        assertTrue(files.size() >= 12 && files.size() <= 16, "12 to 16 quests");
        for (Path f : files) {
            String id = NS + ":ships_log/" + f.getFileName().toString().replace(".json", "");
            assertTrue(listed.contains(id), id);
        }
    }

    @Test
    void everyQuestKeepsTheContract() {
        JsonObject lang = Resources.lang();
        Set<String> gates = new HashSet<>();
        for (Path g : Resources.jsonFiles(Resources.data().resolve("neroland_gates"))) {
            gates.add(NS + ":" + Resources.data().resolve("neroland_gates").relativize(g).toString()
                    .replace('\\', '/').replace(".json", ""));
        }
        Set<String> quests = new HashSet<>();
        for (Path f : Resources.jsonFiles(pack().resolve("quests/ships_log"))) {
            quests.add(NS + ":ships_log/" + f.getFileName().toString().replace(".json", ""));
        }
        assertTrue(lang.has("chapter.neroships.ships_log.title"));
        for (Path f : Resources.jsonFiles(pack().resolve("quests/ships_log"))) {
            JsonObject q = Resources.object(f);
            String where = f.getFileName().toString();
            for (String k : List.of("title", "description")) {
                String key = q.get(k).getAsString();
                assertTrue(KEY.matcher(key).matches() && lang.has(key), where + " " + key);
            }
            assertEquals("player", q.get("scope").getAsString(), where);
            for (JsonElement p : q.getAsJsonArray("prerequisites")) {
                assertTrue(quests.contains(p.getAsString()), where + " prerequisite " + p);
            }
            for (JsonElement e : q.getAsJsonArray("objectives")) {
                JsonObject o = e.getAsJsonObject();
                String type = o.get("type").getAsString();
                assertTrue(OBJECTIVES.contains(type), where + " " + type);
                if (o.has("item")) {
                    assertTrue(o.get("item").getAsString().startsWith(NS + ":"), where);
                }
                if (type.equals("neroquests:gate_open")) {
                    assertTrue(gates.contains(o.get("gate").getAsString()), where + " gate");
                }
                if (type.equals("neroquests:custom_event")) {
                    assertEquals("neroships:ships_launched", o.get("channel").getAsString());
                    assertEquals("everyone", o.get("audience").getAsString());
                }
            }
            for (JsonElement e : q.getAsJsonArray("rewards")) {
                JsonObject r = e.getAsJsonObject();
                String type = r.get("type").getAsString();
                assertTrue(REWARDS.contains(type), where + " " + type);
                if (type.equals("neroquests:mod_hook")) {
                    String gate = r.get("gate").getAsString();
                    assertTrue(gate.startsWith(NS + ":hook/") && gates.contains(gate), where + " " + gate);
                }
            }
        }
    }

    @Test
    void gateFilesMatchTheMilestones() {
        Path dir = Resources.data().resolve("neroland_gates");
        for (var gate : ShipMilestones.ALL) {
            Path f = dir.resolve(gate.getPath() + ".json");
            assertTrue(Files.isRegularFile(f), f.toString());
            JsonObject g = Resources.object(f);
            assertEquals("player", g.get("scope").getAsString());
            assertFalse(g.has("requires"), "a record gate has no requires");
        }
        assertTrue(Files.isRegularFile(dir.resolve("hook/starter_rigging.json")));
        assertEquals(ShipMilestones.ALL.size() + 1, Resources.jsonFiles(dir).size());
    }

    @Test
    void trophiesNameShippedGatesAndKeys() {
        JsonObject lang = Resources.lang();
        Set<String> ids = new HashSet<>();
        for (Path f : Resources.jsonFiles(Resources.data().resolve("neroland_trophies"))) {
            JsonObject t = Resources.object(f);
            ids.add(NS + ":" + f.getFileName().toString().replace(".json", ""));
            assertTrue(lang.has(t.get("title").getAsString()) && lang.has(t.get("description").getAsString()));
            if (t.has("trigger")) {
                String gate = t.getAsJsonObject("trigger").get("gate").getAsString();
                assertTrue(Files.isRegularFile(Resources.data().resolve("neroland_gates/"
                        + gate.substring(NS.length() + 1) + ".json")), gate);
            }
        }
        JsonObject c = Resources.object(Resources.data().resolve("neroland_trophy_collections/shipwright.json"));
        for (JsonElement m : c.getAsJsonArray("members")) {
            assertTrue(ids.contains(m.getAsString()), m.toString());
        }
        assertTrue(ids.contains(c.get("trophy").getAsString()));
        assertFalse(ids.contains(NS + ":shipwright"), "a collection id differs from every trophy id");
    }
}
