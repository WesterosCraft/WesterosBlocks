package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.definition.BlockDefinition;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Block type {@code trapdoor}: the game's trapdoor models with one texture. */
public final class TrapDoorGenerator implements BlockGenerator {
    private static final Map<String, Integer> TURNS = new LinkedHashMap<>();

    static {
        TURNS.put("north", 0);
        TURNS.put("south", 180);
        TURNS.put("east", 90);
        TURNS.put("west", 270);
    }

    @Override
    public void generate(BlockDefinition block, Assets assets) {
        Map<String, String> textures = Map.of("texture", Assets.textureId(block.textures().getFirst()));
        Map<String, String> models = new LinkedHashMap<>();
        for (String name : List.of("bottom", "top", "open")) {
            models.put(name, Assets.modelId(block, name));
            assets.model(models.get(name), "minecraft:block/template_orientable_trapdoor_" + name, textures);
        }
        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        TURNS.forEach((facing, turn) -> {
            variants.put("facing=" + facing + ",half=bottom,open=false",
                    List.of(new Variant(models.get("bottom"), 0, turn, false, 1)));
            variants.put("facing=" + facing + ",half=top,open=false",
                    List.of(new Variant(models.get("top"), 0, turn, false, 1)));
            variants.put("facing=" + facing + ",half=bottom,open=true",
                    List.of(new Variant(models.get("open"), 0, turn, false, 1)));
            // Hinged at the top it hangs the other way round.
            variants.put("facing=" + facing + ",half=top,open=true",
                    List.of(new Variant(models.get("open"), 180, (turn + 180) % 360, false, 1)));
        });
        assets.blockstate(block, variants);
        assets.blockItem(block, models.get("bottom"));
    }
}
