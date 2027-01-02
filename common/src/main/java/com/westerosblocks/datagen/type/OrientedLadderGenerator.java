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
 * Block type {@code oriented_ladder}: hand-made models for a ladder on a wall or standing on
 * the floor, each with a turned form.
 */
public final class OrientedLadderGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        String folder = Assets.NAMESPACE + ":block/custom/" + block.name() + "/";
        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        for (String face : List.of("floor", "wall")) {
            FurnaceGenerator.TURNS.forEach((facing, turn) -> {
                for (boolean rotated : new boolean[] {false, true}) {
                    variants.put("face=" + face + ",facing=" + facing + ",rotated=" + rotated,
                            List.of(Variant.of(folder + face + (rotated ? "_rotated" : "") + "_v1").turnedY(turn)));
                }
            });
        }
        assets.blockstate(block, variants);
        assets.blockItem(block, folder + "wall_v1");
    }
}
