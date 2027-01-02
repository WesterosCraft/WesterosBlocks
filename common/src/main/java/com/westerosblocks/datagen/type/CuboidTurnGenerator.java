package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Choice;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.StateDefinition;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block types {@code cuboid-16way} and {@code cuboid-8way}. Each state has a straight model
 * and models turned part of a quarter turn; the blockstate adds whole quarter turns.
 */
public final class CuboidTurnGenerator extends CuboidGenerator {
    /** One of the models of a state: its name suffix and the turn built into it. */
    private static final class Part extends CuboidGenerator {
        private final String suffix;
        private final Float rotation;

        Part(String suffix, Float rotation) {
            this.suffix = suffix;
            this.rotation = rotation;
        }

        @Override
        protected String nameSuffix() {
            return suffix;
        }

        @Override
        protected Float modelRotation(StateDefinition state) {
            return rotation;
        }
    }

    private final List<Part> parts;
    private final boolean eightWay;

    private CuboidTurnGenerator(boolean eightWay, List<Part> parts) {
        this.eightWay = eightWay;
        this.parts = parts;
    }

    public static CuboidTurnGenerator sixteenWay() {
        return new CuboidTurnGenerator(false, List.of(new Part("", null), new Part("_rotn22", -22.5F),
                new Part("_rotn45", -45F), new Part("_rot22", 22.5F)));
    }

    public static CuboidTurnGenerator eightWay() {
        return new CuboidTurnGenerator(true, List.of(new Part("", null), new Part("_rotn45", -45F)));
    }

    @Override
    public void generate(BlockDefinition block, Assets assets) {
        boolean manyStates = block.states().size() > 1;
        List<Map<String, List<Choice>>> byPart = new ArrayList<>();
        for (Part part : parts) {
            if (block.customModel() && !manyStates) {
                String id = Assets.NAMESPACE + ":block/custom/" + block.name() + "/base" + part.suffix + "_v1";
                byPart.add(Map.of(block.states().getFirst().id(), List.of(new Choice(id, 1))));
            } else {
                byPart.add(part.models(block, assets));
            }
        }
        if (byPart.getFirst().isEmpty()) {
            throw new IllegalStateException("Block '" + block.name() + "' has no models");
        }

        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        for (StateDefinition state : block.states()) {
            for (int rotation = 0; rotation < 16; rotation++) {
                int part;
                int turn;
                if (eightWay) {
                    int step = rotation / 2;
                    part = step % 2;
                    turn = 90 * (step / 2);
                } else {
                    part = rotation % 4;
                    turn = 90 * (((rotation + 1) % 16) / 4) % 360;
                }
                List<Choice> choices = byPart.get(part).get(state.id());
                if (choices == null || choices.isEmpty()) {
                    continue;
                }
                List<Variant> list = Assets.variants(choices, 1).stream().map(v -> v.turnedY(turn)).toList();
                variants.put("rotation=" + rotation + (manyStates ? ",state=" + state.id() : ""), list);
            }
        }
        assets.blockstate(block, variants);
        assets.blockItem(block, byPart.getFirst().values().iterator().next().getFirst().model());
    }
}
