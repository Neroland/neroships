package za.co.neroland.neroships.registry;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

/** Finds the repository's own files from wherever the test runs (Gradle runs it in a loader node's folder). */
final class RepoFiles {

    private static Path root;

    private RepoFiles() {
    }

    static Path root() {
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

    static Path resources() {
        return root().resolve("common/src/main/resources");
    }

    static JsonElement json(Path file) {
        try {
            return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + root().relativize(file), e);
        }
    }
}
