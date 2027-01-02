package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Choice;
import com.westerosblocks.datagen.Assets.Part;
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
 * Block type {@code vines}: one flat picture for each side the vine covers, and another for
 * the top and bottom. Textures are side, then top. The item shows the flat side picture.
 */
public final class VinesGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        List<Choice> sides = new ArrayList<>();
        List<Choice> tops = new ArrayList<>();
        String icon;
        List<TextureSet> sets = block.randomTextures();
        if (sets != null && !sets.isEmpty()) {
            for (int i = 0; i < sets.size(); i++) {
                List<String> textures = sets.get(i).textures();
                boolean named = textures != null && !textures.isEmpty();
                String side = named ? textures.get(0) : "missingno";
                String top = named ? Assets.texture(textures, 1) : "missingno";
                int weight = sets.get(i).weight() != null ? sets.get(i).weight() : 1;
                sides.add(new Choice(model(block, assets, "base_v" + (i + 1), "vine_1", side), weight));
                tops.add(new Choice(model(block, assets, "top_v" + (i + 1), "vine_u", top), weight));
            }
            List<String> first = sets.getFirst().textures();
            icon = first != null && !first.isEmpty() ? first.getFirst() : "missingno";
        } else {
            List<String> textures = block.textures();
            boolean named = textures != null && !textures.isEmpty();
            icon = named ? textures.get(0) : "missingno";
            sides.add(new Choice(model(block, assets, "base", "vine_1", icon), 1));
            tops.add(new Choice(model(block, assets, "top", "vine_u", named ? Assets.texture(textures, 1) : icon), 1));
        }

        List<Part> parts = new ArrayList<>();
        parts.add(new Part(Map.of("south", "true"), Assets.variants(sides, 1)));
        parts.add(new Part(Map.of("west", "true"), turned(sides, 90)));
        parts.add(new Part(Map.of("north", "true"), turned(sides, 180)));
        parts.add(new Part(Map.of("east", "true"), turned(sides, 270)));
        parts.add(new Part(Map.of("up", "true"), Assets.variants(tops, 1)));
        parts.add(new Part(Map.of("down", "true"),
                Assets.variants(tops, 1).stream().map(variant -> variant.turnedX(180)).toList()));
        assets.multipart(block, parts);

        assets.model(Assets.itemModelId(block), "minecraft:item/generated", Map.of("layer0", Assets.textureId(icon)));
        assets.blockItem(block, Assets.itemModelId(block));
    }

    private static List<Variant> turned(List<Choice> choices, int turn) {
        return Assets.variants(choices, 1).stream().map(variant -> variant.turnedY(turn)).toList();
    }

    private static String model(BlockDefinition block, Assets assets, String name, String parent, String texture) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("vines", Assets.textureId(texture));
        map.put("particle", Assets.textureId(texture));
        String id = Assets.modelId(block, name);
        assets.model(id, Assets.NAMESPACE + (block.tinted() ? ":block/tinted/" : ":block/untinted/") + parent, map);
        return id;
    }
}
