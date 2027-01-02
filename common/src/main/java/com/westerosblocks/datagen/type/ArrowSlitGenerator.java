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
 * Block type {@code arrow-slit}: a wall piece with a vertical slit. Stacked pieces join into
 * one tall slit, so there are single, bottom, top and middle models.
 */
public final class ArrowSlitGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        String texture = Assets.textureId(ChairGenerator.first(block));
        Map<String, String> map = new LinkedHashMap<>();
        map.put("texture", texture);
        map.put("particle", texture);
        for (String piece : List.of("single", "bottom", "top", "middle")) {
            assets.model(Assets.modelId(block, piece), Assets.NAMESPACE + ":block/arrow_slits/arrow_slit_" + piece, map);
        }
        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        FurnaceGenerator.TURNS.forEach((facing, turn) -> {
            for (boolean up : new boolean[] {false, true}) {
                for (boolean down : new boolean[] {false, true}) {
                    String piece = up && down ? "middle" : up ? "bottom" : down ? "top" : "single";
                    variants.put("down=" + down + ",facing=" + facing + ",up=" + up,
                            List.of(Variant.of(Assets.modelId(block, piece)).turnedY(turn)));
                }
            }
        });
        assets.blockstate(block, variants);
        assets.blockItem(block, Assets.modelId(block, "single"));
    }
}
