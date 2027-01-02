package com.westerosblocks.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.StateDefinition;
import com.westerosblocks.definition.TextureSet;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Builds the JSON of blockstate, model and item files and the ids they use. Everything
 * the generators write goes through here, so file layout and naming live in one place.
 */
public final class Assets {
    public static final String NAMESPACE = "westerosblocks";

    private final Output output;

    public Assets(Output output) {
        this.output = output;
    }

    /** One entry of a blockstate variant: a model, turned and weighted. */
    public record Variant(String model, int x, int y, boolean uvlock, int weight) {
        public static Variant of(String model) {
            return new Variant(model, 0, 0, false, 1);
        }

        public Variant turnedY(int degrees) {
            return new Variant(model, x, Math.floorMod(y + degrees, 360), uvlock, weight);
        }

        JsonObject toJson() {
            JsonObject json = new JsonObject();
            json.addProperty("model", model);
            if (x != 0) json.addProperty("x", x);
            if (y != 0) json.addProperty("y", y);
            if (uvlock) json.addProperty("uvlock", true);
            if (weight > 1) json.addProperty("weight", weight);
            return json;
        }
    }

    /** A model and how often it is picked when a state has several texture sets. */
    public record Choice(String model, int weight) {
    }

    /** {@code westerosblocks:block/<block>/<name>}: where a block's own models live. */
    public static String modelId(BlockDefinition block, String name) {
        return NAMESPACE + ":block/" + block.name() + "/" + name;
    }

    /** A texture named in a definition: ours unless it carries a namespace. */
    public static String textureId(String texture) {
        if (texture == null || texture.isBlank()) {
            throw new IllegalArgumentException("A texture name is missing");
        }
        return texture.contains(":") ? texture : NAMESPACE + ":block/" + texture;
    }

    /** The texture at {@code index}, or the last one when the list is shorter. */
    public static String texture(List<String> textures, int index) {
        return textures.get(Math.min(index, textures.size() - 1));
    }

    /** {@code base_v1}, {@code lit_v2}: the model name for a state's texture set. */
    public static String setName(StateDefinition state, int setIndex) {
        return state.id() + "_v" + (setIndex + 1);
    }

    /**
     * The variants for a list of model choices: each choice once per rotation step. Weights
     * matter only when there is more than one choice.
     */
    public static List<Variant> variants(List<Choice> choices, int rotations) {
        List<Variant> out = new ArrayList<>();
        for (Choice choice : choices) {
            int weight = choices.size() > 1 ? Math.max(choice.weight(), 1) : 1;
            for (int turn = 0; turn < rotations; turn++) {
                out.add(new Variant(choice.model(), 0, turn * 90, false, weight));
            }
        }
        return out;
    }

    /** One choice per texture set of the state, named by {@code modelName}. */
    public static List<Choice> choices(BlockDefinition block, StateDefinition state, String folder) {
        List<Choice> out = new ArrayList<>();
        List<TextureSet> sets = state.randomTextures() == null ? List.of() : state.randomTextures();
        for (int i = 0; i < sets.size(); i++) {
            int weight = sets.get(i).weight() != null ? sets.get(i).weight() : 1;
            out.add(new Choice(modelId(block, folder + setName(state, i)), weight));
        }
        return out;
    }

    public void model(String id, String parent, Map<String, String> textures) {
        JsonObject json = new JsonObject();
        json.addProperty("parent", parent);
        if (!textures.isEmpty()) {
            JsonObject map = new JsonObject();
            new TreeMap<>(textures).forEach(map::addProperty);
            json.add("textures", map);
        }
        output.put("assets/" + namespace(id) + "/models/" + path(id) + ".json", json);
    }

    /**
     * A {@code variants} blockstate file.
     *
     * @param variants state selector, such as {@code state=lit,symmetrical=true} or the empty
     *                 string for every state, to the models shown for it
     */
    public void blockstate(BlockDefinition block, Map<String, List<Variant>> variants) {
        JsonObject map = new JsonObject();
        new TreeMap<>(variants).forEach((key, list) -> {
            if (list.isEmpty()) {
                throw new IllegalStateException("Block '" + block.name() + "' has no model for state '" + key + "'");
            }
            JsonElement value;
            if (list.size() == 1) {
                value = list.getFirst().toJson();
            } else {
                JsonArray array = new JsonArray();
                list.forEach(variant -> array.add(variant.toJson()));
                value = array;
            }
            map.add(key, value);
        });
        JsonObject json = new JsonObject();
        json.add("variants", map);
        output.put("assets/" + NAMESPACE + "/blockstates/" + block.name() + ".json", json);
    }

    /** The item definition for a block's item, drawing it as one of the block's models. */
    public void blockItem(BlockDefinition block, String model) {
        JsonObject modelJson = new JsonObject();
        modelJson.addProperty("type", "minecraft:model");
        modelJson.addProperty("model", model);
        JsonObject json = new JsonObject();
        json.add("model", modelJson);
        output.put("assets/" + NAMESPACE + "/items/" + block.name() + ".json", json);
    }

    private static String namespace(String id) {
        return id.substring(0, id.indexOf(':'));
    }

    private static String path(String id) {
        return id.substring(id.indexOf(':') + 1);
    }
}
