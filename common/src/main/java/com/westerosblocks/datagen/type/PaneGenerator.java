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
 * Block type {@code pane}: a centre post with an arm for each side it joins, as vanilla
 * glass panes. Textures are side, then edge. With {@code barsModel} there is no post and
 * each arm is a crossed pair of planes; a pane joined to nothing then shows all four arms,
 * and so does one with {@code legacyModel}. The item shows the flat side picture.
 */
public final class PaneGenerator implements BlockGenerator {
    private static final Map<String, String> ALONE = new LinkedHashMap<>();

    static {
        FurnaceGenerator.TURNS.keySet().forEach(side -> ALONE.put(side, "false"));
    }

    @Override
    public void generate(BlockDefinition block, Assets assets) {
        boolean bars = block.options().barsModel();
        boolean legacy = block.options().legacyModel();
        StateDefinition state = block.states().getFirst();
        List<TextureSet> sets = state.randomTextures() == null || state.randomTextures().isEmpty()
                ? null : state.randomTextures();

        List<Choice> posts = new ArrayList<>();
        List<Choice> sides = new ArrayList<>();
        List<Choice> nosides = new ArrayList<>();
        String icon = null;
        for (int i = 0; i < (sets == null ? 1 : sets.size()); i++) {
            List<String> textures = sets == null ? null : sets.get(i).textures();
            boolean named = textures != null && !textures.isEmpty();
            String side = named ? textures.get(0) : "missingno";
            String cap = named ? Assets.texture(textures, 1) : "missingno";
            int weight = named && sets.get(i).weight() != null ? sets.get(i).weight() : 1;
            if (icon == null) {
                icon = side;
            }
            Map<String, String> map = new LinkedHashMap<>();
            map.put("side", Assets.textureId(side));
            map.put("cap", Assets.textureId(cap));
            map.put("particle", Assets.textureId(side));
            String suffix = "_v" + (i + 1);
            String folder = Assets.NAMESPACE + ":block/untinted/";
            if (!bars) {
                posts.add(new Choice(Assets.modelId(block, "post" + suffix), weight));
                assets.model(Assets.modelId(block, "post" + suffix), folder + "ctm_pane_post", map);
                nosides.add(new Choice(Assets.modelId(block, "noside" + suffix), weight));
                assets.model(Assets.modelId(block, "noside" + suffix), folder + "ctm_pane_noside", map);
            }
            sides.add(new Choice(Assets.modelId(block, "side" + suffix), weight));
            assets.model(Assets.modelId(block, "side" + suffix), folder + (bars ? "bars_side" : "ctm_pane_side"), map);
        }

        List<Part> parts = new ArrayList<>();
        if (!bars) {
            parts.add(new Part(Map.of(), Assets.variants(posts, 1)));
        }
        FurnaceGenerator.TURNS.forEach((side, turn) -> {
            List<Variant> apply = turned(sides, turn);
            parts.add(bars || legacy
                    ? Part.anyOf(List.of(Map.of(side, "true"), ALONE), apply)
                    : new Part(Map.of(side, "true"), apply));
        });
        if (!bars) {
            FurnaceGenerator.TURNS.forEach((side, turn) ->
                    parts.add(new Part(Map.of(side, "false"), turned(nosides, turn))));
        }
        assets.multipart(block, parts);

        assets.model(Assets.itemModelId(block), "minecraft:item/generated", Map.of("layer0", Assets.textureId(icon)));
        assets.blockItem(block, Assets.itemModelId(block));
    }

    private static List<Variant> turned(List<Choice> choices, int turn) {
        return Assets.variants(choices, 1).stream().map(variant -> variant.turnedY(turn).uvlocked()).toList();
    }
}
