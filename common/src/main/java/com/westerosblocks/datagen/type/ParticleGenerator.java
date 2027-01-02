package com.westerosblocks.datagen.type;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.definition.BlockDefinition;

import java.util.List;
import java.util.Map;

/**
 * Block type {@code particle}: a small marker cube that a Polytone file turns into a particle
 * source. The item shows its own picture, the definition's {@code itemTexture}, or the cube.
 */
public final class ParticleGenerator implements BlockGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        String texture = Assets.NAMESPACE + ":block/particle_emitter/on";
        JsonObject textures = new JsonObject();
        textures.addProperty("all", texture);
        textures.addProperty("particle", texture);
        JsonObject element = new JsonObject();
        element.add("from", numbers(6, 0, 6));
        element.add("to", numbers(10, 4, 10));
        JsonObject faces = new JsonObject();
        for (String name : List.of("down", "up", "north", "south", "west", "east")) {
            JsonObject face = new JsonObject();
            face.addProperty("texture", "#all");
            face.add("uv", numbers(6, 6, 10, 10));
            faces.add(name, face);
        }
        element.add("faces", faces);
        JsonArray elements = new JsonArray();
        elements.add(element);
        JsonObject model = new JsonObject();
        model.add("textures", textures);
        model.add("elements", elements);

        String id = Assets.modelId(block, "on");
        assets.model(id, model);
        assets.blockstate(block, Map.of("", List.of(Variant.of(id))));

        String icon = block.customItemTexture() ? Assets.NAMESPACE + ":item/" + block.name()
                : block.itemTexture() != null && !block.itemTexture().isEmpty() ? Assets.textureId(block.itemTexture())
                : null;
        if (icon == null) {
            assets.blockItem(block, id);
        } else {
            assets.model(Assets.itemModelId(block), "minecraft:item/generated", Map.of("layer0", icon));
            assets.blockItem(block, Assets.itemModelId(block));
        }
    }

    private static JsonArray numbers(double... values) {
        JsonArray array = new JsonArray();
        for (double value : values) {
            array.add(value);
        }
        return array;
    }
}
