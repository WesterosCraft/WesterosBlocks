package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Choice;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.Cuboid;
import com.westerosblocks.definition.StateDefinition;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Block type {@code cuboid-nsew}: the cuboid models, drawn facing east and turned for each
 * facing. A {@code trapdoor} block has three more models per state: at the top of the
 * block, open from the bottom and open from the top.
 */
public class CuboidNsewGenerator extends CuboidGenerator {
    /** Facing to the turn that brings an east-facing model round to it. */
    static final Map<String, Integer> TURNS = turns();

    private final String suffix;
    private final UnaryOperator<Cuboid> move;

    public CuboidNsewGenerator() {
        this("", null);
    }

    private CuboidNsewGenerator(String suffix, UnaryOperator<Cuboid> move) {
        this.suffix = suffix;
        this.move = move;
    }

    @Override
    public void generate(BlockDefinition block, Assets assets) {
        Map<String, List<Choice>> models = models(block, assets);
        if (models.isEmpty()) {
            throw new IllegalStateException("Block '" + block.name() + "' has no models");
        }
        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        if (block.options().trapdoor()) {
            addVariants(variants, block, models, ",half=bottom,open=false");
            addVariants(variants, block, new CuboidNsewGenerator("_top", Cuboid::atTop).models(block, assets),
                    ",half=top,open=false");
            addVariants(variants, block,
                    new CuboidNsewGenerator("_open", c -> c.atTop().tipped(Cuboid.Tip.UP)).models(block, assets),
                    ",half=bottom,open=true");
            addVariants(variants, block,
                    new CuboidNsewGenerator("_top_open", c -> c.tipped(Cuboid.Tip.DOWN)).models(block, assets),
                    ",half=top,open=true");
        } else {
            addVariants(variants, block, models, "");
        }
        assets.blockstate(block, variants);
        assets.blockItem(block, models.values().iterator().next().getFirst().model());
    }

    @Override
    protected List<Cuboid> cuboids(BlockDefinition block) {
        return move == null ? null : block.cuboids().stream().map(move).toList();
    }

    @Override
    protected String nameSuffix() {
        return suffix;
    }

    /** One variant per facing and state: the state's models turned to the facing, plus the state's own turn. */
    static void addVariants(Map<String, List<Variant>> variants, BlockDefinition block,
                            Map<String, List<Choice>> models, String keySuffix) {
        boolean manyStates = block.states().size() > 1;
        for (StateDefinition state : block.states()) {
            List<Choice> choices = models.get(state.id());
            if (choices == null || choices.isEmpty()) {
                continue;
            }
            TURNS.forEach((facing, turn) -> {
                List<Variant> list = new ArrayList<>();
                for (Variant variant : Assets.variants(choices, 1)) {
                    list.add(variant.turnedY(turn + state.rotYOffset()));
                }
                variants.put("facing=" + facing + (manyStates ? ",state=" + state.id() : "") + keySuffix, list);
            });
        }
    }

    private static Map<String, Integer> turns() {
        Map<String, Integer> turns = new LinkedHashMap<>();
        turns.put("north", 270);
        turns.put("east", 0);
        turns.put("south", 90);
        turns.put("west", 180);
        return turns;
    }
}
