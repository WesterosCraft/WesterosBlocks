package com.westerosblocks.definition;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Turns one {@link BlockSet} into a raw {@link BlockDefinition} per variant. The names,
 * types and shapes made here are part of the world contract: every one of them is a block
 * already placed on the map.
 */
final class BlockSetExpander {
    private BlockSetExpander() {
    }

    /** What a set makes when it lists no variants. */
    static final List<String> DEFAULT_VARIANTS = List.of("solid", "stairs", "slab", "wall", "fence", "hopper");

    private static final int[] ALL_FIRST_TEXTURE = {0, 0, 0, 0, 0, 0};

    /** A variant: its block type, the faces its texture list is built from, and its fixed shape. */
    private record Variant(String name, String type, List<String> faces, List<Cuboid> cuboids) {
        Variant(String name, String type, String... faces) {
            this(name, type, List.of(faces), null);
        }

        Variant shaped(Cuboid... cuboids) {
            return new Variant(name, type, faces, List.of(cuboids));
        }
    }

    private static Cuboid box(double x1, double y1, double z1, double x2, double y2, double z2) {
        return Cuboid.of(x1, y1, z1, x2, y2, z2, ALL_FIRST_TEXTURE);
    }

    private static final String[] SIX_FACES = {"bottom", "top", "west", "east", "south", "north"};
    private static final String[] ENDS_AND_SIDES = {"bottom", "top", "sides"};

    /** Every variant, in the order a set's blocks are registered. */
    private static final List<Variant> VARIANTS = List.of(
            new Variant("solid", "solid", SIX_FACES),
            new Variant("stairs", "stair", ENDS_AND_SIDES),
            new Variant("slab", "slab", ENDS_AND_SIDES),
            new Variant("wall", "wall", ENDS_AND_SIDES),
            new Variant("fence", "fence", ENDS_AND_SIDES),
            new Variant("hopper", "cuboid", "sides").shaped(
                    box(0.3755, 0, 0.3755, 0.6245, 0.275, 0.6245),
                    box(0.25, 0.275, 0.25, 0.75, 0.625, 0.75),
                    box(0, 0.625, 0, 1, 1, 1)),
            new Variant("tip", "cuboid", "sides").shaped(
                    box(0.3755, 0.625, 0.3755, 0.6245, 1, 0.6245),
                    box(0.25, 0.275, 0.25, 0.75, 0.625, 0.75),
                    box(0, 0, 0, 1, 0.275, 1)),
            new Variant("carpet", "cuboid", "sides").shaped(box(0, 0, 0, 1, 0.0625, 1)),
            new Variant("fence_gate", "fencegate", "sides"),
            new Variant("half_door", "cuboid-nsew", "sides"),
            new Variant("cover", "rail", "cover"),
            new Variant("hollow_hopper", "cuboid", "sides").shaped(
                    box(0.3755, 0.16, 0.3755, 0.6245, 0.275, 0.6245),
                    box(0.25, 0.275, 0.25, 0.75, 0.625, 0.75),
                    box(0, 0.625, 0, 1, 0.65, 1),
                    box(0, 0.625, 0, 0.125, 1, 1),
                    box(0.875, 0.625, 0, 1, 1, 1),
                    box(0, 0.625, 0, 1, 1, 0.125),
                    box(0, 0.625, 0.875, 1, 1, 1)),
            new Variant("log", "log", ENDS_AND_SIDES),
            new Variant("directional", "cuboid-nsew", SIX_FACES),
            new Variant("layer", "layer", "sides"),
            new Variant("pane", "pane", "sides", "top"),
            new Variant("sand", "sand", SIX_FACES),
            new Variant("path", "cuboid", "sides").shaped(box(0, 0, 0, 1, 0.9375, 1)),
            new Variant("window_frame", "solid", "window-topbottom", "window-topbottom", "window-frame"),
            new Variant("window_frame_mullion", "solid", "window-topbottom", "window-topbottom", "window-frame-mullion"),
            new Variant("arrow_slit", "solid", "window-topbottom", "window-topbottom", "arrow-slit"),
            new Variant("arrow_slit_window", "solid", "window-topbottom", "window-topbottom", "arrow-slit-window"),
            new Variant("arrow_slit_ornate", "solid", "window-topbottom", "window-topbottom", "arrow-slit-ornate"));

    private static final Set<String> OPENINGS = Set.of(
            "window_frame", "window_frame_mullion", "arrow_slit", "arrow_slit_window", "arrow_slit_ornate");

    /** Block types that read {@code lightOpacity}; a set's value reaches only these. */
    private static final Set<String> LIGHT_OPACITY_TYPES = Set.of("solid");

