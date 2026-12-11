package za.co.neroland.neroships.testkit;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads the repository's shipped data files from a plain-JVM test. */
public final class Resources {

    private static Path root;

    private Resources() {
    }

    public static Path root() {
        if (root == null) {
            Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
            while (dir != null && !Files.isRegularFile(dir.resolve("tools/content/manifest.json"))) {
                dir = dir.getParent();
            }
            if (dir == null) {
                throw new IllegalStateException("tools/content/manifest.json not found above the working directory");
            }
            root = dir;
        }
        return root;
    }

    public static Path data() {
        return root().resolve("common/src/main/resources/data/neroships");
    }

    public static JsonObject object(Path file) {
        try {
            JsonElement e = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
            return e.getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static JsonObject lang() {
        return object(root().resolve("common/src/main/resources/assets/neroships/lang/en_us.json"));
    }

    public static JsonObject manifest() {
        return object(root().resolve("tools/content/manifest.json"));
    }

    /** Every {@code .json} file under {@code dir}, sorted. */
    public static List<Path> jsonFiles(Path dir) {
        try (Stream<Path> s = Files.walk(dir)) {
            return s.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
