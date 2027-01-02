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
 * Block type {@code fan}: a flat fan lying on the floor, and its partner block standing out
 * from a wall. Both show the first texture. The item shows the flat picture.
 */
public final class FanGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        String texture;
        if (block.randomTextures() != null && !block.randomTextures().isEmpty()) {
            texture = block.randomTextures().getFirst().textures().getFirst();
        } else if (block.textures() != null && !block.textures().isEmpty()) {
            texture = block.textures().getFirst();
        } else {
            texture = "fan/" + block.name().replace("_fan", "");
        }
        Map<String, String> map = new LinkedHashMap<>();
        map.put("fan", Assets.textureId(texture));
        map.put("particle", Assets.textureId(texture));

        String floor = Assets.modelId(block, block.name());
        assets.model(floor, Assets.NAMESPACE + ":block/untinted/fan", map);
        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        variants.put("waterlogged=false", List.of(Variant.of(floor)));
        variants.put("waterlogged=true", List.of(Variant.of(floor)));
        assets.blockstate(block, variants);

        String wallName = Companions.of(block.type(), block.name());
        String wall = Assets.NAMESPACE + ":block/" + wallName + "/" + wallName;
        assets.model(wall, Assets.NAMESPACE + ":block/untinted/wall_fan", map);
        Map<String, List<Variant>> wallVariants = new LinkedHashMap<>();
        FurnaceGenerator.TURNS.forEach((facing, turn) -> {
            wallVariants.put("facing=" + facing + ",waterlogged=false", List.of(Variant.of(wall).turnedY(turn)));
            wallVariants.put("facing=" + facing + ",waterlogged=true", List.of(Variant.of(wall).turnedY(turn)));
        });
        assets.blockstate(wallName, wallVariants);

        assets.model(Assets.itemModelId(block), "minecraft:item/generated", Map.of("layer0", Assets.textureId(texture)));
        assets.blockItem(block, Assets.itemModelId(block));
    }
}
