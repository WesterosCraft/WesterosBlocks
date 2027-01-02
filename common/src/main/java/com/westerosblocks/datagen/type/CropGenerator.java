package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Choice;
import com.westerosblocks.datagen.Assets.Part;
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
 * Block type {@code crop}: four upright planes in a square showing one picture, as vanilla
 * wheat. A {@code layerSensitive} block has eight models per texture set, one for each
 * height it can sit at. The item is drawn as the first model.
 */
public final class CropGenerator implements BlockGenerator {
    private static final int[] LAYERS = {8, 1, 2, 3, 4, 5, 6, 7};

    @Override
    public void generate(BlockDefinition block, Assets assets) {
        boolean layered = block.options().layerSensitive();
        boolean manyStates = block.states().size() > 1;
        int rotations = block.options().rotateRandom() ? 4 : 1;

        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        for (int layer : layered ? LAYERS : new int[] {8}) {
            String layerKey = layered ? "layers=" + layer : "";
            if (manyStates) {
                for (StateDefinition state : block.states()) {
                    List<Variant> list = Assets.variants(choices(block, state, layer), rotations);
                    if (!list.isEmpty()) {
                        variants.put((layered ? layerKey + "," : "") + "state=" + state.id(), list);
                    }
                }
            } else {
                variants.put(layerKey, Assets.variants(choices(block, block.states().getFirst(), layer), rotations));
            }
        }
        assets.blockstate(block, variants);

        String folder = Assets.NAMESPACE + (block.tinted() ? ":block/tinted/" : ":block/untinted/");
        for (StateDefinition state : block.states()) {
            if (state.customModel()) {
                continue;
            }
            for (int layer : layered ? LAYERS : new int[] {8}) {
                List<TextureSet> sets = sets(state);
                for (int i = 0; i < sets.size(); i++) {
                    if (empty(sets.get(i))) {
                        continue;
                    }
                    String texture = Assets.textureId(sets.get(i).textures().getFirst());
                    Map<String, String> map = new LinkedHashMap<>();
                    map.put("crop", texture);
                    map.put("particle", texture);
                    assets.model(Assets.modelId(block, name(state, layer) + "_v" + (i + 1)),
                            folder + (layer != 8 ? "crop_layer" + layer : "crop"), map);
                }
            }
        }
        assets.blockItem(block, Assets.modelId(block, block.states().getFirst().id() + "_v1"));
    }

    private static String name(StateDefinition state, int layer) {
        return layer != 8 ? state.id() + "_layer" + layer : state.id();
    }

    private static List<TextureSet> sets(StateDefinition state) {
        return state.randomTextures() == null ? List.of() : state.randomTextures();
    }

    private static boolean empty(TextureSet set) {
        return set == null || set.textures() == null || set.textures().isEmpty();
    }

    private static List<Choice> choices(BlockDefinition block, StateDefinition state, int layer) {
        List<Choice> out = new ArrayList<>();
        List<TextureSet> sets = sets(state);
        for (int i = 0; i < sets.size(); i++) {
            if (empty(sets.get(i))) {
                continue;
            }
            String model = name(state, layer) + "_v" + (i + 1);
            out.add(new Choice(state.customModel()
                    ? Assets.NAMESPACE + ":block/custom/" + block.name() + "/" + model
                    : Assets.modelId(block, model),
                    sets.get(i).weight() != null ? sets.get(i).weight() : 1));
        }
        return out;
    }
}
