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
 * Block type {@code bed}: a head model and a foot model in one of three forms (normal,
 * raised, hammock). The six textures are head top, foot top, head side, foot side, head end
 * and foot end. The item has its own model showing the whole bed.
 */
public final class BedGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        List<String> t = block.textures();
        if (t == null || t.size() != 6) {
            return;
        }
        String form = switch (block.options().bedType() == null ? "normal" : block.options().bedType()) {
            case "raised" -> "bed_raised";
            case "hammock" -> "bed_hammock";
            default -> "bed";
        };
        String tint = block.tinted() ? "tinted/" : "untinted/";
        String head = part(block, assets, "head", tint + form + "_head", t.get(0), t.get(2), t.get(4));
        String foot = part(block, assets, "foot", tint + form + "_foot", t.get(1), t.get(3), t.get(5));

        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        FurnaceGenerator.TURNS.forEach((facing, turn) -> {
            variants.put("facing=" + facing + ",part=foot", List.of(Variant.of(foot).turnedY(turn + 180)));
            variants.put("facing=" + facing + ",part=head", List.of(Variant.of(head).turnedY(turn + 180)));
        });
        assets.blockstate(block, variants);

        Map<String, String> item = new LinkedHashMap<>();
        item.put("bedtop", Assets.textureId(t.get(0)));
        item.put("bedtop2", Assets.textureId(t.get(1)));
        item.put("bedside", Assets.textureId(t.get(2)));
        item.put("bedside2", Assets.textureId(t.get(3)));
        item.put("bedend", Assets.textureId(t.get(4)));
        item.put("bedend2", Assets.textureId(t.get(5)));
        assets.model(Assets.itemModelId(block), Assets.NAMESPACE + ":item/" + tint + "bed_item", item);
        assets.blockItem(block, Assets.itemModelId(block));
    }

    private static String part(BlockDefinition block, Assets assets, String name, String parent,
                               String top, String side, String end) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("particle", Assets.textureId(top));
        map.put("bedtop", Assets.textureId(top));
        map.put("bedside", Assets.textureId(side));
        map.put("bedend", Assets.textureId(end));
        String id = Assets.modelId(block, name);
        assets.model(id, Assets.NAMESPACE + ":block/" + parent, map);
        return id;
    }
}
