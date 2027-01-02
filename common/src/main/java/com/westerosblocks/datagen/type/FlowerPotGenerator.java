package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Choice;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.TextureSet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block type {@code flowerpot}: textures are soil, pot and, when there is a third one, the
 * plant. Pots are always turned at random.
 */
public final class FlowerPotGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        List<Choice> choices = new ArrayList<>();
        List<TextureSet> sets = block.randomTextures();
        if (sets != null && !sets.isEmpty()) {
            for (int i = 0; i < sets.size(); i++) {
                int weight = sets.get(i).weight() != null ? sets.get(i).weight() : 1;
                choices.add(new Choice(model(block, assets, "base_v" + (i + 1), sets.get(i).textures()), weight));
            }
        } else if (block.textures() != null && !block.textures().isEmpty()) {
            choices.add(new Choice(model(block, assets, "base", block.textures()), 1));
        } else {
            throw new IllegalStateException("Flower pot '" + block.name() + "' needs textures");
        }
        assets.blockstate(block, Map.of("", Assets.variants(choices, 4)));
        assets.blockItem(block, choices.getFirst().model());
    }

    private static String model(BlockDefinition block, Assets assets, String name, List<String> textures) {
        boolean empty = textures.size() == 2;
        Map<String, String> map = new LinkedHashMap<>();
        map.put("dirt", Assets.textureId(textures.get(0)));
        map.put("flowerpot", Assets.textureId(textures.get(1)));
        if (!empty) {
            map.put("plant", Assets.textureId(textures.get(2)));
        }
        map.put("particle", Assets.textureId(textures.get(1)));
        String id = Assets.modelId(block, name);
        assets.model(id, Assets.NAMESPACE + (block.tinted() ? ":block/tinted/" : ":block/untinted/")
                + (empty ? "flower_pot" : "flower_pot_cross"), map);
        return id;
    }
}
