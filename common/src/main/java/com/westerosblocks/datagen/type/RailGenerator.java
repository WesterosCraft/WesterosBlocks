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
 * Block type {@code rail}: vanilla rail models (flat, curved and two slopes) with our
 * picture. Textures are flat, then curved. A block with several texture sets shows only a
 * flat model picked at random. The item shows the flat picture.
 */
public final class RailGenerator implements BlockGenerator {
    /** Rail shape to the model drawn for it and its turn. */
    private static final String[][] SHAPES = {
            {"north_south", "flat", "0"}, {"east_west", "flat", "90"},
            {"ascending_east", "raised_ne", "90"}, {"ascending_west", "raised_sw", "90"},
            {"ascending_north", "raised_ne", "0"}, {"ascending_south", "raised_sw", "0"},
            {"south_east", "curved", "0"}, {"south_west", "curved", "90"},
            {"north_west", "curved", "180"}, {"north_east", "curved", "270"}
    };
    private static final Map<String, String> PARENTS = new LinkedHashMap<>();

    static {
        PARENTS.put("flat", "minecraft:block/rail_flat");
        PARENTS.put("raised_ne", "minecraft:block/template_rail_raised_ne");
        PARENTS.put("raised_sw", "minecraft:block/template_rail_raised_sw");
        PARENTS.put("curved", "minecraft:block/rail_curved");
    }

    @Override
    public void generate(BlockDefinition block, Assets assets) {
        StateDefinition state = block.states().getFirst();
        List<TextureSet> sets = state.randomTextures() == null ? List.of() : state.randomTextures();
        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        String icon;
        if (sets.size() > 1) {
            List<Variant> flats = new ArrayList<>();
            for (int i = 0; i < sets.size(); i++) {
                models(block, assets, sets.get(i), "_v" + (i + 1));
                flats.add(Variant.of(Assets.modelId(block, "flat_v" + (i + 1))));
            }
            variants.put("", flats);
            icon = flat(sets.getFirst());
        } else {
            TextureSet set = sets.isEmpty() ? null : sets.getFirst();
            models(block, assets, set, "");
            for (String[] shape : SHAPES) {
                variants.put("shape=" + shape[0],
                        List.of(Variant.of(Assets.modelId(block, shape[1])).turnedY(Integer.parseInt(shape[2]))));
            }
            icon = flat(set);
        }
        assets.blockstate(block, variants);
        assets.model(Assets.itemModelId(block), "minecraft:item/generated", Map.of("layer0", Assets.textureId(icon)));
        assets.blockItem(block, Assets.itemModelId(block));
    }

    private static String flat(TextureSet set) {
        boolean named = set != null && set.textures() != null && !set.textures().isEmpty()
                && set.textures().getFirst() != null;
        return named ? set.textures().getFirst() : "missing";
    }

    private static void models(BlockDefinition block, Assets assets, TextureSet set, String suffix) {
        String flat = flat(set);
        String curved = flat.equals("missing") ? flat : Assets.texture(set.textures(), 1);
        PARENTS.forEach((name, parent) -> {
            String texture = Assets.textureId(name.equals("curved") ? curved : flat);
            Map<String, String> map = new LinkedHashMap<>();
            map.put("rail", texture);
            map.put("particle", texture);
            assets.model(Assets.modelId(block, name + suffix), parent, map);
        });
    }
}
