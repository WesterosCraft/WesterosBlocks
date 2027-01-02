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

/** Block type {@code slab}: a bottom, a top and a double model per state and texture set. */
public final class SlabGenerator implements BlockGenerator {
    private static final List<String> HALVES = List.of("bottom", "top", "double");

    @Override
    public void generate(BlockDefinition block, Assets assets) {
        boolean manyStates = block.states().size() > 1;
        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        for (String half : HALVES) {
            if (manyStates) {
                for (StateDefinition state : block.states()) {
                    variants.put("state=" + state.id() + ",type=" + half,
                            Assets.variants(choices(block, List.of(state), half), 1));
                }
            } else {
                variants.put("type=" + half, Assets.variants(choices(block, block.states(), half), 1));
            }
        }
        assets.blockstate(block, variants);

        boolean tinted = block.tinted();
        boolean ambientOcclusion = block.ambientOcclusion() || tinted;
        for (StateDefinition state : block.states()) {
            if (block.customModel() || state.customModel()) {
                continue;
            }
            List<TextureSet> sets = state.randomTextures() == null ? List.of() : state.randomTextures();
            for (int i = 0; i < sets.size(); i++) {
                Map<String, String> textures = Assets.sixFaces(sets.get(i).textures());
                boolean overlay = state.hasOverlayTextures();
                if (overlay) {
                    Assets.addOverlay(textures, state.overlayTextures());
                }
                String folder = "westerosblocks:block/" + (tinted ? "tinted/" : "untinted/");
                String bottom, top, full;
                if (overlay) {
                    bottom = folder + "half_slab_overlay";
                    top = folder + "upper_slab_overlay";
                    full = folder + "cube_overlay";
                } else if (tinted) {
                    bottom = folder + "half_slab";
                    top = folder + "upper_slab";
                    full = folder + "cube";
                } else {
                    bottom = folder + "slab";
                    top = folder + "slab_top";
                    full = "minecraft:block/cube";
                }
                assets.model(Assets.modelId(block, name(state, i, "bottom")), bottom, textures, ambientOcclusion);
                assets.model(Assets.modelId(block, name(state, i, "top")), top, textures, ambientOcclusion);
                assets.model(Assets.modelId(block, name(state, i, "double")), full, textures, ambientOcclusion);
            }
        }
        assets.blockItem(block, Assets.modelId(block, name(block.states().getFirst(), 0, "bottom")));
    }

    private static List<Choice> choices(BlockDefinition block, List<StateDefinition> states, String half) {
        List<Choice> out = new ArrayList<>();
        for (StateDefinition state : states) {
            List<TextureSet> sets = state.randomTextures() == null ? List.of() : state.randomTextures();
            for (int i = 0; i < sets.size(); i++) {
                int weight = sets.get(i).weight() != null ? sets.get(i).weight() : 1;
                out.add(new Choice(Assets.modelId(block, name(state, i, half)), weight));
            }
        }
        return out;
    }

    /** {@code bottom_v1} for the first set of a block without states, else {@code lit_v2_bottom}. */
    private static String name(StateDefinition state, int setIndex, String half) {
        if (setIndex == 0 && state.id().equals("base")) {
            return half + "_v1";
        }
        return state.id() + "_v" + (setIndex + 1) + "_" + half;
    }
}
