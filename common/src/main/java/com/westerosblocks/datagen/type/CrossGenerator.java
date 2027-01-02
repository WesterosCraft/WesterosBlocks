package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Choice;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.StateDefinition;
import com.westerosblocks.definition.TextureSet;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block types {@code plant} and {@code web}: two crossed planes showing one picture. A
 * {@code layerSensitive} block has eight models per texture set, one for each height it can
 * sit at. A {@code hangingLayer} block has one hand-made model and seven lowered copies of it.
 * The item shows the flat picture.
 */
public final class CrossGenerator implements BlockGenerator {
    /** The {@code layers} value of each model group: the first, unnamed group is the full height. */
    private static final int[] LAYERS = {8, 1, 2, 3, 4, 5, 6, 7};

    @Override
    public void generate(BlockDefinition block, Assets assets) {
        if (block.options().hangingLayer()) {
            hangingLayers(block, assets);
            return;
        }
        boolean layered = block.options().layerSensitive();
        boolean manyStates = block.states().size() > 1;
        int rotations = block.options().rotateRandom() ? 4 : 1;

        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        if (layered) {
            for (int group = 0; group < LAYERS.length; group++) {
                List<Choice> choices = new ArrayList<>();
                for (StateDefinition state : block.states()) {
                    choices.addAll(choices(block, state, stateName(block, state, group)));
                }
                variants.put("layers=" + LAYERS[group], Assets.variants(choices, rotations));
            }
        } else if (manyStates) {
            for (StateDefinition state : block.states()) {
                List<Variant> list = Assets.variants(choices(block, state, state.id()), rotations);
                if (!list.isEmpty()) {
                    variants.put("state=" + state.id(), list);
                }
            }
        } else {
            variants.put("", Assets.variants(choices(block, block.states().getFirst(), "base"), rotations));
        }
        assets.blockstate(block, variants);

        String icon = models(block, assets, layered);
        if (icon == null) {
            icon = customIcon(block, assets);
            if (icon == null) {
                return;
            }
        }
        assets.model(Assets.itemModelId(block), "minecraft:item/generated", Map.of("layer0", Assets.textureId(icon)));
        assets.blockItem(block, Assets.itemModelId(block));
    }

    /**
     * A hanging plant: one hand-made model, drawn 2 pixels lower for each step of {@code layer}.
     * Layer 0 is the hand-made model itself; the others are copies of it with the heights moved.
     */
    private static void hangingLayers(BlockDefinition block, Assets assets) {
        StateDefinition state = block.states().getFirst();
        String name = block.states().size() > 1 ? state.id() : "base";
        String handMade = Assets.NAMESPACE + ":block/custom/" + block.name() + "/" + name + "_v1";
        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        variants.put("layer=0", List.of(new Variant(handMade, 0, 0, false, 1)));
        for (int layer = 1; layer <= 7; layer++) {
            String lowered = Assets.modelId(block, "layer" + layer + "_v1");
            assets.model(lowered, lowered(handMade, 2 * layer));
            variants.put("layer=" + layer, List.of(new Variant(lowered, 0, 0, false, 1)));
        }
        assets.blockstate(block, variants);
        assets.model(Assets.itemModelId(block), "minecraft:item/generated",
                Map.of("layer0", Assets.textureId(sets(state).getFirst().textures().getFirst())));
        assets.blockItem(block, Assets.itemModelId(block));
    }

    /** The hand-made model {@code id} with every element moved down by {@code pixels}. */
    private static JsonObject lowered(String id, int pixels) {
        String path = "/assets/" + id.replace(":", "/models/") + ".json";
        JsonObject source;
        try (InputStream in = CrossGenerator.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("No hand-made model at " + path);
            }
            source = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        JsonObject model = new JsonObject();
        for (String key : List.of("parent", "ambientocclusion", "textures", "elements")) {
            if (source.has(key)) {
                model.add(key, source.get(key));
            }
        }
        for (JsonElement entry : model.getAsJsonArray("elements")) {
            JsonObject element = entry.getAsJsonObject();
            lower(element.getAsJsonArray("from"), pixels);
            lower(element.getAsJsonArray("to"), pixels);
            if (element.has("rotation")) {
                lower(element.getAsJsonObject("rotation").getAsJsonArray("origin"), pixels);
            }
        }
        return model;
    }

    private static void lower(JsonArray point, int pixels) {
        point.set(1, new JsonPrimitive(point.get(1).getAsBigDecimal().subtract(BigDecimal.valueOf(pixels))));
    }

    private static String stateName(BlockDefinition block, StateDefinition state, int group) {
        String name = block.states().size() > 1 ? state.id() : "base";
        return group > 0 ? name + "_layer" + group : name;
    }

    private static List<TextureSet> sets(StateDefinition state) {
        return state.randomTextures() == null ? List.of() : state.randomTextures();
    }

    private static List<Choice> choices(BlockDefinition block, StateDefinition state, String name) {
        List<Choice> out = new ArrayList<>();
        List<TextureSet> sets = sets(state);
        for (int i = 0; i < sets.size(); i++) {
            String model = name + "_v" + (i + 1);
            String id = state.customModel()
                    ? Assets.NAMESPACE + ":block/custom/" + block.name() + "/" + model
                    : Assets.modelId(block, model);
            out.add(new Choice(id, sets.get(i).weight() != null ? sets.get(i).weight() : 1));
        }
        return out;
    }

    /** Writes the crossed models and returns the first texture used, or null if there is none. */
    private static String models(BlockDefinition block, Assets assets, boolean layered) {
        boolean tinted = block.colorMult() != null && !block.colorMult().isEmpty();
        String folder = Assets.NAMESPACE + (tinted ? ":block/tinted/" : ":block/untinted/");
        String first = null;
        for (int group = 0; group < (layered ? LAYERS.length : 1); group++) {
            for (StateDefinition state : block.states()) {
                if (state.customModel()) {
                    continue;
                }
                List<TextureSet> sets = sets(state);
                for (int i = 0; i < sets.size(); i++) {
                    List<String> textures = sets.get(i).textures();
                    if (textures == null || textures.isEmpty() || textures.getFirst() == null) {
                        continue;
                    }
                    if (first == null) {
                        first = textures.getFirst();
                    }
                    String texture = Assets.textureId(textures.getFirst());
                    Map<String, String> map = new LinkedHashMap<>();
                    map.put("cross", texture);
                    map.put("particle", texture);
                    assets.model(Assets.modelId(block, stateName(block, state, group) + "_v" + (i + 1)),
                            folder + (group > 0 ? "cross_layer" + group : "cross"), map);
                }
            }
        }
        return first;
    }

    /**
     * For a block with only hand-made models: the texture for its item, or null after
     * pointing the item at the hand-made model because the definition names no texture.
     */
    private static String customIcon(BlockDefinition block, Assets assets) {
        for (StateDefinition state : block.states()) {
            if (!state.customModel()) {
                continue;
            }
            List<TextureSet> sets = sets(state);
            if (!sets.isEmpty() && sets.getFirst().textures() != null && !sets.getFirst().textures().isEmpty()) {
                return sets.getFirst().textures().getFirst();
            }
            String name = block.states().size() > 1 ? state.id() : "base";
            assets.blockItem(block, Assets.NAMESPACE + ":block/custom/" + block.name() + "/" + name + "_v1");
            return null;
        }
        return null;
    }
}
