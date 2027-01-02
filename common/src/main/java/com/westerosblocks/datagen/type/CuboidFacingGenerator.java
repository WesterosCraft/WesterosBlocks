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

/**
 * Block types {@code cuboid-ne} and {@code cuboid-nsewud}: the cuboid models turned for
 * each value of the block's {@code axis} or {@code facing} property.
 */
public final class CuboidFacingGenerator extends CuboidGenerator {
    /** A property value and the turn, about X then Y, that shows the model that way. */
    private record Turn(String value, int x, int y) {
    }

    private final String property;
    private final List<Turn> turns;
    private final boolean drawnFacingNorth;

    private CuboidFacingGenerator(String property, boolean drawnFacingNorth, List<Turn> turns) {
        this.property = property;
        this.drawnFacingNorth = drawnFacingNorth;
        this.turns = turns;
    }

    public static CuboidFacingGenerator northEast() {
        return new CuboidFacingGenerator("axis", false, List.of(new Turn("x", 0, 0), new Turn("z", 0, 90)));
    }

    public static CuboidFacingGenerator sixWay() {
        return new CuboidFacingGenerator("facing", true, List.of(
                new Turn("north", 0, 0), new Turn("east", 0, 90), new Turn("south", 0, 180),
                new Turn("west", 0, 270), new Turn("up", 270, 0), new Turn("down", 90, 0)));
    }

    /** Definitions draw the boxes facing east; the six-way models are drawn facing north. */
    @Override
    protected List<Cuboid> cuboids(BlockDefinition block) {
        if (!drawnFacingNorth || block.cuboids() == null || block.cuboids().isEmpty()) {
            return null;
        }
        return block.cuboids().stream().map(Cuboid::turnedY270).toList();
    }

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
            for (Turn turn : turns) {
                List<Variant> list = new ArrayList<>();
                for (Variant v : Assets.variants(choices, 1)) {
                    list.add(new Variant(v.model(), turn.x(), 0, false, v.weight()).turnedY(turn.y() + state.rotYOffset()));
                }
                variants.put(property + "=" + turn.value() + (manyStates ? ",state=" + state.id() : ""), list);
            }
        }
        assets.blockstate(block, variants);
        assets.blockItem(block, models.values().iterator().next().getFirst().model());
    }
}
