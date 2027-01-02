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
 * Block type {@code talldoor}: a door three blocks tall. Each row has a closed and an open
 * model for each hinge side. The item shows a flat picture.
 */
public final class TallDoorGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        if (block.textures() == null || block.textures().isEmpty()) {
            throw new IllegalStateException("Block '" + block.name() + "' needs a texture");
        }
        String texture = block.textures().getFirst();
        Map<String, String> map = new LinkedHashMap<>();
        map.put("all", Assets.textureId(texture));
        map.put("particle", Assets.textureId(texture));
        List<String> parts = List.of("bottom", "middle", "top");
        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        for (String hinge : List.of("left", "right")) {
            for (boolean open : new boolean[] {false, true}) {
                for (int row = 0; row < 3; row++) {
                    String name = (open ? "open_r" : "closed_r") + row + "_" + hinge;
                    String id = Assets.modelId(block, name);
                    assets.model(id, Assets.NAMESPACE + ":block/talldoor/" + name, map);
                    String part = parts.get(row);
                    FurnaceGenerator.TURNS.forEach((facing, turn) -> variants.put(
                            "facing=" + facing + ",hinge=" + hinge + ",open=" + open + ",part=" + part,
                            List.of(Variant.of(id).turnedY(turn))));
                }
            }
        }
        assets.blockstate(block, variants);
        String icon = block.customItemTexture() ? Assets.NAMESPACE + ":item/" + block.name()
                : Assets.textureId(block.itemTexture() != null && !block.itemTexture().isEmpty()
                ? block.itemTexture() : texture);
        assets.model(Assets.itemModelId(block), "minecraft:item/generated", Map.of("layer0", icon));
        assets.blockItem(block, Assets.itemModelId(block));
    }
}
