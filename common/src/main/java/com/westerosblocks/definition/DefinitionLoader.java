package com.westerosblocks.definition;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads {@code WesterosBlocks.json}: the {@code blocks} section in file order, then each
 * block set expanded into its variants. That order is the registration order and the
 * creative tab order. Loading is strict: any problem stops it, and all are reported at once.
 */
final class DefinitionLoader {
    private DefinitionLoader() {
    }

    /** A tooltip is either a plain string or an object with {@code text} and {@code format}. */
    private static final JsonDeserializer<Tooltip> TOOLTIP = (json, type, context) -> {
        if (json.isJsonPrimitive()) {
            return new Tooltip(json.getAsString(), Tooltip.DEFAULT_FORMAT);
        }
        JsonObject object = json.getAsJsonObject();
        return new Tooltip(
                object.has("text") ? object.get("text").getAsString() : "",
                object.has("format") ? object.get("format").getAsString() : Tooltip.DEFAULT_FORMAT);
    };

    static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(Tooltip.class, TOOLTIP)
            .disableHtmlEscaping()
            .create();

    static List<BlockDefinition> load(Reader reader) {
        List<String> problems = new ArrayList<>();
        JsonObject root;
        try {
            root = JsonParser.parseReader(reader).getAsJsonObject();
        } catch (JsonParseException | IllegalStateException e) {
            throw new DefinitionException(List.of("The definitions file is not valid JSON: " + e.getMessage()));
        }
        for (String key : root.keySet()) {
            if (!key.equals("blocks") && !key.equals("blockSets")) {
                problems.add("unknown section '" + key + "'");
            }
        }

        Map<String, BlockDefinition> byName = new LinkedHashMap<>();
        JsonArray blocks = section(root, "blocks", problems);
        for (int i = 0; i < blocks.size(); i++) {
            String where = "blocks[" + i + "]";
            BlockDefinition def = read(blocks.get(i), BlockDefinition.class, where, problems);
            if (def == null) {
                continue;
            }
            if (def.blockName == null || def.blockName.isEmpty()) {
                problems.add(where + " has no blockName");
            } else if (def.blockType == null || def.blockType.isEmpty()) {
                problems.add("Block '" + def.blockName + "' (" + where + ") has no blockType");
            } else {
                add(def, where, byName, problems);
            }
        }

        JsonArray sets = section(root, "blockSets", problems);
        for (int i = 0; i < sets.size(); i++) {
            String where = "blockSets[" + i + "]";
            BlockSet set = read(sets.get(i), BlockSet.class, where, problems);
            if (set == null) {
                continue;
            }
            if (set.baseBlockName == null || set.baseBlockName.isEmpty()) {
                problems.add(where + " has no baseBlockName");
                continue;
            }
            if (set.variants != null) {
                for (String variant : set.variants) {
                    if (!BlockSetExpander.variantNames().contains(variant)) {
                        problems.add("Block set '" + set.baseBlockName + "' lists unknown variant '" + variant + "'");
                    }
                }
            }
            for (BlockDefinition def : BlockSetExpander.expand(set)) {
                add(def, "block set '" + set.baseBlockName + "'", byName, problems);
            }
        }

        if (!problems.isEmpty()) {
            throw new DefinitionException(problems);
        }
        byName.values().forEach(DefinitionResolver::resolve);
        return List.copyOf(byName.values());
    }

    private static JsonArray section(JsonObject root, String name, List<String> problems) {
        JsonElement element = root.get(name);
        if (element == null || !element.isJsonArray()) {
            problems.add("missing section '" + name + "'");
            return new JsonArray();
        }
        return element.getAsJsonArray();
    }

    private static <T> T read(JsonElement json, Class<T> type, String where, List<String> problems) {
        if (!json.isJsonObject()) {
            problems.add(where + " is not an object");
            return null;
        }
        int before = problems.size();
        UnknownKeys.check(json, type, where, problems);
        try {
            T value = GSON.fromJson(json, type);
            return problems.size() == before ? value : null;
        } catch (JsonParseException e) {
            problems.add(where + " could not be read: " + e.getMessage());
            return null;
        }
    }

    private static void add(BlockDefinition def, String where, Map<String, BlockDefinition> byName,
                            List<String> problems) {
        if (byName.putIfAbsent(def.blockName, def) != null) {
            problems.add("Duplicate blockName '" + def.blockName + "' (" + where + ")");
        }
    }
}
