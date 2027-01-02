package com.westerosblocks.definition;

import java.util.List;

/**
 * One value of a block's {@code state} property: its own textures, light and shape.
 * After loading, every list is filled in from the block where the state left it out,
 * and read-only.
 */
public final class StateDefinition {
    String stateID;
    List<String> textures;
    List<TextureSet> randomTextures;
    List<String> overlayTextures;
    Integer luminance;
    String colorMult;
    Box boundingBox;
    List<Cuboid> cuboids;
    Integer rotYOffset;
    Boolean isCustomModel;

    StateDefinition() {
    }

    public String id() { return stateID; }
    public List<String> textures() { return textures; }
    public List<TextureSet> randomTextures() { return randomTextures; }
    public List<String> overlayTextures() { return overlayTextures; }
    public boolean hasOverlayTextures() { return overlayTextures != null && !overlayTextures.isEmpty(); }
    public Integer luminance() { return luminance; }
    public String colorMult() { return colorMult; }
    public Box boundingBox() { return boundingBox; }
    public List<Cuboid> cuboids() { return cuboids; }
    public int rotYOffset() { return rotYOffset != null ? rotYOffset : 0; }
    /** Null when the state names no turn; a model then gets no rotation entry at all. */
    public Integer rotYOffsetOrNull() { return rotYOffset; }
    public boolean customModel() { return Boolean.TRUE.equals(isCustomModel); }
}
