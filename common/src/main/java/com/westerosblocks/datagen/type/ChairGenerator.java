package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Choice;
import com.westerosblocks.datagen.Assets.Part;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.TextureSet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block type {@code chair}: a chair that turns in sixteen steps. One model serves the four
 * straight steps and another every step between them.
 */
public final class ChairGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        String texture = Assets.textureId(first(block));
        Map<String, String> map = new LinkedHashMap<>();
        map.put("all", texture);
        map.put("particle", texture);
        String cardinal = Assets.modelId(block, "cardinal");
        String diagonal = Assets.modelId(block, "diagonal");
        assets.model(cardinal, Assets.NAMESPACE + ":block/chair/simple_chair", map);
        assets.model(diagonal, Assets.NAMESPACE + ":block/chair/simple_chair_45", map);
        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        for (int rotation = 0; rotation < 16; rotation++) {
            variants.put("rotation=" + rotation,
                    List.of(Variant.of(rotation % 4 == 0 ? cardinal : diagonal).turnedY(rotation / 4 * 90)));
        }
        assets.blockstate(block, variants);
        assets.blockItem(block, cardinal);
    }

    static String first(BlockDefinition block) {
        return block.textures() != null && !block.textures().isEmpty() ? block.textures().getFirst() : "missingno";
    }
}
