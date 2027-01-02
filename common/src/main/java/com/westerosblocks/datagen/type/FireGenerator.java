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
 * Block type {@code fire}: vanilla fire models with our two flame pictures, picked at
 * random. The item is drawn as the floor model.
 */
public final class FireGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        List<String> t = block.textures();
        boolean named = t != null && t.size() >= 2;
        String[] flames = {named ? t.get(0) : "missingno", named ? t.get(1) : "missingno"};
        Map<String, List<Variant>> models = new LinkedHashMap<>();
        for (String kind : List.of("floor", "side", "side_alt", "up", "up_alt")) {
            List<Variant> list = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                String id = Assets.modelId(block, kind + i);
                assets.model(id, "minecraft:block/template_fire_" + kind, Map.of("fire", Assets.textureId(flames[i])));
                list.add(Variant.of(id));
            }
            models.put(kind, list);
        }
        List<Variant> sides = new ArrayList<>(models.get("side"));
        sides.addAll(models.get("side_alt"));
        List<Variant> ups = new ArrayList<>(models.get("up"));
        ups.addAll(models.get("up_alt"));

        List<Part> parts = new ArrayList<>();
        Map<String, String> none = new LinkedHashMap<>();
        for (String side : List.of("north", "south", "east", "west", "up")) {
            none.put(side, "false");
        }
        parts.add(new Part(none, models.get("floor")));
        FurnaceGenerator.TURNS.forEach((side, turn) -> parts.add(new Part(Map.of(side, "true"),
                sides.stream().map(variant -> variant.turnedY(turn)).toList())));
        parts.add(new Part(Map.of("up", "true"), ups));
        assets.multipart(block, parts);
        assets.blockItem(block, Assets.modelId(block, "floor0"));
    }
}
