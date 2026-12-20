package com.westerosblocks.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Turns a raw definition into the resolved one the game, datagen and every exporter read.
 *
 * <p>A raw definition mirrors the JSON: either an entry of the {@code blocks} section as Gson
 * read it, or a block set variant as {@link BlockSetExpander} built it. Resolving fills in what
 * the JSON leaves implicit (a synthetic {@code base} state, texture lists as weighted sets,
 * state geometry inherited from the block) and then freezes every list, so nothing can edit a
 * block after this point. {@link BlockDefinitionRegistry} resolves each definition exactly once.
 */
final class BlockDefinitionResolver {
    private BlockDefinitionResolver() {}

    static void resolve(BlockDefinition def) {
        if (def.resolved) {
            throw new IllegalStateException("Block '" + def.blockName + "' is already resolved");
        }

        if (def.hasOverlayTextures()) {
            def.nonOpaque = true;
        }
        normalizeBaseTextures(def);
        resolveStates(def);
        collectStateIds(def);
        freeze(def);

        def.resolved = true;
    }

    /** A plain texture list becomes one weighted set, unless the block lists sets itself. */
    private static void normalizeBaseTextures(BlockDefinition def) {
        if (def.randomTextures == null && def.textures != null && !def.textures.isEmpty()) {
            def.randomTextures = new ArrayList<>();
            def.randomTextures.add(textureSet(def.textures));
        }
    }

    /**
     * Gives every block at least one state, as in 1.18.2: a block without states gets a
     * synthetic {@code base} state carrying the block's own textures and geometry. Listed
     * states inherit what they leave out from the block.
     */
    private static void resolveStates(BlockDefinition def) {
        if (def.states == null || def.states.isEmpty()) {
            StateVariant base = new StateVariant();
            base.stateID = "base";
            base.textures = def.textures;
            base.randomTextures = def.randomTextures;
            base.overlayTextures = def.overlayTextures;
            base.boundingBox = def.boundingBox;
            base.cuboids = def.cuboids;
            base.rotYOffset = 0;
            base.isCustomModel = def.isCustomModel;
            resolveState(base);

            def.states = new ArrayList<>();
            def.states.add(base);
            return;
        }

        for (int i = 0; i < def.states.size(); i++) {
            StateVariant state = def.states.get(i);
            if (state.stateID == null || state.stateID.isEmpty()) {
                state.stateID = "state" + i;
            }
            // The state's own textures and geometry first, so inheritance can't overwrite them.
            resolveState(state);
            inheritFromBlock(def, state);
            if (state.hasOverlayTextures()) {
                def.nonOpaque = true;
            }
        }
    }

    /** Normalizes a state's textures and makes its bounding box and cuboids agree. */
    private static void resolveState(StateVariant state) {
        if ((state.randomTextures == null || state.randomTextures.isEmpty())
                && state.textures != null && !state.textures.isEmpty()) {
            state.randomTextures = new ArrayList<>();
            state.randomTextures.add(textureSet(state.textures));
        }
        if (state.cuboids != null && !state.cuboids.isEmpty() && state.boundingBox == null) {
            state.boundingBox = boundsOf(state.cuboids);
        }
        if (state.boundingBox != null && (state.cuboids == null || state.cuboids.isEmpty())) {
            state.cuboids = List.of(cuboidOf(state.boundingBox));
        }
    }

    /** A state takes from its block every texture list and shape it doesn't set itself. */
    private static void inheritFromBlock(BlockDefinition def, StateVariant state) {
        if ((state.textures == null || state.textures.isEmpty()) && def.textures != null) {
            state.textures = new ArrayList<>(def.textures);
        }
        if ((state.randomTextures == null || state.randomTextures.isEmpty()) && def.randomTextures != null) {
            state.randomTextures = new ArrayList<>(def.randomTextures);
        }
        if ((state.overlayTextures == null || state.overlayTextures.isEmpty()) && def.overlayTextures != null) {
            state.overlayTextures = new ArrayList<>(def.overlayTextures);
        }
        if (state.boundingBox == null && def.boundingBox != null) {
            state.boundingBox = def.boundingBox;
        }
        if ((state.cuboids == null || state.cuboids.isEmpty()) && def.cuboids != null) {
            state.cuboids = new ArrayList<>(def.cuboids);
        }
        if (state.boundingBox != null && (state.cuboids == null || state.cuboids.isEmpty())) {
            state.cuboids = List.of(cuboidOf(state.boundingBox));
        }
    }

    /** Records the state ids, in order, of a block with more than one state. */
    private static void collectStateIds(BlockDefinition def) {
        if (def.states != null && def.states.size() > 1) {
            List<String> ids = new ArrayList<>();
            for (StateVariant state : def.states) {
                ids.add(state.getStateID());
            }
            def.stateIds = List.copyOf(ids);
        }
    }

    /** Makes every list a resolved block holds read-only. */
    private static void freeze(BlockDefinition def) {
        def.customTags = frozen(def.customTags);
        def.textures = frozen(def.textures);
        def.overlayTextures = frozen(def.overlayTextures);
        def.harvestLevel = frozen(def.harvestLevel);
        def.cuboids = frozen(def.cuboids);
        def.freezeOwnLists();
        def.randomTextures = frozenSets(def.randomTextures);
        for (StateVariant state : def.states) {
            state.textures = frozen(state.textures);
            state.randomTextures = frozenSets(state.randomTextures);
            state.overlayTextures = frozen(state.overlayTextures);
            state.cuboids = frozen(state.cuboids);
        }
        def.states = frozen(def.states);
    }

    private static List<RandomTextureVariant> frozenSets(List<RandomTextureVariant> sets) {
        if (sets != null) {
            for (RandomTextureVariant set : sets) {
                set.textures = frozen(set.textures);
            }
        }
        return frozen(sets);
    }

    /** A read-only view; {@code null} stays {@code null}, and a frozen list is kept as it is. */
    private static <T> List<T> frozen(List<T> list) {
        return list == null ? null : Collections.unmodifiableList(list);
    }

    private static RandomTextureVariant textureSet(List<String> textures) {
        RandomTextureVariant set = new RandomTextureVariant();
        set.textures = new ArrayList<>(textures);
        set.weight = 1;
        return set;
    }

    private static BoundingBox boundsOf(List<CuboidElement> cuboids) {
        double minX = 1.0, minY = 1.0, minZ = 1.0;
        double maxX = 0.0, maxY = 0.0, maxZ = 0.0;
        for (CuboidElement c : cuboids) {
            minX = Math.min(minX, c.getXMin());
            minY = Math.min(minY, c.getYMin());
            minZ = Math.min(minZ, c.getZMin());
            maxX = Math.max(maxX, c.getXMax());
            maxY = Math.max(maxY, c.getYMax());
            maxZ = Math.max(maxZ, c.getZMax());
        }
        BoundingBox box = new BoundingBox();
        box.xMin = minX;
        box.xMax = maxX;
        box.yMin = minY;
        box.yMax = maxY;
        box.zMin = minZ;
        box.zMax = maxZ;
        return box;
    }

    private static CuboidElement cuboidOf(BoundingBox box) {
        CuboidElement c = new CuboidElement();
        c.xMin = box.xMin;
        c.xMax = box.xMax;
        c.yMin = box.yMin;
        c.yMax = box.yMax;
        c.zMin = box.zMin;
        c.zMax = box.zMax;
        return c;
    }
}
