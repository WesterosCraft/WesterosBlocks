package com.westerosblocks.data;

import com.google.gson.annotations.SerializedName;

import java.util.List;
import java.util.Map;

/**
 * Represents a block set definition loaded from the "blockSets" section of definitions/WesterosBlocks.json.
 * Block sets define a base block with multiple variants (solid, stairs, slab, wall, fence, etc.)
 * that share common properties but may have variant-specific overrides.
 *
 * <p>This class expands to multiple BlockDefinition instances.
 */
public class BlockSetDefinition {
    /** The base name used to generate variant names (e.g., "arbor_brick" → "arbor_brick_stairs") */
    @SerializedName("baseBlockName")
    private String baseBlockName;

    /** The base label for all variants (e.g., "Medium Ashlar Arbor" → "Medium Ashlar Arbor Stairs") */
    @SerializedName("baseLabel")
    private String baseLabel;

    /** List of variants to create (e.g., ["solid", "stairs", "slab", "wall", "fence"]) */
    @SerializedName("variants")
    private List<String> variants;

    /** Alternative names for specific variants (e.g., {"solid": "birch_planks"}) */
    @SerializedName("altNames")
    private Map<String, String> altNames;

    /** Alternative labels for specific variants */
    @SerializedName("altLabels")
    private Map<String, String> altLabels;

    /** Options attributes for specific variants (e.g., {"fence_gate": {"locked": true}}) */
    @SerializedName("options")
    private Map<String, OptionsProperties> options;

    /** Custom tags for specific variants (e.g., {"solid": ["wood_ctm"]}) */
    @SerializedName("altCustomTags")
    private Map<String, List<String>> altCustomTags;

    /** Alternative textures for specific variants (e.g., {"solid": ["tex1", "tex2", "tex3"]}) */
    @SerializedName("altTextures")
    private Map<String, List<String>> altTextures;

    /**
     * Alternative <em>random</em> textures for specific variants, e.g.
     * {"slab": [{"textures": ["all", "directional1", "all"]}, ...]}. Each entry is a
     * positional texture list (same convention as {@link #altTextures}) plus an optional
     * weight; the variant picks randomly among them. Needed for CTM blocks like slate
     * whose slab face cycles through several connected-texture tiles.
     */
    @SerializedName("altRandomTextures")
    private Map<String, List<AltRandomTextureEntry>> altRandomTextures;

    /** Block hardness */
    @SerializedName("hardness")
    private Float hardness;

    /** Sound effect when walking/placing/breaking */
    @SerializedName("soundGroup")
    private String soundGroup;

    /** Explosion resistance */
    @SerializedName("resistance")
    private Float resistance;

    /** Light opacity (0-15); only block types that read it (solid) receive it */
    @SerializedName("lightOpacity")
    private Integer lightOpacity;

    /** False turns ambient occlusion off on every variant (see BlockDefinition). */
    @SerializedName("ambientOcclusion")
    private Boolean ambientOcclusion;

    /** Harvest level requirements */
    @SerializedName("harvestLevel")
    private List<HarvestLevel> harvestLevel;

    /** Creative tab */
    @SerializedName("creativeTab")
    private String creativeTab;

    /** Custom tags (applied to all variants unless overridden) */
    @SerializedName("customTags")
    private List<String> customTags;

    /** Alpha rendering for transparency */
    @SerializedName("alphaRender")
    private Boolean alphaRender;

    /** Non-opaque block */
    @SerializedName("nonOpaque")
    private Boolean nonOpaque;

    /** Render layer - "cutout", "cutout_mipped", or "translucent" */
    @SerializedName("renderLayer")
    private String renderLayer;

    /** Color multiplier */
    @SerializedName("colorMult")
    private String colorMult;

    /** Map color name (constant on net.minecraft.block.MapColor, e.g. "STONE_GRAY"). Optional override. */
    @SerializedName("mapColor")
    private String mapColor;

    /**
     * Texture map for variants.
     * Supports special keys: "all", "sides", "bottom", "top", "west", "east", "south", "north"
     * Also supports variant-specific keys like "arrow-slit", "window-frame", "cover"
     */
    @SerializedName("textures")
    private Map<String, String> textures;

    /** Overlay texture map (for tinted blocks with overlays) */
    @SerializedName("overlayTextures")
    private Map<String, String> overlayTextures;

