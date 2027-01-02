package com.westerosblocks.data;

import com.google.gson.annotations.SerializedName;
import com.westerosblocks.utils.ModProperties;

import java.util.*;

/**
 * Represents a block definition loaded from the "blocks" section of definitions/WesterosBlocks.json.
 * These definitions are used to automatically register blocks with their properties.
 */
public class BlockDefinition {
    /**
     * The unique identifier for this block (e.g., "oak_table", "stone_wall")
     */
    // Fields that BlockSetExpander sets directly are package-private (not private).
    // Gson still works with package-private fields via Field.setAccessible(true).

    @SerializedName("blockName")
    String blockName;

    @SerializedName("blockType")
    String blockType;

    @SerializedName("soundGroup")
    String soundGroup;

    @SerializedName("resistance")
    float resistance;

    @SerializedName("hardness")
    float hardness;

    @SerializedName("strength")
    private Float strength;

    @SerializedName("creativeTab")
    String creativeTab;

    @SerializedName("customTags")
    List<String> customTags;

    @SerializedName("label")
    String label;

    @SerializedName("textures")
    List<String> textures;

    @SerializedName("options")
    OptionsProperties options;

    @SerializedName("renderLayer")
    String renderLayer;

    @SerializedName("randomTextures")
    List<RandomTextureVariant> randomTextures;

    @SerializedName("states")
    List<StateVariant> states;

    @SerializedName("overlayTextures")
    List<String> overlayTextures;

    @SerializedName("colorMult")
    String colorMult;

    /**
     * Array of Polytone colormap ids for multi-colormap tinting (e.g., ["westerosblocks:grass", "westerosblocks:birch"])
     */
    @SerializedName("colorMults")
    private List<String> colorMults;

    /**
     * Map color used by paper maps and minimap mods (Xaero, Dynmap). Name of a constant from
     * {@link net.minecraft.block.MapColor} (e.g. "STONE_GRAY", "OAK_TAN"). Optional — if omitted,
     * a sensible color is derived from {@link #soundGroup}.
     */
    @SerializedName("mapColor")
    String mapColor;

    /**
     * Custom texture path for item form (overrides default block texture)
     */
    @SerializedName("itemTexture")
    private String itemTexture;

    /**
     * Use custom item texture from item/ directory instead of block texture
     */
    @SerializedName("customItemTexture")
    private Boolean customItemTexture;

    /**
     * Which texture index to use for item rendering (when block has multiple textures)
     */
    @SerializedName("itemTextureIndex")
    private Integer itemTextureIndex;

    /**
     * Tooltip text lines shown when hovering over the block in inventory
     */
    @SerializedName("tooltips")
    private List<TooltipEntry> tooltips;

    /**
     * Light level emitted by block (0-15)
     */
    @SerializedName("luminance")
    Integer luminance;

    @SerializedName("harvestLevel")
    List<HarvestLevel> harvestLevel;

    /**
     * Block requires correct tool to harvest (drops nothing without correct tool)
     */
    @SerializedName("requiresTool")
    private Boolean requiresTool;

    /**
     * How much light the block blocks (0 = transparent, 15 = fully opaque)
     */
    @SerializedName("lightOpacity")
    Integer lightOpacity;

    /**
     * Array of collision boxes for complex collision shapes
     */
    @SerializedName("collisionBoxes")
    private List<BoundingBox> collisionBoxes;

    /**
     * Block is transparent/non-opaque (lets light through)
     */
    @SerializedName("nonOpaque")
    Boolean nonOpaque;

    /**
     * False turns ambient occlusion off, as in 1.18.2: the block doesn't occlude or block
     * vision, and untinted slab and stair models render without smooth-lighting shade.
     */
    @SerializedName("ambientOcclusion")
    Boolean ambientOcclusion;

    /**
     * Block has no collision box (can walk through)
     */
    @SerializedName("noCollision")
    private Boolean noCollision;

    /**
     * Uses custom model files instead of generated ones
     */
    @SerializedName("isCustomModel")
    Boolean isCustomModel;

    /**
     * Block uses tinted rendering (grass-like color variation)
     */
    @SerializedName("isTinted")
    private Boolean isTinted;

    /**
     * Block uses alpha/translucent rendering
     */
    @SerializedName("alphaRender")
    Boolean alphaRender;

    /**
     * Legacy model for pane blocks
     */
    @SerializedName("isLegacyModel")
    private String isLegacyModel;

    /**
     * Stack elements for cuboid-nsew-stack blocks
     */
    @SerializedName("stack")
    private List<StackElement> stack;

    /**
     * Bounding box for cuboid blocks
     */
    @SerializedName("boundingBox")
    BoundingBox boundingBox;

    @SerializedName("cuboids")
    List<CuboidElement> cuboids;

    /**
     * Wood type for wooden blocks (e.g., "oak", "spruce", "birch")
     */
    @SerializedName("woodType")
    private String woodType;

