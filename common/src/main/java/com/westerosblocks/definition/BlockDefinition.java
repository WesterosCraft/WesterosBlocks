package com.westerosblocks.definition;

import java.util.List;

/**
 * One block as the mod uses it: an entry of the {@code blocks} section of
 * {@code WesterosBlocks.json}, or one variant of a block set. Field names and their order
 * are the file format; {@link Definitions#toJson} writes them back in this order.
 *
 * <p>Instances come only from {@link DefinitionLoader}, which fills in what the JSON leaves
 * implicit and makes every list read-only.
 */
public final class BlockDefinition {
    String blockName;
    String blockType;
    String soundGroup;
    float resistance;
    float hardness;
    Float strength;
    String creativeTab;
    List<String> customTags;
    String label;
    List<String> textures;
    BlockOptions options;
    String renderLayer;
    List<TextureSet> randomTextures;
    List<StateDefinition> states;
    List<String> overlayTextures;
    String colorMult;
    List<String> colorMults;
    String mapColor;
    String itemTexture;
    Boolean customItemTexture;
    Integer itemTextureIndex;
    List<Tooltip> tooltips;
    Integer luminance;
    List<HarvestLevel> harvestLevel;
    Boolean requiresTool;
    Integer lightOpacity;
    List<Box> collisionBoxes;
    Boolean nonOpaque;
    Boolean ambientOcclusion;
    Boolean noCollision;
    Boolean isCustomModel;
    Boolean isTinted;
    Boolean alphaRender;
    String isLegacyModel;
    List<StackPart> stack;
    Box boundingBox;
    List<Cuboid> cuboids;
    String woodType;

    private static final BlockOptions NO_OPTIONS = new BlockOptions();

    BlockDefinition() {
    }

    private static boolean on(Boolean value) {
        return Boolean.TRUE.equals(value);
    }

    public String name() { return blockName; }
    public String type() { return blockType; }
    public String soundGroup() { return soundGroup; }
    public float resistance() { return resistance; }
    public float hardness() { return hardness; }
    /** Sets hardness and resistance together when present. */
    public Float strength() { return strength; }
    public String creativeTab() { return creativeTab; }
    public List<String> customTags() { return customTags != null ? customTags : List.of(); }
    public String label() { return label; }
    public List<String> textures() { return textures; }
    /** Never {@code null}: a block without an {@code options} object gets empty options. */
    public BlockOptions options() { return options != null ? options : NO_OPTIONS; }
    public String renderLayer() { return renderLayer; }
    public List<TextureSet> randomTextures() { return randomTextures; }
    /** At least one state: a block that lists none has the single state {@code base}. */
    public List<StateDefinition> states() { return states; }
    /** The values of the {@code state} property, or an empty list when the block has one state. */
    public List<String> stateIds() {
        return states.size() > 1 ? states.stream().map(StateDefinition::id).toList() : List.of();
    }
    public List<String> overlayTextures() { return overlayTextures; }
    public boolean hasOverlayTextures() { return overlayTextures != null && !overlayTextures.isEmpty(); }
    public String colorMult() { return colorMult; }
    public List<String> colorMults() { return colorMults != null ? colorMults : List.of(); }
    public String mapColor() { return mapColor; }
    public String itemTexture() { return itemTexture; }
    public boolean customItemTexture() { return on(customItemTexture); }
    public Integer itemTextureIndex() { return itemTextureIndex; }
    public List<Tooltip> tooltips() { return tooltips != null ? tooltips : List.of(); }
    public int luminance() { return luminance != null ? luminance : 0; }
    public List<HarvestLevel> harvestLevel() { return harvestLevel != null ? harvestLevel : List.of(); }
    public boolean requiresTool() { return on(requiresTool); }
    public Integer lightOpacity() { return lightOpacity; }
    public List<Box> collisionBoxes() { return collisionBoxes; }
    public boolean nonOpaque() { return on(nonOpaque); }
    public boolean ambientOcclusion() { return !Boolean.FALSE.equals(ambientOcclusion); }
    public boolean noCollision() { return on(noCollision); }
    public boolean customModel() { return on(isCustomModel); }
    public boolean tinted() {
        return on(isTinted) || (colorMult != null && !colorMult.isEmpty()) || !colorMults().isEmpty();
    }
    public boolean alphaRender() { return on(alphaRender); }
    public String legacyModel() { return isLegacyModel; }
    public List<StackPart> stack() { return stack != null ? stack : List.of(); }
    public Box boundingBox() { return boundingBox; }
    public List<Cuboid> cuboids() { return cuboids; }
    public String woodType() { return woodType; }

    @Override
    public String toString() {
        return "BlockDefinition[" + blockName + ", " + blockType + "]";
    }
}
