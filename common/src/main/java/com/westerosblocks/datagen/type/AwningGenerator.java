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
 * Block type {@code awning}: a slanted cloth roof in the top or bottom half of its block,
 * slanted or raised. Textures are the cloth, then its side.
 */
public final class AwningGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        List<String> t = block.textures();
        String cloth = Assets.textureId(t != null && !t.isEmpty() ? t.get(0) : "wool/red/all");
        String side = Assets.textureId(t != null && t.size() > 1 ? t.get(1) : "awning/red_awning_side");
        Map<String, String> map = new LinkedHashMap<>();
        map.put("1", cloth);
        map.put("2", side);
        map.put("particle", cloth);
        String folder = Assets.NAMESPACE + ":block/awnings/";
        assets.model(Assets.modelId(block, "top"), folder + "awning_slanted", map);
        assets.model(Assets.modelId(block, "bottom"), folder + "awning_slanted_bottom", map);
        assets.model(Assets.modelId(block, "top_raised"), folder + "awning_raised", map);
        assets.model(Assets.modelId(block, "bottom_raised"), folder + "awning_raised_bottom", map);
        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        FurnaceGenerator.TURNS.forEach((facing, turn) -> {
            for (String half : List.of("top", "bottom")) {
                for (boolean raised : new boolean[] {false, true}) {
                    variants.put("facing=" + facing + ",half=" + half + ",raised=" + raised, List.of(
                            Variant.of(Assets.modelId(block, half + (raised ? "_raised" : ""))).turnedY(turn)));
                }
            }
        });
        assets.blockstate(block, variants);
        assets.blockItem(block, Assets.modelId(block, "bottom"));
    }
}
