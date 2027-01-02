package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Choice;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.StateDefinition;
import com.westerosblocks.definition.TextureSet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block type {@code log}: an upright model and a lying one per texture set, each with six
 * face textures in the order bottom, top, north, south, west, east.
 */
public final class LogGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        String templates = Assets.NAMESPACE + (block.tinted() ? ":block/tinted/" : ":block/untinted/");
        StateDefinition state = block.states().getFirst();
        List<TextureSet> sets = state.randomTextures() == null ? List.of() : state.randomTextures();
        Map<String, List<Choice>> byAxis = new LinkedHashMap<>();
        for (String axis : List.of("x", "y", "z")) {
            byAxis.put(axis, new ArrayList<>());
        }
        for (int i = 0; i < sets.size(); i++) {
            List<String> textures = sets.get(i).textures();
            if (textures == null || textures.isEmpty()) {
                continue;
            }
            Map<String, String> map = new LinkedHashMap<>();
            map.put("down", Assets.textureId(Assets.texture(textures, 0)));
            map.put("up", Assets.textureId(Assets.texture(textures, 1)));
            map.put("north", Assets.textureId(Assets.texture(textures, 2)));
            map.put("south", Assets.textureId(Assets.texture(textures, 3)));
            map.put("west", Assets.textureId(Assets.texture(textures, 4)));
            map.put("east", Assets.textureId(Assets.texture(textures, 5)));
            map.put("particle", map.get("north"));
            int weight = sets.get(i).weight() != null ? sets.get(i).weight() : 1;
            for (String axis : byAxis.keySet()) {
                String id = Assets.modelId(block, axis + "_v" + (i + 1));
                assets.model(id, templates + (axis.equals("y") ? "cube_log" : "cube_log_horizontal"), map);
                byAxis.get(axis).add(new Choice(id, weight));
            }
        }

        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        byAxis.forEach((axis, choices) -> {
            if (choices.isEmpty()) {
                return;
            }
            int x = axis.equals("y") ? 0 : 90;
            int y = axis.equals("x") ? 90 : 0;
            variants.put("axis=" + axis, Assets.variants(choices, 1).stream()
                    .map(v -> new Variant(v.model(), x, y, false, v.weight())).toList());
        });
        assets.blockstate(block, variants);
        assets.blockItem(block, Assets.modelId(block, "y_v1"));
    }
}