    /** Set by {@link BlockDefinitionResolver}; a resolved block never changes again. */
    transient boolean resolved = false;

    /**
     * State IDs, in order, for blocks with more than one state; null otherwise.
     * The first ID is the default state.
     */
    transient List<String> stateIds = null;

    /** Freezes the lists only this class can reach; see {@link BlockDefinitionResolver}. */
    void freezeOwnLists() {
        colorMults = colorMults == null ? null : Collections.unmodifiableList(colorMults);
        tooltips = tooltips == null ? null : Collections.unmodifiableList(tooltips);
        collisionBoxes = collisionBoxes == null ? null : Collections.unmodifiableList(collisionBoxes);
        stack = stack == null ? null : Collections.unmodifiableList(stack);
    }

    public boolean isResolved() {
        return resolved;
    }

    /**
     * Builds and returns the ModProperties.StateProperty for this block definition.
     * This method is used by block factories to obtain the state property during block creation.
     *
     * @return ModProperties.StateProperty if block has multiple states, null otherwise
     */
    public ModProperties.StateProperty buildStateProperty() {
        if (stateIds == null) {
            return null;
        }

        return new ModProperties.StateProperty(stateIds);
    }

    public String getBlockName() {
        return blockName;
    }

    public String getBlockType() {
        return blockType;
    }

    public String getSoundGroup() {
        return soundGroup;
    }

    public float getResistance() {
        return resistance;
    }

    public boolean isLegacyModel() {
        return options != null && Boolean.TRUE.equals(options.getLegacyModel());
    }

    public String getLegacyModel() {
        return isLegacyModel;
    }

    public float getHardness() {
        return hardness;
    }

    public Float getStrength() {
        return strength;
    }

    public boolean hasStrength() {
        return strength != null;
    }

    public String getCreativeTab() {
        return creativeTab;
    }

    public List<String> getCustomTags() {
        return customTags;
    }

    public boolean toggleOnUse() {
        return options != null && Boolean.TRUE.equals(options.getToggleOnUse());
    }

    public String getLabel() {
        return label;
    }

    public List<String> getTextures() {
        return textures;
    }

    public OptionsProperties getOptions() {
        return options;
    }

    public List<HarvestLevel> getHarvestLevel() {
        return harvestLevel;
    }

    public boolean isRequiresTool() {
        return Boolean.TRUE.equals(requiresTool);
    }

    public Integer getLightOpacity() {
        return lightOpacity;
    }

    public List<BoundingBox> getCollisionBoxes() {
        return collisionBoxes;
    }

    public String getRenderLayer() {
        return renderLayer;
    }

    public boolean hasRenderLayer() {
        return renderLayer != null && !renderLayer.isEmpty();
    }

    public boolean isNonOpaque() {
        return Boolean.TRUE.equals(nonOpaque);
    }

    public boolean hasAmbientOcclusion() {
        return !Boolean.FALSE.equals(ambientOcclusion);
    }

    public boolean isLayerSensitive() {
        return options != null && Boolean.TRUE.equals(options.getLayerSensitive());
    }

    public boolean isTrapdoorLike() {
        return options != null && Boolean.TRUE.equals(options.getTrapdoor());
    }

    public boolean isSoftLayer() {
        return options != null && Boolean.TRUE.equals(options.getSoftLayer());
    }

    public boolean hasNoCollision() {
        return Boolean.TRUE.equals(noCollision);
    }

    public List<RandomTextureVariant> getRandomTextures() {
        return randomTextures;
    }

    public boolean hasRandomTextures() {
        return randomTextures != null && !randomTextures.isEmpty();
    }

    public List<StateVariant> getStates() {
        return states;
    }

    public boolean hasStates() {
        return states != null && !states.isEmpty();
    }

    public int getStateCount() {
        if (hasStates()) {
            return states.size();
        }
        return 0;
    }

    public List<String> getOverlayTextures() {
        return overlayTextures;
    }

    public boolean hasOverlayTextures() {
        return overlayTextures != null && !overlayTextures.isEmpty();
    }

    public boolean isLocked() {
        return options != null && Boolean.TRUE.equals(options.getLocked());
    }

    public boolean isAllowUnsupported() {
        return options != null && Boolean.TRUE.equals(options.getAllowUnsupported());
    }

    public boolean isMountedSlabDefaultTop() {
        return options != null && "top".equalsIgnoreCase(options.getMountedSlabDefault());
    }

    public boolean isAllowHalfBreak() {
        return options != null && Boolean.TRUE.equals(options.getAllowHalfBreak());
    }

    public String getColorMult() {
        return colorMult;
    }

    public boolean hasColorMult() {
        return colorMult != null && !colorMult.isEmpty();
    }

    public List<String> getColorMults() {
        return colorMults;
    }

    public boolean hasColorMults() {
        return colorMults != null && !colorMults.isEmpty();
    }

    public String getItemTexture() {
        return itemTexture;
    }