    static List<String> variantNames() {
        return VARIANTS.stream().map(Variant::name).toList();
    }

    static List<BlockDefinition> expand(BlockSet set) {
        List<String> enabled = set.variants != null && !set.variants.isEmpty() ? set.variants : DEFAULT_VARIANTS;
        Map<String, BlockOptions> options = byVariant(set.options);
        Map<String, List<String>> altCustomTags = byVariant(set.altCustomTags);
        Map<String, List<String>> altTextures = byVariant(set.altTextures);
        Map<String, List<BlockSet.VariantTextureSet>> altRandomTextures = byVariant(set.altRandomTextures);

        List<BlockDefinition> out = new ArrayList<>();
        for (Variant variant : VARIANTS) {
            if (enabled.contains(variant.name)) {
                out.add(build(set, variant, options, altCustomTags, altTextures, altRandomTextures));
            }
        }
        return out;
    }

    private static BlockDefinition build(BlockSet set, Variant variant,
                                         Map<String, BlockOptions> options,
                                         Map<String, List<String>> altCustomTags,
                                         Map<String, List<String>> altTextures,
                                         Map<String, List<BlockSet.VariantTextureSet>> altRandomTextures) {
        String v = variant.name;
        BlockDefinition def = new BlockDefinition();
        def.blockName = set.altNames != null && set.altNames.containsKey(v)
                ? set.altNames.get(v)
                : set.baseBlockName + ("solid".equals(v) ? "" : "_" + v);
        def.blockType = variant.type;
        def.label = label(set, v, def.blockName);

        if (set.hardness != null) def.hardness = set.hardness;
        if (set.resistance != null) def.resistance = set.resistance;
        def.soundGroup = set.soundGroup;
        if (LIGHT_OPACITY_TYPES.contains(def.blockType)) def.lightOpacity = set.lightOpacity;
        def.harvestLevel = set.harvestLevel;
        def.creativeTab = set.creativeTab;
        def.alphaRender = set.alphaRender;
        def.nonOpaque = set.nonOpaque;
        def.ambientOcclusion = set.ambientOcclusion;
        def.renderLayer = set.renderLayer;
        def.colorMult = set.colorMult;
        def.mapColor = set.mapColor;

        List<String> tags = new ArrayList<>();
        if (set.customTags != null) tags.addAll(set.customTags);
        for (String tag : altCustomTags.getOrDefault(v, List.of())) {
            if (!tags.contains(tag)) tags.add(tag);
        }
        if (!tags.isEmpty()) def.customTags = tags;

        def.options = options.containsKey(v) ? options.get(v) : defaultOptions(v);

        def.textures = nullIfEmpty(altTextures.containsKey(v)
                ? altTextures.get(v)
                : pick(faces(set.textures), variant));
        if (set.overlayTextures != null && !set.overlayTextures.isEmpty()) {
            def.overlayTextures = pick(faces(set.overlayTextures), variant);
        }

        // A variant's own random textures win over the set's.
        def.randomTextures = textureSets(altRandomTextures.get(v));
        if (def.randomTextures == null && set.randomTextures != null) {
            List<TextureSet> sets = new ArrayList<>();
            for (BlockSet.FaceTextureSet entry : set.randomTextures) {
                List<String> textures = pick(faces(entry.textures()), variant);
                if (textures != null) sets.add(new TextureSet(textures, entry.weightOrOne()));
            }
            if (!sets.isEmpty()) def.randomTextures = sets;
        }

        if (set.states != null && !set.states.isEmpty()) {
            List<StateDefinition> states = new ArrayList<>();
            for (BlockSet.State record : set.states) {
                if (!excludes(record.excludeVariants(), v)) {
                    states.add(state(record, variant));
                }
            }
            // One state is no choice: the block then has no state property and no toggle.
            if (states.size() >= 2) {
                def.states = states;
                def.options = new BlockOptions(def.options);
                def.options.toggleOnUse = true;
            }
        }

        if (variant.cuboids != null) {
            def.nonOpaque = true;
            def.cuboids = variant.cuboids;
        }
        switch (v) {
            case "half_door" -> def.boundingBox = new Box(0, 0.1875, 0, 1, 0, 1);
            case "directional" -> def.cuboids = List.of(Cuboid.of(0, 0, 0, 1, 1, 1, null));
            default -> {
                if (OPENINGS.contains(v)) {
                    def.nonOpaque = true;
                    def.renderLayer = "cutout";
                }
            }
        }
        return def;
    }

