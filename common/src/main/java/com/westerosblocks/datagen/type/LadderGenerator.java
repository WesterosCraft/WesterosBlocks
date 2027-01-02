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
 * Block type {@code ladder}: a flat picture against the back of the block, turned to its
 * facing. A block with texture sets picks one at random.
 */
public final class LadderGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        List<TextureSet> sets = block.randomTextures();
        boolean random = sets != null && !sets.isEmpty();
        List<Choice> choices = new ArrayList<>();
        if (block.customModel()) {
            for (int i = 0; i < (random ? sets.size() : 1); i++) {
                choices.add(new Choice(Assets.NAMESPACE + ":block/custom/" + block.name() + "/base_v" + (i + 1), 1));
            }
        } else if (random) {
            for (int i = 0; i < sets.size(); i++) {
                int weight = sets.get(i).weight() != null ? sets.get(i).weight() : 1;
                choices.add(new Choice(model(block, assets, "base_v" + (i + 1), sets.get(i).textures().getFirst()), weight));
            }
        } else {
            boolean named = block.textures() != null && !block.textures().isEmpty();
            choices.add(new Choice(model(block, assets, "base", named ? block.textures().getFirst() : "missingno"), 1));
        }
        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        FurnaceGenerator.TURNS.forEach((facing, turn) -> variants.put("facing=" + facing,
                Assets.variants(choices, 1).stream().map(variant -> variant.turnedY(turn)).toList()));
        assets.blockstate(block, variants);
        assets.blockItem(block, choices.getFirst().model());
    }

    private static String model(BlockDefinition block, Assets assets, String name, String texture) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("texture", Assets.textureId(texture));
        map.put("particle", Assets.textureId(texture));
        String id = Assets.modelId(block, name);
        assets.model(id, Assets.NAMESPACE + (block.tinted() ? ":block/tinted/" : ":block/untinted/") + "ladder", map);
        return id;
    }
}
