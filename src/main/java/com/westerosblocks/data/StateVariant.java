package com.westerosblocks.data;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * One entry of a block's {@code states} list in definitions/WesterosBlocks.json. Each {@code stateID}
 * becomes a value of the block's state property, so never rename or remove one (see AGENTS.md).
 */
public class StateVariant {
    @SerializedName("stateID")
    String stateID;

    @SerializedName("textures")
    List<String> textures;

    @SerializedName("randomTextures")
    List<RandomTextureVariant> randomTextures;

    @SerializedName("overlayTextures")
    List<String> overlayTextures;

    @SerializedName("luminance")
    Integer luminance;

    @SerializedName("colorMult")
    String colorMult;

    @SerializedName("boundingBox")
    BoundingBox boundingBox;

    @SerializedName("cuboids")
    List<CuboidElement> cuboids;

    @SerializedName("rotYOffset")
    Integer rotYOffset;

    @SerializedName("isCustomModel")
    Boolean isCustomModel;

    public String getStateID() {
        return stateID;
    }

    public List<String> getTextures() {
        return textures;
    }

    public List<RandomTextureVariant> getRandomTextures() {
        return randomTextures;
    }

    public boolean hasRandomTextures() {
        return randomTextures != null && !randomTextures.isEmpty();
    }

    public List<String> getOverlayTextures() {
        return overlayTextures;
    }

    public boolean hasOverlayTextures() {
        return overlayTextures != null && !overlayTextures.isEmpty();
    }

    public BoundingBox getBoundingBox() {
        return boundingBox;
    }

    public List<CuboidElement> getCuboids() {
        return cuboids;
    }

    public boolean hasCuboids() {
        return cuboids != null && !cuboids.isEmpty();
    }

    public Integer getLuminance() {
        return luminance;
    }

    public Integer getRotYOffset() {
        return rotYOffset;
    }

    public boolean isCustomModel() {
        return Boolean.TRUE.equals(isCustomModel);
    }

    public int getRandomTextureSetCount() {
        return (randomTextures != null) ? randomTextures.size() : 0;
    }

    public RandomTextureVariant getRandomTextureSet(int index) {
        if (randomTextures == null || index < 0 || index >= randomTextures.size()) {
            return null;
        }
        return randomTextures.get(index);
    }

    @FunctionalInterface
    public interface TextureSetVisitor {
        /**
         * @param setIdx 0-based texture set index
         * @param set    the texture set, or {@code null} for the synthetic
         *               single iteration performed when a custom-model state
         *               has no texture sets defined
         */
        void visit(int setIdx, RandomTextureVariant set);
    }

    /**
     * Iterates every texture set in this state. For custom-model states with
     * no texture sets, performs exactly one iteration with {@code set=null}
     * so callers can still emit a model reference. Non-custom states with no
     * texture sets iterate zero times.
     */
    public void forEachTextureSet(TextureSetVisitor visitor) {
        int count = getRandomTextureSetCount();
        if (count == 0) {
            if (isCustomModel()) {
                visitor.visit(0, null);
            }
            return;
        }
        for (int i = 0; i < count; i++) {
            visitor.visit(i, randomTextures.get(i));
        }
    }

    public String getTextureByIndex(int index) {
        // Try to get from first random texture set
        if (randomTextures != null && !randomTextures.isEmpty()) {
            RandomTextureVariant firstSet = randomTextures.get(0);
            return firstSet.getTextureByIndex(index);
        }
        // Fallback to direct textures list
        if (textures != null && !textures.isEmpty()) {
            if (index >= textures.size()) {
                index = textures.size() - 1;
            }
            return textures.get(index);
        }
        return null;
    }
}
