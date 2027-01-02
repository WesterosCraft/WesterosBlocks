package com.westerosblocks.definition;

import java.util.List;
import java.util.Map;

/**
 * An entry of the {@code blockSets} section: one material that {@link BlockSetExpander}
 * turns into a block per variant (solid, stairs, slab, wall and so on). Texture maps are
 * keyed by face ({@code all}, {@code sides}, {@code top}, ...); the {@code alt*} maps are
 * keyed by variant, and a key may name several variants separated by commas.
 */
final class BlockSet {
    String baseBlockName;
    String baseLabel;
    List<String> variants;
    Map<String, String> altNames;
    Map<String, String> altLabels;
    Map<String, BlockOptions> options;
    Map<String, List<String>> altCustomTags;
    Map<String, List<String>> altTextures;
    Map<String, List<VariantTextureSet>> altRandomTextures;
    Float hardness;
    String soundGroup;
    Float resistance;
    Integer lightOpacity;
    Boolean ambientOcclusion;
    List<HarvestLevel> harvestLevel;
    String creativeTab;
    List<String> customTags;
    Boolean alphaRender;
    Boolean nonOpaque;
    String renderLayer;
    String colorMult;
    String mapColor;
    Map<String, String> textures;
    Map<String, String> overlayTextures;
    List<FaceTextureSet> randomTextures;
    List<State> states;

    /** A weighted texture choice given by face, shared by every variant. */
    record FaceTextureSet(Map<String, String> textures, Integer weight) {
        int weightOrOne() {
            return weight != null ? weight : 1;
        }
    }

    /** A weighted texture choice for one variant, as that variant's ordered texture list. */
    record VariantTextureSet(List<String> textures, Integer weight) {
        int weightOrOne() {
            return weight != null ? weight : 1;
        }
    }

    /** One value of the {@code state} property for the whole set. */
    record State(String stateID, String excludeVariants, Float lightValue, String colorMult,
                 Map<String, List<String>> altTextures,
                 Map<String, List<VariantTextureSet>> altRandomTextures,
                 Map<String, String> textures, Map<String, String> overlayTextures) {
    }
}
