package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Choice;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.StateDefinition;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block type {@code mounted}: a cuboid block that hangs on a wall. Generated models are drawn
 * facing east; hand-made ones are drawn facing north.
 */
public final class MountedGenerator extends CuboidGenerator {
    @Override
    public void generate(BlockDefinition block, Assets assets) {
        Map<String, List<Choice>> models = models(block, assets);
        if (models.isEmpty()) {
            throw new IllegalStateException("Block '" + block.name() + "' has no models");
        }
        boolean manyStates = block.states().size() > 1;
        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        for (StateDefinition state : block.states()) {
            List<Choice> choices = models.get(state.id());
            if (choices == null || choices.isEmpty()) {
                continue;
            }
            (state.customModel() ? FurnaceGenerator.TURNS : CuboidNsewGenerator.TURNS).forEach((facing, turn) ->
                    variants.put("facing=" + facing + (manyStates ? ",state=" + state.id() : ""),
                            Assets.variants(choices, 1).stream()
                                    .map(variant -> variant.turnedY(turn + state.rotYOffset())).toList()));
        }
        assets.blockstate(block, variants);
        assets.blockItem(block, models.values().iterator().next().getFirst().model());
    }
}
