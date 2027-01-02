package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.Companions;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block type {@code bunting}: a wall model for the block and a ceiling model for its
 * ceiling partner. The second texture, when there is one, is the ceiling's.
 */
public final class BuntingGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        List<String> textures = block.textures();
        String wall = model(block, assets, "wall_v1", "bunting_wall", textures.get(0));
        assets.blockstate(block, turned(wall));
        assets.blockItem(block, wall);

        String ceiling = model(block, assets, "ceiling_v1", "bunting_ceiling",
                textures.size() > 1 ? textures.get(1) : textures.get(0));
        assets.blockstate(Companions.of(block.type(), block.name()), turned(ceiling));
    }

    private static String model(BlockDefinition block, Assets assets, String name, String parent, String texture) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("0", Assets.textureId(texture));
        map.put("particle", Assets.textureId(texture));
        String id = Assets.modelId(block, name);
        assets.model(id, Assets.NAMESPACE + ":block/buntings/" + parent, map);
        return id;
    }

    private static Map<String, List<Variant>> turned(String model) {
        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        FurnaceGenerator.TURNS.forEach((facing, turn) ->
                variants.put("facing=" + facing, List.of(Variant.of(model).turnedY(turn))));
        return variants;
    }
}
