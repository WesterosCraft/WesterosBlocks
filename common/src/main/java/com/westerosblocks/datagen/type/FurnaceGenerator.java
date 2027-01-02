package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.definition.BlockDefinition;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Block type {@code furnace}: textures are top, side, lit front and unlit front. */
public final class FurnaceGenerator implements BlockGenerator {
    static final Map<String, Integer> TURNS = new LinkedHashMap<>();

    static {
        TURNS.put("north", 0);
        TURNS.put("east", 90);
        TURNS.put("south", 180);
        TURNS.put("west", 270);
    }

    @Override
    public void generate(BlockDefinition block, Assets assets) {
        String lit;
        String unlit;
        if (block.customModel()) {
            lit = Assets.NAMESPACE + ":block/custom/" + block.name() + "/lit_v1";
            unlit = Assets.NAMESPACE + ":block/custom/" + block.name() + "/base_v1";
        } else {
            List<String> t = block.textures();
            if (t == null || t.isEmpty()) {
                t = List.of("missingno");
            }
            boolean full = t.size() >= 4;
            lit = model(block, assets, "lit", t.get(0), full ? t.get(1) : t.get(0), full ? t.get(2) : t.get(0));
            unlit = model(block, assets, "base", t.get(0), full ? t.get(1) : t.get(0), full ? t.get(3) : t.get(0));
        }
        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        TURNS.forEach((facing, turn) -> {
            variants.put("facing=" + facing + ",lit=false", List.of(Variant.of(unlit).turnedY(turn)));
            variants.put("facing=" + facing + ",lit=true", List.of(Variant.of(lit).turnedY(turn)));
        });
        assets.blockstate(block, variants);
        assets.blockItem(block, unlit);
    }

    private static String model(BlockDefinition block, Assets assets, String name, String top, String side, String front) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("top", Assets.textureId(top));
        map.put("side", Assets.textureId(side));
        map.put("front", Assets.textureId(front));
        map.put("particle", Assets.textureId(side));
        String id = Assets.modelId(block, name);
        assets.model(id, Assets.NAMESPACE + (block.tinted() ? ":block/tinted/" : ":block/untinted/") + "orientable", map);
        return id;
    }
}
