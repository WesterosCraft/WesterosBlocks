package com.westerosblocks.datagen.type;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Choice;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.StateDefinition;
import com.westerosblocks.definition.TextureSet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Block type {@code layer}: one box model per layer count and texture set, two pixels per layer. */
public final class LayerGenerator implements BlockGenerator {
    private static final int LAYERS = 8;

    @Override
    public void generate(BlockDefinition block, Assets assets) {
        StateDefinition state = block.states().getFirst();
        List<TextureSet> sets = state.randomTextures() == null ? List.of() : state.randomTextures();
        boolean custom = block.customModel();

        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        for (int layer = 1; layer <= LAYERS; layer++) {
            List<Choice> choices = new ArrayList<>();
            if (custom) {
                choices.add(new Choice(Assets.NAMESPACE + ":block/custom/" + block.name() + "/layer" + layer + "_v1", 1));
            } else {
                for (int i = 0; i < sets.size(); i++) {
                    List<String> textures = sets.get(i).textures();
                    if (textures == null || textures.isEmpty()) {
                        continue;
                    }
                    String id = Assets.modelId(block, "layer" + layer + "_v" + (i + 1));
                    assets.model(id, model(textures, layer, block.tinted()));
                    choices.add(new Choice(id, sets.get(i).weight() != null ? sets.get(i).weight() : 1));
                }
            }
            if (!choices.isEmpty()) {
                variants.put("layers=" + layer, Assets.variants(choices, 1));
            }
        }
        assets.blockstate(block, variants);
        assets.blockItem(block, custom
                ? Assets.NAMESPACE + ":block/custom/" + block.name() + "/layer1_v1"
                : Assets.modelId(block, "layer1_v1"));
    }

    private static JsonObject model(List<String> textures, int layer, boolean tinted) {
        JsonObject json = new JsonObject();
        json.addProperty("parent", "minecraft:block/thin_block");
        JsonObject map = new JsonObject();
        for (int i = 0; i < Math.max(6, textures.size()); i++) {
            map.addProperty("txt" + i, "westerosblocks:block/" + Assets.texture(textures, i));
        }
        map.addProperty("particle", "westerosblocks:block/" + textures.getFirst());
        json.add("textures", map);

        float top = 16f / LAYERS * layer;
        JsonObject element = new JsonObject();
        element.add("from", array(0, 0, 0));
        element.add("to", array(16, top, 16));
        JsonObject faces = new JsonObject();
        faces.add("down", face(0, "#txt0", "down", tinted));
        faces.add("up", face(0, "#txt1", layer >= LAYERS ? "up" : null, tinted));
        faces.add("north", face(16 - top, "#txt2", "north", tinted));
        faces.add("south", face(16 - top, "#txt3", "south", tinted));
        faces.add("west", face(16 - top, "#txt4", "west", tinted));
        faces.add("east", face(16 - top, "#txt5", "east", tinted));
        element.add("faces", faces);
        JsonArray elements = new JsonArray();
        elements.add(element);
        json.add("elements", elements);
        return json;
    }

    private static JsonObject face(float v0, String texture, String cullface, boolean tinted) {
        JsonObject face = new JsonObject();
        face.add("uv", array(0f, v0, 16f, 16f));
        face.addProperty("texture", texture);
        if (cullface != null) {
            face.addProperty("cullface", cullface);
        }
        if (tinted) {
            face.addProperty("tintindex", 0);
        }
        return face;
    }

    private static JsonArray array(Number... values) {
        JsonArray array = new JsonArray();
        for (Number value : values) {
            array.add(value);
        }
        return array;
    }
}
