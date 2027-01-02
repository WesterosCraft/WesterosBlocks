package com.westerosblocks.datagen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

/** The files one generator run produces, by path under the output folder. */
public final class Output {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final Map<String, JsonElement> files = new TreeMap<>();

    /** Adds a file. Writing the same path twice is allowed only with the same content. */
    public void put(String path, JsonElement json) {
        JsonElement before = files.putIfAbsent(path, json);
        if (before != null && !before.equals(json)) {
            throw new IllegalStateException("Two different files were generated for " + path);
        }
    }

    public Map<String, JsonElement> files() {
        return files;
    }

    /** Writes every file under {@code root}, skipping files that already hold the same text. */
    public int writeTo(Path root) {
        int written = 0;
        try {
            for (Map.Entry<String, JsonElement> file : files.entrySet()) {
                Path path = root.resolve(file.getKey());
                String text = GSON.toJson(file.getValue()) + "\n";
                if (Files.exists(path) && Files.readString(path).equals(text)) {
                    continue;
                }
                Files.createDirectories(path.getParent());
                Files.writeString(path, text);
                written++;
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return written;
    }
}
