package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.definition.BlockDefinition;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block type {@code bigdoor}: the door is drawn by its block entity, so each of its nine parts
 * gets an empty model that only carries the breaking particles. With a hand-made model the
 * parts come from {@code block/custom/bigdoor/<name>/}. The item shows a flat picture.
 */
public final class BigDoorGenerator implements BlockGenerator {
    private static final List<String> PARTS = List.of("bottom_left", "bottom_center", "bottom_right",
            "middle_left", "middle_center", "middle_right", "top_left", "top_center", "top_right");

    @Override
    public void generate(BlockDefinition block, Assets assets) {
        if (block.textures() == null || block.textures().isEmpty()) {
            throw new IllegalStateException("Block '" + block.name() + "' needs a texture");
        }
        String texture = block.textures().getFirst();
        Map<String, String> map = new LinkedHashMap<>();
        map.put("all", Assets.textureId(texture));
        map.put("particle", Assets.textureId(texture));
        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        for (String part : PARTS) {
            String id;
            if (block.customModel()) {
                id = Assets.NAMESPACE + ":block/custom/bigdoor/" + block.name() + "/" + part;
            } else {
                id = Assets.NAMESPACE + ":block/" + block.name() + "/" + part;
                assets.model(id, Assets.NAMESPACE + ":block/bigdoor/open_center", map);
            }
            FurnaceGenerator.TURNS.forEach((facing, turn) -> variants.put("facing=" + facing + ",part=" + part,
                    List.of(Variant.of(id).turnedY(turn))));
        }
        assets.blockstate(block, variants);
        String icon = block.customItemTexture() ? Assets.NAMESPACE + ":item/" + block.name()
                : Assets.textureId(block.itemTexture() != null && !block.itemTexture().isEmpty()
                ? block.itemTexture() : texture);
        assets.model(Assets.itemModelId(block), "minecraft:item/generated", Map.of("layer0", icon));
        assets.blockItem(block, Assets.itemModelId(block));
    }
}
