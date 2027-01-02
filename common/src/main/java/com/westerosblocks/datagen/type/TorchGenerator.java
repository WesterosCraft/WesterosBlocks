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
 * Block type {@code torch}: a standing torch and its partner block on a wall. A block with
 * hand-made models names them {@code base} and {@code wall}. The item shows the flat picture,
 * or the hand-made standing model.
 */
public final class TorchGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        String standing;
        String wall;
        if (block.customModel()) {
            standing = Assets.NAMESPACE + ":block/custom/" + block.name() + "/base";
            wall = Assets.NAMESPACE + ":block/custom/" + block.name() + "/wall";
            assets.blockItem(block, standing);
        } else {
            String texture = block.textures() != null && !block.textures().isEmpty()
                    ? block.textures().getFirst() : "lighting/" + block.name();
            Map<String, String> map = new LinkedHashMap<>();
            map.put("torch", Assets.textureId(texture));
            map.put("particle", Assets.textureId(texture));
            standing = Assets.modelId(block, "base");
            wall = Assets.modelId(block, "wall");
            assets.model(standing, Assets.NAMESPACE + ":block/untinted/template_torch", map);
            assets.model(wall, Assets.NAMESPACE + ":block/untinted/template_torch_wall", map);
            assets.model(Assets.itemModelId(block), "minecraft:item/generated",
                    Map.of("layer0", Assets.textureId(texture)));
            assets.blockItem(block, Assets.itemModelId(block));
        }
        assets.blockstate(block, Map.of("", List.of(Variant.of(standing))));

        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        variants.put("facing=east", List.of(Variant.of(wall)));
        variants.put("facing=south", List.of(Variant.of(wall).turnedY(90)));
        variants.put("facing=west", List.of(Variant.of(wall).turnedY(180)));
        variants.put("facing=north", List.of(Variant.of(wall).turnedY(270)));
        assets.blockstate(Companions.of(block.type(), block.name()), variants);
    }
}
