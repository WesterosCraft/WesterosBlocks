package com.westerosblocks.datagen;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.Definitions;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Writes the Polytone files that tint blocks and their items by biome: one block modifier
 * and one item modifier per colormap, listing the blocks it colours. A block names its
 * colormap with {@code colorMult}, or one per tint index with {@code colorMults};
 * color_maps.json adds vanilla blocks.
 */
public final class PolytoneGenerator {
    private PolytoneGenerator() {
    }

    private record ColorMaps(List<Entry> colorMaps) {
        record Entry(List<String> blockNames, String colorMult) {
        }
    }

    /** @param types only blocks of these types are listed; the others are not registered yet */
    public static void generate(Definitions definitions, Set<String> types, Output output) {
        Map<String, List<String>> single = new LinkedHashMap<>();
        Map<List<String>, List<String>> indexed = new LinkedHashMap<>();
        for (BlockDefinition block : definitions.all()) {
            if (TagGenerator.TEST_TAB.equals(block.creativeTab()) || !types.contains(block.type())) {
                continue;
            }
            String id = Assets.NAMESPACE + ":" + block.name();
            if (!block.colorMults().isEmpty()) {
                List<String> maps = block.colorMults().stream().map(PolytoneGenerator::colormap).toList();
                indexed.computeIfAbsent(maps, k -> new ArrayList<>()).add(id);
            } else if (block.colorMult() != null && !block.colorMult().isEmpty()) {
                single.computeIfAbsent(colormap(block.colorMult()), k -> new ArrayList<>()).add(id);
            }
        }
        for (ColorMaps.Entry entry : load().colorMaps()) {
            // A hex colour is a fixed tint, not a colormap; Polytone has nothing to do for it.
            if (entry.colorMult() == null || entry.colorMult().startsWith("#") || entry.blockNames() == null) {
                continue;
            }
            single.computeIfAbsent(colormap(entry.colorMult()), k -> new ArrayList<>()).addAll(entry.blockNames());
        }

        single.forEach((map, blocks) ->
                write(output, map + "_tinted_blocks", blocks, new JsonPrimitive(Assets.NAMESPACE + ":" + map)));
        indexed.forEach((maps, blocks) -> {
            JsonObject byIndex = new JsonObject();
            for (int i = 0; i < maps.size(); i++) {
                byIndex.addProperty(String.valueOf(i), Assets.NAMESPACE + ":" + maps.get(i));
            }
            write(output, String.join("__", maps) + "_tinted_blocks", blocks, byIndex);
        });
    }

    private static void write(Output output, String file, List<String> blocks, JsonElement colormap) {
        Collections.sort(blocks);
        JsonArray targets = new JsonArray();
        blocks.forEach(targets::add);
        for (String folder : List.of("block_modifiers", "item_modifiers")) {
            JsonObject json = new JsonObject();
            json.add("colormap", colormap);
            json.add("targets", targets);
            output.put("assets/" + Assets.NAMESPACE + "/polytone/" + folder + "/" + file + ".json", json);
        }
    }

    /** {@code westerosblocks:block/colormap/grass} and {@code westerosblocks:grass} both name {@code grass}. */
    private static String colormap(String colorMult) {
        String id = colorMult.substring(colorMult.indexOf(':') + 1);
        return id.substring(id.lastIndexOf('/') + 1);
    }

    private static ColorMaps load() {
        try (Reader reader = new InputStreamReader(
                PolytoneGenerator.class.getResourceAsStream("/definitions/color_maps.json"), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, ColorMaps.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
