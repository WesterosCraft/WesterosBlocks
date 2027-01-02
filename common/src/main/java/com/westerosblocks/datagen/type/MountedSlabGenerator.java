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
 * Block type {@code mounted_slab}: a half-height block on a wall, in the top or bottom half.
 * Every such block has hand-made models named {@code top_vN} and {@code bottom_vN}.
 */
public final class MountedSlabGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        StateDefinition state = block.states().getFirst();
        if (!block.customModel() && !state.customModel()) {
            throw new IllegalStateException("Block '" + block.name()
                    + "': a mounted_slab needs isCustomModel; generated models are not written for this type");
        }
        List<TextureSet> sets = block.randomTextures() != null && !block.randomTextures().isEmpty()
                ? block.randomTextures()
                : state.randomTextures() != null ? state.randomTextures() : List.of();
        String folder = Assets.NAMESPACE + ":block/custom/" + block.name() + "/";
        List<Choice> tops = new ArrayList<>();
        List<Choice> bottoms = new ArrayList<>();
        for (int i = 0; i < Math.max(sets.size(), 1); i++) {
            int weight = i < sets.size() && sets.get(i).weight() != null ? sets.get(i).weight() : 1;
            tops.add(new Choice(folder + "top_v" + (i + 1), weight));
            bottoms.add(new Choice(folder + "bottom_v" + (i + 1), weight));
        }
        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        FurnaceGenerator.TURNS.forEach((facing, turn) -> {
            variants.put("facing=" + facing + ",half=bottom",
                    Assets.variants(bottoms, 1).stream().map(variant -> variant.turnedY(turn)).toList());
            variants.put("facing=" + facing + ",half=top",
                    Assets.variants(tops, 1).stream().map(variant -> variant.turnedY(turn)).toList());
        });
        assets.blockstate(block, variants);
        assets.blockItem(block, bottoms.getFirst().model());
    }
}
