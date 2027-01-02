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
 * Block type {@code solid}: one cube model per state and texture set.
 *
 * <p>A texture set lists faces as bottom, top, north, south, then west and east. A block
 * with the {@code symmetrical} property has two models per set: the symmetrical one uses
 * entries 4 and 5 for its sides, the other entries 6 and 7.
 */
public final class SolidGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        boolean symmetrical = block.options().symmetrical();
        boolean manyStates = block.states().size() > 1;
        int rotations = block.options().rotateRandom() ? 4 : 1;

        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        if (manyStates) {
            for (StateDefinition state : block.states()) {
                if (symmetrical) {
                    variants.put("state=" + state.id() + ",symmetrical=true",
                            Assets.variants(Assets.choices(block, state, "symmetrical/"), rotations));
                    variants.put("state=" + state.id() + ",symmetrical=false",
                            Assets.variants(Assets.choices(block, state, "asymmetrical/"), rotations));
                } else {
                    variants.put("state=" + state.id(), Assets.variants(Assets.choices(block, state, ""), rotations));
                }
            }
        } else if (symmetrical) {
            variants.put("symmetrical=true", Assets.variants(allChoices(block, "symmetrical/"), rotations));
            variants.put("symmetrical=false", Assets.variants(allChoices(block, "asymmetrical/"), rotations));
        } else {
            variants.put("", Assets.variants(allChoices(block, ""), rotations));
        }
        assets.blockstate(block, variants);

        for (StateDefinition state : block.states()) {
            List<TextureSet> sets = state.randomTextures() == null ? List.of() : state.randomTextures();
            for (int i = 0; i < sets.size(); i++) {
                String name = Assets.setName(state, i);
                if (symmetrical) {
                    cube(assets, block, state, sets.get(i), "symmetrical/" + name, true);
                    cube(assets, block, state, sets.get(i), "asymmetrical/" + name, false);
                } else {
                    cube(assets, block, state, sets.get(i), name, false);
                }
            }
        }

        StateDefinition first = block.states().getFirst();
        assets.blockItem(block, Assets.modelId(block, (symmetrical ? "symmetrical/" : "") + Assets.setName(first, 0)));
    }

    private static List<Choice> allChoices(BlockDefinition block, String folder) {
        List<Choice> out = new ArrayList<>();
        for (StateDefinition state : block.states()) {
            out.addAll(Assets.choices(block, state, folder));
        }
        return out;
    }

    private static void cube(Assets assets, BlockDefinition block, StateDefinition state, TextureSet set,
                             String name, boolean symmetrical) {
        List<String> textures = set.textures();
        String id = Assets.modelId(block, name);
        boolean tinted = block.tinted();
        boolean overlay = state.hasOverlayTextures();
        if (!overlay && textures.size() == 1 && !tinted) {
            assets.model(id, "minecraft:block/cube_all", Map.of("all", Assets.textureId(textures.getFirst())));
            return;
        }
        // The two side entries land on the model's faces crossed over: the entry called
        // west in the list is drawn on the east face. Blocks on the map were textured with
        // this in place, so it stays.
        int sideA = symmetrical ? 4 : 6;
        int sideB = symmetrical ? 5 : 7;
        Map<String, String> map = new LinkedHashMap<>();
        map.put("down", Assets.textureId(Assets.texture(textures, 0)));
        map.put("up", Assets.textureId(Assets.texture(textures, 1)));
        map.put("north", Assets.textureId(Assets.texture(textures, 2)));
        map.put("south", Assets.textureId(Assets.texture(textures, 3)));
        map.put("east", Assets.textureId(Assets.texture(textures, sideA)));
        map.put("west", Assets.textureId(Assets.texture(textures, sideB)));
        map.put("particle", map.get("down"));
        String folder = tinted ? "tinted" : "untinted";
        if (!overlay) {
            assets.model(id, tinted ? "westerosblocks:block/tinted/cube" : "minecraft:block/cube", map);
            return;
        }
        List<String> over = state.overlayTextures();
        map.put("down_ov", Assets.textureId(Assets.texture(over, 0)));
        map.put("up_ov", Assets.textureId(Assets.texture(over, 1)));
        map.put("north_ov", Assets.textureId(Assets.texture(over, 2)));
        map.put("south_ov", Assets.textureId(Assets.texture(over, 3)));
        map.put("west_ov", Assets.textureId(Assets.texture(over, sideA)));
        map.put("east_ov", Assets.textureId(Assets.texture(over, sideB)));
        assets.model(id, "westerosblocks:block/" + folder + "/cube_overlay", map);
    }
}