    public boolean hasItemTexture() {
        return itemTexture != null && !itemTexture.isEmpty();
    }

    public boolean hasCustomItemTexture() {
        return Boolean.TRUE.equals(customItemTexture);
    }

    public Integer getItemTextureIndex() {
        return itemTextureIndex;
    }

    public boolean hasItemTextureIndex() {
        return itemTextureIndex != null;
    }

    public List<TooltipEntry> getTooltips() {
        return tooltips;
    }

    public boolean hasTooltips() {
        return tooltips != null && !tooltips.isEmpty();
    }

    public int getLuminance() {
        return luminance != null ? luminance : 0;
    }

    public boolean hasPerStateLuminance() {
        if (states == null) return false;
        for (StateVariant sv : states) {
            if (sv.luminance != null) return true;
        }
        return false;
    }

    public boolean hasCustomModel() {
        return Boolean.TRUE.equals(isCustomModel);
    }

    public boolean isTinted() {
        return Boolean.TRUE.equals(isTinted) || hasColorMult() || hasColorMults();
    }

    public boolean hasOverlay() {
        return options != null && Boolean.TRUE.equals(options.getOverlay());
    }

    public boolean hasBetterFoliage() {
        return options != null && Boolean.TRUE.equals(options.getBetterFoliage());
    }

    public boolean hasRotateRandom() {
        return options != null && Boolean.TRUE.equals(options.getRotateRandom());
    }

    public boolean isNoDecay() {
        return options != null && Boolean.TRUE.equals(options.getNoDecay());
    }

    public boolean isAlphaRender() {
        return Boolean.TRUE.equals(alphaRender);
    }

    public boolean isNoParticle() {
        return options != null && Boolean.TRUE.equals(options.getNoParticle());
    }

    public String getBedType() {
        return options != null ? options.getBedType() : null;
    }

    public boolean hasBedType() {
        return options != null && options.getBedType() != null && !options.getBedType().isEmpty();
    }

    public boolean isAlwaysOn() {
        return options != null && Boolean.TRUE.equals(options.getAlwaysOn());
    }

    public boolean hasDown() {
        return options != null && Boolean.TRUE.equals(options.getHasDown());
    }

    public boolean hasClimb() {
        return options != null && Boolean.TRUE.equals(options.getHasClimb());
    }

    public boolean isSymmetrical() {
        return options != null && Boolean.TRUE.equals(options.getSymmetrical());
    }

    public String getWallSize() {
        if (options != null && options.getWallSize() != null) {
            return options.getWallSize();
        }
        return "normal";
    }

    public String getWallModel() {
        if (options != null && options.getWallModel() != null) {
            return options.getWallModel();
        }
        return "normal";
    }

    public boolean isConnectState() {
        return options != null && Boolean.TRUE.equals(options.getConnectstate());
    }

    public boolean isUnconnect() {
        return options != null && options.getUnconnect() != null;
    }

    public boolean getUnconnectDefault() {
        return options != null && Boolean.TRUE.equals(options.getUnconnect());
    }

    public List<StackElement> getStack() {
        return stack;
    }

    public boolean hasStackElements() {
        return stack != null && !stack.isEmpty();
    }

    public BoundingBox getBoundingBox() {
        return boundingBox;
    }

    public boolean hasBoundingBox() {
        return boundingBox != null;
    }

    public List<CuboidElement> getCuboids() {
        return cuboids;
    }

    public String getWoodType() {
        // Use dedicated woodType field if present
        if (woodType != null && !woodType.isEmpty()) {
            return woodType;
        }
        // Default to oak
        return "oak";
    }

    public boolean isNoClimb() {
        return options != null && Boolean.TRUE.equals(options.getNoClimb());
    }

    public boolean canGrowDownward() {
        return hasDown();
    }

    public boolean isNoInWeb() {
        return options != null && Boolean.TRUE.equals(options.getNoInWeb());
    }

    public boolean hasHangingLayer() {
        return options != null && Boolean.TRUE.equals(options.getHangingLayer());
    }

    public boolean isBarsModel() {
        return options != null && Boolean.TRUE.equals(options.getBarsModel());
    }

    /**
     * Returns textures as a String array for easy processing.
     *
     * @return Array of texture paths, or empty array if no textures defined
     */
    public String[] getTexturesAsArray() {
        if (textures == null || textures.isEmpty()) {
            return new String[0];
        }
        return textures.toArray(new String[0]);
    }

    /**
     * Returns the number of textures defined.
     *
     * @return Number of textures in the textures list
     */
    public int getTextureCount() {
        return textures != null ? textures.size() : 0;
    }

    public String getMapColor() {
        return mapColor;
    }

    public boolean hasMapColor() {
        return mapColor != null && !mapColor.isEmpty();
    }

    @Override
    public String toString() {
        return String.format("BlockDefinition{blockName='%s', blockType='%s', label='%s'}",
                blockName, blockType, label);
    }
}