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
 * Block type {@code balcony}: a railing on each side that has one. A railing next to a wall
 * is drawn inside the block instead of hanging outside it. Textures are rail, then middle.
 */
public final class BalconyGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        List<Choice> sides = new ArrayList<>();
        List<Choice> walls = new ArrayList<>();
        List<TextureSet> sets = block.randomTextures();
        if (sets != null && !sets.isEmpty()) {
            for (int i = 0; i < sets.size(); i++) {
                int weight = sets.get(i).weight() != null ? sets.get(i).weight() : 1;
                sides.add(new Choice(model(block, assets, "side_v" + (i + 1), "balcony_side", sets.get(i).textures()), weight));
                walls.add(new Choice(model(block, assets, "side_wall_v" + (i + 1), "balcony_side_wall", sets.get(i).textures()), weight));
            }
        } else {
            List<String> textures = block.textures() != null && !block.textures().isEmpty()
                    ? block.textures() : List.of("missingno");
            sides.add(new Choice(model(block, assets, "side", "balcony_side", textures), 1));
            walls.add(new Choice(model(block, assets, "side_wall", "balcony_side_wall", textures), 1));
        }
        List<Part> parts = new ArrayList<>();
        for (boolean wall : new boolean[] {false, true}) {
            FurnaceGenerator.TURNS.forEach((side, turn) -> {
                Map<String, String> when = new LinkedHashMap<>();
                when.put(side, "true");
                when.put("wall", String.valueOf(wall));
                parts.add(new Part(when, Assets.variants(wall ? walls : sides, 1).stream()
                        .map(variant -> variant.turnedY(turn).uvlocked()).toList()));
            });
        }
        assets.multipart(block, parts);
        assets.blockItem(block, sides.getFirst().model());
    }

    private static String model(BlockDefinition block, Assets assets, String name, String parent, List<String> textures) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("rail", Assets.textureId(Assets.texture(textures, 0)));
        map.put("middle", Assets.textureId(Assets.texture(textures, 1)));
        map.put("particle", Assets.textureId(Assets.texture(textures, 0)));
        String id = Assets.modelId(block, name);
        assets.model(id, Assets.NAMESPACE + (block.tinted() ? ":block/tinted/" : ":block/untinted/") + parent, map);
        return id;
    }
}
