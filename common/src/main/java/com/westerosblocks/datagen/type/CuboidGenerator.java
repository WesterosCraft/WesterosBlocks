package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Choice;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.datagen.CuboidModels;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.Cuboid;
import com.westerosblocks.definition.StateDefinition;
import com.westerosblocks.definition.TextureSet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block type {@code cuboid}: a model of boxes per state and texture set. A block that
 * names no boxes gets a plain cube. The types that turn a cuboid block to face a direction
 * build on this class.
 */
public class CuboidGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        Map<String, List<Choice>> byState = models(block, assets);
        if (byState.isEmpty()) {
            byState.put("base", List.of(new Choice(Assets.modelId(block, "base_v1"), 1)));
        }
        int rotations = block.options().rotateRandom() ? 4 : 1;
        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        if (block.states().size() > 1) {
            byState.forEach((state, choices) -> variants.put("state=" + state, Assets.variants(choices, rotations)));
        } else {
            variants.put("", Assets.variants(byState.values().iterator().next(), rotations));
        }
        assets.blockstate(block, variants);
        assets.blockItem(block, byState.values().iterator().next().getFirst().model());
    }

    /** The boxes the models are made of. Null means the block's own cuboids. */
    protected List<Cuboid> cuboids(BlockDefinition block) {
        return null;
    }

    /** Added to every model name, after the state id. */
    protected String nameSuffix() {
        return "";
    }

    /** The turn built into a state's models, in degrees. Null for none. */
    protected Float modelRotation(StateDefinition state) {
        return state.rotYOffsetOrNull() != null ? state.rotYOffsetOrNull().floatValue() : null;
    }

    /** Writes every model of the block and returns the models of each state, in state order. */
    protected final Map<String, List<Choice>> models(BlockDefinition block, Assets assets) {
        boolean manyStates = block.states().size() > 1;
        Map<String, List<Choice>> byState = new LinkedHashMap<>();
        for (StateDefinition state : block.states()) {
            String prefix = (manyStates ? state.id() : "base") + nameSuffix();
            List<Choice> choices = new ArrayList<>();
            List<TextureSet> sets = state.randomTextures() == null ? List.of() : state.randomTextures();
            if (sets.isEmpty() && state.customModel()) {
                // A hand-made model needs no textures from the definition.
                choices.add(new Choice(Assets.NAMESPACE + ":block/custom/" + block.name() + "/" + prefix + "_v1", 1));
            }
            for (int i = 0; i < sets.size(); i++) {
                String name = prefix + "_v" + (i + 1);
                int weight = sets.get(i).weight() != null ? sets.get(i).weight() : 1;
                if (state.customModel()) {
                    choices.add(new Choice(Assets.NAMESPACE + ":block/custom/" + block.name() + "/" + name, weight));
                    continue;
                }
                List<String> textures = sets.get(i).textures();
                if (textures == null || textures.isEmpty()) {
                    continue;
                }
                String id = Assets.modelId(block, name);
                boolean stateCuboids = state.cuboids() != null && !state.cuboids().isEmpty();
                if (CuboidModels.hasCuboids(block) || stateCuboids) {
                    List<Cuboid> boxes = cuboids(block) != null ? cuboids(block) : block.cuboids();
                    Float rotation = modelRotation(state);
                    CuboidModels.write(assets, id, block, textures, boxes, rotation);
                } else if (textures.size() == 1) {
                    assets.model(id, "minecraft:block/cube_all", Map.of("all", Assets.textureId(textures.getFirst())));
                } else {
                    Map<String, String> faces = new LinkedHashMap<>();
                    faces.put("down", Assets.textureId(Assets.texture(textures, 0)));
                    faces.put("up", Assets.textureId(Assets.texture(textures, 1)));
                    faces.put("north", Assets.textureId(Assets.texture(textures, 2)));
                    faces.put("south", Assets.textureId(Assets.texture(textures, 3)));
                    faces.put("west", Assets.textureId(Assets.texture(textures, 4)));
                    faces.put("east", Assets.textureId(Assets.texture(textures, 5)));
                    faces.put("particle", faces.get("down"));
                    assets.model(id, "minecraft:block/cube", faces);
                }
                choices.add(new Choice(id, weight));
            }
            if (!choices.isEmpty()) {
                byState.put(state.id(), choices);
            }
        }
        return byState;
    }
}
