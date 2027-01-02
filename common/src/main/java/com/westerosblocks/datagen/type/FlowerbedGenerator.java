package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Part;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.definition.BlockDefinition;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block type {@code flowerbed}: textures are stem and flower. Four models, one per clump;
 * clump N is drawn when the bed has N or more. A stem named {@code transparent} gives flat
 * beds with no stems.
 */
public final class FlowerbedGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        List<String> textures = block.textures() == null ? List.of() : block.textures();
        String stem = !textures.isEmpty() && !textures.get(0).isEmpty() ? textures.get(0) : block.name() + "_stem";
        String flower = textures.size() > 1 && !textures.get(1).isEmpty() ? textures.get(1) : block.name();
        boolean flat = stem.equals("transparent");

        Map<String, String> map = new LinkedHashMap<>();
        map.put("flowerbed", Assets.textureId(flower));
        map.put("particle", Assets.textureId(flat ? flower : stem));
        if (!flat) {
            map.put("stem", Assets.textureId(stem));
        }

        List<Part> parts = new ArrayList<>();
        String first = null;
        for (int clump = 1; clump <= 4; clump++) {
            String id = Assets.modelId(block, block.name() + "_" + clump);
            assets.model(id, flat ? Assets.NAMESPACE + ":block/untinted/flat_flowerbed_" + clump
                    : "minecraft:block/flowerbed_" + clump, map);
            if (first == null) {
                first = id;
            }
            StringBuilder amounts = new StringBuilder();
            for (int amount = clump; amount <= 4; amount++) {
                amounts.append(amounts.isEmpty() ? "" : "|").append(amount);
            }
            FurnaceGenerator.TURNS.forEach((facing, turn) -> {
                Map<String, String> when = new LinkedHashMap<>();
                when.put("flower_amount", amounts.toString());
                when.put("facing", facing);
                parts.add(new Part(when, List.of(Variant.of(id).turnedY(turn))));
            });
        }
        assets.multipart(block, parts);
        assets.blockItem(block, first);
    }
}
