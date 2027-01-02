package com.westerosblocks.datagen.type;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.Box;
import com.westerosblocks.definition.StackPart;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block type {@code cuboid-nsew-stack}: one thin model for the lower half and one for the
 * upper half, each showing texture 4 on its west face and texture 5 on its east face. The
 * item shows both halves together.
 */
public final class CuboidNsewStackGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        if (block.stack().size() < 2) {
            throw new IllegalStateException("Block '" + block.name() + "' needs two stack entries");
        }
        StackPart lower = block.stack().get(0);
        StackPart upper = block.stack().get(1);
        String lowerModel;
        String upperModel;
        if (block.customModel()) {
            lowerModel = Assets.NAMESPACE + ":block/custom/" + block.name() + "/base_v1";
            upperModel = Assets.NAMESPACE + ":block/custom/" + block.name() + "/top_v1";
        } else {
            lowerModel = model(assets, block, lower, "base_v1");
            upperModel = model(assets, block, upper, "top_v1");
        }

        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        CuboidNsewGenerator.TURNS.forEach((facing, turn) -> {
            variants.put("facing=" + facing + ",half=lower", List.of(Variant.of(lowerModel).turnedY(turn)));
            variants.put("facing=" + facing + ",half=upper", List.of(Variant.of(upperModel).turnedY(turn)));
        });
        assets.blockstate(block, variants);

        Map<String, String> item = new LinkedHashMap<>();
        item.put("txt1", Assets.textureId(upper.textures().get(4)));
        item.put("txt2", Assets.textureId(lower.textures().get(4)));
        item.put("txt5", Assets.textureId(upper.textures().get(5)));
        item.put("txt6", Assets.textureId(lower.textures().get(5)));
        item.put("particle", item.get("txt1"));
        assets.model(Assets.itemModelId(block), Assets.NAMESPACE + ":item/cuboid_nsew_stack_item", item);
        assets.blockItem(block, Assets.itemModelId(block));
    }

    private static String model(Assets assets, BlockDefinition block, StackPart part, String name) {
        List<String> textures = part.textures() == null || part.textures().isEmpty()
                ? List.of("missing") : part.textures();
        JsonObject json = new JsonObject();
        json.addProperty("parent", "minecraft:block/block");
        String particle = textures.stream().filter(t -> t != null && !t.equals("transparent")).findFirst()
                .orElse(textures.getFirst());
        JsonObject map = new JsonObject();
        map.addProperty("particle", "westerosblocks:block/" + particle);
        if (textures.size() >= 5) map.addProperty("txt4", "westerosblocks:block/" + textures.get(4));
        if (textures.size() >= 6) map.addProperty("txt5", "westerosblocks:block/" + textures.get(5));
        json.add("textures", map);

        Box box = part.boundingBox();
        if (box != null) {
            JsonObject element = new JsonObject();
            element.add("from", array(box.xMin() * 16, box.yMin() * 16, box.zMin() * 16));
            element.add("to", array(box.xMax() * 16, box.yMax() * 16, box.zMax() * 16));
            JsonObject faces = new JsonObject();
            if (textures.size() >= 5 && !textures.get(4).equals("transparent")) {
                JsonObject west = new JsonObject();
                west.addProperty("texture", "#txt4");
                west.add("uv", array(0.0, 0.0, 16.0, 16.0));
                faces.add("west", west);
            }
            if (textures.size() >= 6 && !textures.get(5).equals("transparent")) {
                JsonObject east = new JsonObject();
                east.addProperty("cullface", "east");
                east.addProperty("texture", "#txt5");
                east.add("uv", array(0.0, 0.0, 16.0, 16.0));
                faces.add("east", east);
            }
            element.add("faces", faces);
            JsonArray elements = new JsonArray();
            elements.add(element);
            json.add("elements", elements);
        }

        // In the inventory the thin model is turned to show its face.
        JsonObject gui = new JsonObject();
        gui.add("rotation", array(0, 90, 0));
        gui.add("scale", array(0.825, 0.825, 0.825));
        gui.add("translation", array(0, 0, 0));
        JsonObject display = new JsonObject();
        display.add("gui", gui);
        json.add("display", display);

        String id = Assets.modelId(block, name);
        assets.model(id, json);
        return id;
    }

    private static JsonArray array(Number... values) {
        JsonArray array = new JsonArray();
        for (Number value : values) {
            array.add(value);
        }
        return array;
    }
}