    /**
     * Random texture variants applied to all variants in this block set.
     * Each entry contains a texture map that will be expanded for the specific variant type.
     */
    @SerializedName("randomTextures")
    private List<RandomTextureEntry> randomTextures;

    /**
     * Random texture entry for block sets.
     * Contains a texture map that will be expanded based on variant requirements.
     */
    public static class RandomTextureEntry {
        @SerializedName("textures")
        private Map<String, String> textures;

        @SerializedName("weight")
        private Integer weight;

        public Map<String, String> getTextures() { return textures; }
        public Integer getWeight() { return weight != null ? weight : 1; }
    }

    /**
     * Per-variant random texture entry. Unlike {@link RandomTextureEntry}, the textures are
     * a positional list (same convention as {@code altTextures}), not a keyed map.
     */
    public static class AltRandomTextureEntry {
        @SerializedName("textures")
        private List<String> textures;

        @SerializedName("weight")
        private Integer weight;

        public List<String> getTextures() { return textures; }
        public Integer getWeight() { return weight != null ? weight : 1; }
    }

    /** State records for blocks with multiple states */
    @SerializedName("states")
    private List<StateRecord> states;

    /**
     * State record for block sets with multiple states.
     * Each state can have its own textures and properties.
     */
    public static class StateRecord {
        @SerializedName("stateID")
        private String stateID;

        @SerializedName("excludeVariants")
        private String excludeVariants;

        @SerializedName("lightValue")
        private Float lightValue;

        @SerializedName("colorMult")
        private String colorMult;

        @SerializedName("altTextures")
        private Map<String, List<String>> altTextures;

        @SerializedName("altRandomTextures")
        private Map<String, List<AltRandomTextureEntry>> altRandomTextures;

        @SerializedName("textures")
        private Map<String, String> textures;

        @SerializedName("overlayTextures")
        private Map<String, String> overlayTextures;

        public String getStateID() { return stateID; }
        public String getExcludeVariants() { return excludeVariants; }
        public Float getLightValue() { return lightValue; }
        public String getColorMult() { return colorMult; }
        public Map<String, List<String>> getAltTextures() { return altTextures; }
        public Map<String, List<AltRandomTextureEntry>> getAltRandomTextures() { return altRandomTextures; }
        public Map<String, String> getTextures() { return textures; }
        public Map<String, String> getOverlayTextures() { return overlayTextures; }
    }

    // === GETTERS ===

    public String getBaseBlockName() { return baseBlockName; }
    public String getBaseLabel() { return baseLabel; }
    public List<String> getVariants() { return variants; }
    public Map<String, String> getAltNames() { return altNames; }
    public Map<String, String> getAltLabels() { return altLabels; }
    public Map<String, OptionsProperties> getOptions() { return options; }
    public Map<String, List<String>> getAltCustomTags() { return altCustomTags; }
    public Map<String, List<String>> getAltTextures() { return altTextures; }
    public Map<String, List<AltRandomTextureEntry>> getAltRandomTextures() { return altRandomTextures; }

    public Float getHardness() { return hardness; }
    public String getSoundGroup() { return soundGroup; }
    public Float getResistance() { return resistance; }
    public Integer getLightOpacity() { return lightOpacity; }
    public Boolean getAmbientOcclusion() { return ambientOcclusion; }
    public List<HarvestLevel> getHarvestLevel() { return harvestLevel; }
    public String getCreativeTab() { return creativeTab; }
    public List<String> getCustomTags() { return customTags; }

    public Boolean getAlphaRender() { return alphaRender; }
    public Boolean getNonOpaque() { return nonOpaque; }
    public String getRenderLayer() { return renderLayer; }
    public String getColorMult() { return colorMult; }
    public String getMapColor() { return mapColor; }

    public Map<String, String> getTextures() { return textures; }
    public Map<String, String> getOverlayTextures() { return overlayTextures; }
    public List<RandomTextureEntry> getRandomTextures() { return randomTextures; }
    public List<StateRecord> getStates() { return states; }

    // === UTILITY METHODS ===

    public boolean hasVariants() {
        return variants != null && !variants.isEmpty();
    }

    public boolean hasStates() {
        return states != null && !states.isEmpty();
    }

    public boolean hasTextures() {
        return (textures != null && !textures.isEmpty()) ||
               (randomTextures != null && !randomTextures.isEmpty());
    }

    @Override
    public String toString() {
        return String.format("BlockSetDefinition{baseBlockName='%s', variants=%d}",
                baseBlockName, variants != null ? variants.size() : 0);
    }
}
