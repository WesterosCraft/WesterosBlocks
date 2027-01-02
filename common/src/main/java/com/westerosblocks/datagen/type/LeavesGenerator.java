package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Choice;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.TextureSet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block type {@code leaves}. Plain leaves take an end and a side texture. With
 * {@code betterFoliage} each texture set has three bushier models from one texture. With
 * {@code overlay} the last two textures are laid over the ends and sides.
 */
public final class LeavesGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        List<Choice> choices = new ArrayList<>();
        List<TextureSet> sets = block.randomTextures();
        if (sets != null && !sets.isEmpty()) {
            for (int i = 0; i < sets.size(); i++) {
                int weight = sets.get(i).weight() != null ? sets.get(i).weight() : 1;
                for (String id : models(block, assets, "_v" + (i + 1), sets.get(i).textures())) {
                    choices.add(new Choice(id, weight));
                }
            }
        } else if (block.textures() != null && !block.textures().isEmpty()) {
            for (String id : models(block, assets, "", block.textures())) {
                choices.add(new Choice(id, 1));
            }
        } else {
            throw new IllegalStateException("Leaves block '" + block.name() + "' needs textures");
        }
        assets.blockstate(block, Map.of("", Assets.variants(choices, block.options().rotateRandom() ? 4 : 1)));
        assets.blockItem(block, choices.getFirst().model());
    }

    private static List<String> models(BlockDefinition block, Assets assets, String suffix, List<String> textures) {
        boolean overlay = block.options().overlay();
        String templates = Assets.NAMESPACE + (block.tinted() ? ":block/tinted/" : ":block/untinted/");
        List<String> ids = new ArrayList<>();
        if (block.options().betterFoliage()) {
            Map<String, String> map = new LinkedHashMap<>();
            map.put("all", Assets.textureId(textures.get(0)));
            map.put("particle", Assets.textureId(textures.get(0)));
            boolean withOverlay = overlay && textures.size() >= 3;
            if (withOverlay) {
                map.put("overlayend", Assets.textureId(textures.get(1)));
                map.put("overlayside", Assets.textureId(textures.get(2)));
            }
            for (int i = 1; i <= 3; i++) {
                String id = Assets.modelId(block, "bf" + i + suffix);
                assets.model(id, templates + (overlay ? "leaves_overlay_bf" : "leaves_bf") + i, map);
                ids.add(id);
            }
        } else {
            Map<String, String> map = new LinkedHashMap<>();
            map.put("end", Assets.textureId(textures.get(0)));
            map.put("side", Assets.textureId(textures.get(1)));
            map.put("particle", Assets.textureId(textures.get(1)));
            if (overlay && textures.size() >= 4) {
                map.put("overlayend", Assets.textureId(textures.get(2)));
                map.put("overlayside", Assets.textureId(textures.get(3)));
            }
            String id = Assets.modelId(block, "base" + suffix);
            assets.model(id, templates + (overlay ? "leaves_overlay" : "leaves"), map);
            ids.add(id);
        }
        return ids;
    }
}
