package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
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
 * Block type {@code stair}: a straight, an inner corner and an outer corner model per state
 * and texture set, turned into the 40 facing, half and shape combinations.
 */
public final class StairGenerator implements BlockGenerator {
    private static final Map<String, Integer> FACING_TURN = facingTurns();
    private static final List<String> SHAPES =
            List.of("straight", "outer_right", "outer_left", "inner_right", "inner_left");

    /** The three models of one texture set. */
    private record Models(String base, String inner, String outer, int weight) {
        String forShape(String shape) {
            if (shape.startsWith("inner")) return inner;
            if (shape.startsWith("outer")) return outer;
            return base;
        }
    }

    @Override
    public void generate(BlockDefinition block, Assets assets) {
        boolean manyStates = block.states().size() > 1;
        Map<String, List<Models>> byState = new LinkedHashMap<>();
        if (block.customModel()) {
            String folder = Assets.NAMESPACE + ":block/custom/" + block.name() + "/";
            byState.put("base", List.of(new Models(folder + "base_v1", folder + "inner_v1", folder + "outer_v1", 1)));
            manyStates = false;
        } else {
            for (StateDefinition state : block.states()) {
                String prefix = manyStates && !state.id().equals("base") ? state.id() + "_" : "";
                List<Models> models = new ArrayList<>();
                List<TextureSet> sets = state.randomTextures() == null ? List.of() : state.randomTextures();
                for (int i = 0; i < sets.size(); i++) {
                    if (sets.get(i).textures() == null || sets.get(i).textures().isEmpty()) {
                        continue;
                    }
                    int weight = sets.get(i).weight() != null ? sets.get(i).weight() : 1;
                    models.add(new Models(
                            model(assets, block, sets.get(i).textures(), prefix + "base", i),
                            model(assets, block, sets.get(i).textures(), prefix + "inner", i),
                            model(assets, block, sets.get(i).textures(), prefix + "outer", i),
                            weight));
                }
                if (!models.isEmpty()) {
                    byState.put(state.id(), models);
                }
            }
            if (byState.isEmpty()) {
                throw new IllegalStateException("Stair '" + block.name() + "' has no textures");
            }
        }

        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        if (manyStates) {
            byState.forEach((state, models) -> addVariants(variants, ",state=" + state, models, block));
        } else {
            List<Models> all = new ArrayList<>();
            byState.values().forEach(all::addAll);
            addVariants(variants, "", all, block);
        }
        assets.blockstate(block, variants);
        assets.blockItem(block, byState.values().iterator().next().getFirst().base());
    }

    private static void addVariants(Map<String, List<Variant>> variants, String suffix, List<Models> models,
                                    BlockDefinition block) {
        for (String facing : FACING_TURN.keySet()) {
            for (String half : List.of("bottom", "top")) {
                for (String shape : SHAPES) {
                    boolean top = half.equals("top");
                    int x = top ? 180 : 0;
                    int y = FACING_TURN.get(facing);
                    // A bottom stair's left corners are the right ones turned back a quarter;
                    // upside down it is the right corners that take the extra quarter turn.
                    if (!top && shape.endsWith("left")) y -= 90;
                    if (top && shape.endsWith("right")) y += 90;
                    y = Math.floorMod(y, 360);
                    boolean uvlock = !block.options().noUvlock() && (x != 0 || y != 0);
                    List<Variant> list = new ArrayList<>();
                    for (Models set : models) {
                        int weight = models.size() > 1 ? Math.max(set.weight(), 1) : 1;
                        list.add(new Variant(set.forShape(shape), x, y, uvlock, weight));
                    }
                    variants.put("facing=" + facing + ",half=" + half + ",shape=" + shape + suffix, list);
                }
            }
        }
    }

    private static String model(Assets assets, BlockDefinition block, List<String> textures, String type, int set) {
        String id = Assets.modelId(block, type + "_v" + (set + 1));
        boolean tinted = block.tinted();
        boolean overlay = block.options().overlay() || block.hasOverlayTextures();
        String shape = type.contains("inner") ? "inner_stairs" : type.contains("outer") ? "outer_stairs" : "stairs";
        String parent = Assets.NAMESPACE + ":block/" + (tinted ? "tinted/" : "untinted/") + shape
                + (overlay ? "_overlay" : "");

        String bottom = textures.get(0);
        String top = textures.size() > 1 ? textures.get(1) : bottom;
        String side = textures.size() > 2 ? textures.get(2) : top;
        Map<String, String> map = new LinkedHashMap<>();
        map.put("bottom", Assets.textureId(bottom));
        map.put("top", Assets.textureId(top));
        map.put("side", Assets.textureId(side));
        map.put("particle", Assets.textureId(side));
        if (overlay && block.overlayTextures() != null) {
            List<String> ov = block.overlayTextures();
            String bottomOv = !ov.isEmpty() ? ov.get(0) : bottom;
            String topOv = ov.size() > 1 ? ov.get(1) : bottomOv;
            String sideOv = ov.size() > 2 ? ov.get(2) : topOv;
            map.put("bottom_ov", Assets.textureId(bottomOv));
            map.put("top_ov", Assets.textureId(topOv));
            map.put("side_ov", Assets.textureId(sideOv));
        }
        assets.model(id, parent, map, block.ambientOcclusion() || tinted);
        return id;
    }

    private static Map<String, Integer> facingTurns() {
        Map<String, Integer> turns = new LinkedHashMap<>();
        turns.put("east", 0);
        turns.put("south", 90);
        turns.put("west", 180);
        turns.put("north", 270);
        return turns;
    }
}
