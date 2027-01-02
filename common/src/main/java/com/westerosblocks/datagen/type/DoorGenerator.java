package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.definition.BlockDefinition;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block types {@code door} (textures: top, bottom) and {@code halfdoor} (one texture). A
 * model per hinge side, closed and open, turned for each facing. The item is a flat picture.
 */
public final class DoorGenerator implements BlockGenerator {
    private static final Map<String, Integer> TURNS = new LinkedHashMap<>();

    static {
        TURNS.put("east", 0);
        TURNS.put("south", 90);
        TURNS.put("west", 180);
        TURNS.put("north", 270);
    }

    private final boolean half;

    public DoorGenerator(boolean half) {
        this.half = half;
    }

    @Override
    public void generate(BlockDefinition block, Assets assets) {
        List<String> textures = block.textures();
        Map<String, String> map = new LinkedHashMap<>();
        String icon;
        if (half) {
            icon = textures != null && !textures.isEmpty() ? textures.getFirst() : "missingno";
            map.put("bottom", Assets.textureId(icon));
        } else {
            icon = textures.get(1);
            map.put("top", Assets.textureId(textures.get(0)));
            map.put("bottom", Assets.textureId(icon));
        }
        map.put("particle", Assets.textureId(icon));

        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        for (String part : half ? List.of("") : List.of("lower", "upper")) {
            for (String hinge : List.of("left", "right")) {
                for (boolean open : List.of(false, true)) {
                    String id = model(block, assets, part, hinge, open, map);
                    int swing = !open ? 0 : hinge.equals("left") ? 90 : 270;
                    TURNS.forEach((facing, turn) -> variants.put(
                            "facing=" + facing + (half ? "" : ",half=" + part) + ",hinge=" + hinge + ",open=" + open,
                            List.of(Variant.of(id).turnedY(turn + swing))));
                }
            }
        }
        assets.blockstate(block, variants);

        String layer;
        if (!half && block.customItemTexture()) {
            layer = Assets.NAMESPACE + ":item/" + block.name();
        } else if (!half && block.itemTexture() != null && !block.itemTexture().isEmpty()) {
            layer = Assets.textureId(block.itemTexture());
        } else {
            layer = Assets.textureId(icon);
        }
        assets.model(Assets.itemModelId(block), "minecraft:item/generated", Map.of("layer0", layer));
        assets.blockItem(block, Assets.itemModelId(block));
    }

    private String model(BlockDefinition block, Assets assets, String part, String hinge, boolean open,
                         Map<String, String> textures) {
        String shape = hinge + (open ? "_open" : "");
        String name;
        String parent;
        if (half) {
            name = block.name() + "_" + shape;
            parent = Assets.NAMESPACE + ":block/untinted/half_door_" + shape;
        } else if (part.equals("lower")) {
            name = "bottom_" + shape;
            parent = Assets.NAMESPACE + ":block/untinted/door_bottom_" + shape;
        } else {
            name = "top_" + shape;
            parent = "minecraft:block/door_top_" + shape;
        }
        String id = Assets.modelId(block, name);
        assets.model(id, parent, textures);
        return id;
    }
}
