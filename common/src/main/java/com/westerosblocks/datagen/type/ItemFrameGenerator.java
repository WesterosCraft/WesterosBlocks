package com.westerosblocks.datagen.type;

import com.google.gson.JsonObject;
import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.definition.BlockDefinition;

import java.util.List;
import java.util.Map;

/**
 * Block type {@code item-frame}: the block itself is not drawn, so its model only names the
 * picture its breaking particles use. The item shows the game's item frame.
 */
public final class ItemFrameGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        String particle = block.textures().isEmpty() ? "minecraft:block/birch_planks"
                : Assets.textureId(block.textures().getFirst());
        JsonObject textures = new JsonObject();
        textures.addProperty("particle", particle);
        JsonObject model = new JsonObject();
        model.add("textures", textures);

        String id = Assets.modelId(block, block.name());
        assets.model(id, model);
        assets.blockstate(block, Map.of("", List.of(Variant.of(id))));
        assets.model(Assets.itemModelId(block), "minecraft:item/generated",
                Map.of("layer0", "minecraft:item/item_frame"));
        assets.blockItem(block, Assets.itemModelId(block));
    }
}
