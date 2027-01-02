package com.westerosblocks.datagen.type;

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

/**
 * Block types {@code plant} and {@code web}: two crossed planes showing one picture. A
 * {@code layerSensitive} block has eight models per texture set, one for each height it can
 * sit at. The item shows the flat picture.
 */
public final class CrossGenerator implements BlockGenerator {
    /** The {@code layers} value of each model group: the first, unnamed group is the full height. */
    private static final int[] LAYERS = {8, 1, 2, 3, 4, 5, 6, 7};

    @Override
    public void generate(BlockDefinition block, Assets assets) {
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
