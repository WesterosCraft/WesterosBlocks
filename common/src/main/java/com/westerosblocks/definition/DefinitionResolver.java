package com.westerosblocks.definition;

import java.util.ArrayList;
import java.util.List;

/**
 * Fills in what a raw definition leaves implicit, then makes it read-only. After this every
 * block has at least one state, every state has its textures as weighted sets, and a shape
 * given as a box or as cuboids is available as both.
 */
final class DefinitionResolver {
    private DefinitionResolver() {
    }

    static void resolve(BlockDefinition def) {
        if (def.hasOverlayTextures()) {
            def.nonOpaque = true;
        }
        if (def.randomTextures == null && def.textures != null && !def.textures.isEmpty()) {
            def.randomTextures = List.of(TextureSet.single(def.textures));
        }

        if (def.states == null || def.states.isEmpty()) {
            StateDefinition base = new StateDefinition();
            base.stateID = "base";
            base.textures = def.textures;
            base.randomTextures = def.randomTextures;
            base.overlayTextures = def.overlayTextures;
            base.boundingBox = def.boundingBox;
            base.cuboids = def.cuboids;
            base.rotYOffset = 0;
            base.isCustomModel = def.isCustomModel;
            completeOwn(base);
            def.states = List.of(base);
        } else {
            for (int i = 0; i < def.states.size(); i++) {
                StateDefinition state = def.states.get(i);
                if (state.stateID == null || state.stateID.isEmpty()) {
                    state.stateID = "state" + i;
                }
                // The state's own values first, so nothing inherited replaces them.
                completeOwn(state);
                inherit(def, state);
                if (state.hasOverlayTextures()) {
                    def.nonOpaque = true;
                }
            }
        }
        freeze(def);
    }

    private static void completeOwn(StateDefinition state) {
        if (isEmpty(state.randomTextures) && !isEmpty(state.textures)) {
            state.randomTextures = List.of(TextureSet.single(state.textures));
        }
        if (!isEmpty(state.cuboids) && state.boundingBox == null) {
            state.boundingBox = Cuboid.bounds(state.cuboids);
        }
        boxAsCuboid(state);
    }

    private static void inherit(BlockDefinition def, StateDefinition state) {
        if (isEmpty(state.textures)) state.textures = def.textures;
        if (isEmpty(state.randomTextures)) state.randomTextures = def.randomTextures;
        if (isEmpty(state.overlayTextures)) state.overlayTextures = def.overlayTextures;
        if (state.boundingBox == null) state.boundingBox = def.boundingBox;
        if (isEmpty(state.cuboids)) state.cuboids = def.cuboids;
        boxAsCuboid(state);
    }

    private static void boxAsCuboid(StateDefinition state) {
        if (state.boundingBox != null && isEmpty(state.cuboids)) {
            state.cuboids = List.of(Cuboid.of(state.boundingBox));
        }
    }

    private static void freeze(BlockDefinition def) {
        def.customTags = copy(def.customTags);
        def.textures = copy(def.textures);
        def.randomTextures = copySets(def.randomTextures);
        def.overlayTextures = copy(def.overlayTextures);
        def.colorMults = copy(def.colorMults);
        def.tooltips = copy(def.tooltips);
        def.harvestLevel = copy(def.harvestLevel);
        def.collisionBoxes = copy(def.collisionBoxes);
        def.stack = copy(def.stack);
        def.cuboids = copy(def.cuboids);
        for (StateDefinition state : def.states) {
            state.textures = copy(state.textures);
            state.randomTextures = copySets(state.randomTextures);
            state.overlayTextures = copy(state.overlayTextures);
            state.cuboids = copy(state.cuboids);
        }
        def.states = List.copyOf(def.states);
    }

    private static List<TextureSet> copySets(List<TextureSet> sets) {
        if (sets == null) {
            return null;
        }
        List<TextureSet> out = new ArrayList<>(sets.size());
        for (TextureSet set : sets) {
            out.add(new TextureSet(copy(set.textures()), set.weight()));
        }
        return List.copyOf(out);
    }

    private static <T> List<T> copy(List<T> list) {
        return list == null ? null : List.copyOf(list);
    }

    private static boolean isEmpty(List<?> list) {
        return list == null || list.isEmpty();
    }
}
