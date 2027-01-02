package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Choice;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.TextureSet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Block type {@code fencegate}: closed and open models, each also in the lower in-wall form. */
public final class FenceGateGenerator implements BlockGenerator {
    /** Model name and the template it comes from, keyed by {@code in_wall} then {@code open}. */
    private static final String[][] FORMS = {
            {"false", "false", "gate", "template_fence_gate"},
            {"true", "false", "gate_wall", "template_fence_gate_wall"},
            {"false", "true", "gate_open", "template_fence_gate_open"},
            {"true", "true", "gate_wall_open", "template_fence_gate_wall_open"}
    };
    private static final Map<String, Integer> TURNS = new LinkedHashMap<>();

    static {
        TURNS.put("east", 270);
        TURNS.put("north", 180);
        TURNS.put("south", 0);
        TURNS.put("west", 90);
    }

    @Override
    public void generate(BlockDefinition block, Assets assets) {
        String templates = Assets.NAMESPACE + (block.tinted() ? ":block/tinted/" : ":block/untinted/");
        List<TextureSet> sets = block.randomTextures();
        boolean many = sets != null && !sets.isEmpty();
        List<String> textures = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        if (many) {
            for (TextureSet set : sets) {
                textures.add(set.textures().getFirst());
                weights.add(set.weight() != null ? set.weight() : 1);
            }
        } else {
            textures.add(block.textures() != null && !block.textures().isEmpty() ? block.textures().getFirst() : "missingno");
            weights.add(1);
        }

        Map<String, List<Choice>> byForm = new LinkedHashMap<>();
        for (String[] form : FORMS) {
            List<Choice> choices = new ArrayList<>();
            for (int i = 0; i < textures.size(); i++) {
                String id = Assets.modelId(block, form[2] + (many ? "_v" + (i + 1) : ""));
                assets.model(id, templates + form[3], textureMap(textures.get(i)));
                choices.add(new Choice(id, weights.get(i)));
            }
            byForm.put(form[2], choices);
        }

        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        TURNS.forEach((facing, turn) -> {
            for (String[] form : FORMS) {
                List<Variant> list = Assets.variants(byForm.get(form[2]), 1).stream().map(v -> v.turnedY(turn)).toList();
                variants.put("facing=" + facing + ",in_wall=" + form[0] + ",open=" + form[1], list);
            }
        });
        assets.blockstate(block, variants);

        assets.model(Assets.itemModelId(block), templates + "template_fence_gate", textureMap(textures.getFirst()));
        assets.blockItem(block, Assets.itemModelId(block));
    }

    private static Map<String, String> textureMap(String texture) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("texture", Assets.textureId(texture));
        map.put("particle", Assets.textureId(texture));
        return map;
    }
}