    private static StateDefinition state(BlockSet.State record, Variant variant) {
        String v = variant.name;
        StateDefinition state = new StateDefinition();
        state.stateID = record.stateID();
        state.textures = nullIfEmpty(record.altTextures() != null && record.altTextures().containsKey(v)
                ? record.altTextures().get(v)
                : pick(faces(record.textures()), variant));
        if (record.altRandomTextures() != null) {
            state.randomTextures = textureSets(record.altRandomTextures().get(v));
        }
        if (record.overlayTextures() != null && !record.overlayTextures().isEmpty()) {
            state.overlayTextures = pick(faces(record.overlayTextures()), variant);
        }
        if (record.lightValue() != null) state.luminance = record.lightValue().intValue();
        state.colorMult = record.colorMult();
        return state;
    }

    private static String label(BlockSet set, String variant, String blockName) {
        if (set.altLabels != null && set.altLabels.containsKey(variant)) {
            return set.altLabels.get(variant);
        }
        if (set.baseLabel != null) {
            return (set.baseLabel + ("solid".equals(variant) ? "" : " " + titleCase(variant))).trim();
        }
        return titleCase(blockName);
    }

    /** {@code fence_gate} becomes {@code Fence Gate}. */
    static String titleCase(String name) {
        StringBuilder sb = new StringBuilder();
        for (String word : name.split("_")) {
            if (!word.isEmpty()) {
                if (!sb.isEmpty()) sb.append(' ');
                sb.append(Character.toUpperCase(word.charAt(0))).append(word, 1, word.length());
            }
        }
        return sb.toString();
    }

    private static BlockOptions defaultOptions(String variant) {
        BlockOptions options = new BlockOptions();
        switch (variant) {
            case "stairs", "wall", "fence", "pane" -> options.unconnect = false;
            case "cover" -> options.allowUnsupported = true;
            default -> {
                if (!OPENINGS.contains(variant)) return null;
                options.connectstate = true;
            }
        }
        return options;
    }

    /** Splits keys such as {@code "solid,stairs"} so each variant has its own entry. */
    private static <T> Map<String, T> byVariant(Map<String, T> map) {
        Map<String, T> out = new HashMap<>();
        if (map != null) {
            map.forEach((key, value) -> {
                for (String k : key.split(",")) {
                    out.put(k.trim(), value);
                }
            });
        }
        return out;
    }

    /**
     * Fills in the faces a texture map implies: {@code all} covers top, bottom and sides,
     * {@code sides} covers the four directions, and a map with only top and bottom uses the
     * bottom for its sides.
     */
    private static Map<String, String> faces(Map<String, String> textures) {
        if (textures == null) {
            return null;
        }
        Map<String, String> out = new HashMap<>(textures);
        String all = out.get("all");
        if (all != null) {
            out.putIfAbsent("bottom", all);
            out.putIfAbsent("top", all);
            out.putIfAbsent("sides", all);
        }
        String sides = out.get("sides");
        if (sides != null) {
            for (String face : List.of("west", "east", "south", "north")) {
                out.putIfAbsent(face, sides);
            }
        } else if (out.containsKey("bottom")) {
            out.put("sides", out.get("bottom"));
        }
        out.putIfAbsent("window-topbottom", "transparent");
        if (out.containsKey("sides")) {
            out.putIfAbsent("cover", out.get("sides"));
        }
        return out;
    }

    /** The variant's texture list from a face map, or {@code null} when no face matches. */
    private static List<String> pick(Map<String, String> faces, Variant variant) {
        if (faces == null) {
            return null;
        }
        List<String> out = new ArrayList<>();
        for (String face : variant.faces) {
            String texture = faces.get(face);
            if (texture != null) out.add(texture);
        }
        return out.isEmpty() ? null : out;
    }

    private static List<TextureSet> textureSets(List<BlockSet.VariantTextureSet> entries) {
        if (entries == null) {
            return null;
        }
        List<TextureSet> out = new ArrayList<>();
        for (BlockSet.VariantTextureSet entry : entries) {
            if (entry.textures() != null && !entry.textures().isEmpty()) {
                out.add(new TextureSet(entry.textures(), entry.weightOrOne()));
            }
        }
        return out.isEmpty() ? null : out;
    }

    private static boolean excludes(String excludeVariants, String variant) {
        if (excludeVariants == null) {
            return false;
        }
        for (String name : excludeVariants.split(",")) {
            if (name.trim().equals(variant)) return true;
        }
        return false;
    }

    private static <T> List<T> nullIfEmpty(List<T> list) {
        return list == null || list.isEmpty() ? null : list;
    }
}
