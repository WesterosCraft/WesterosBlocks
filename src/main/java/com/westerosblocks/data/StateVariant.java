package com.westerosblocks.data;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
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


    public void doInit() {
        // Normalize textures to randomTextures format
        if ((randomTextures == null || randomTextures.isEmpty()) &&
                textures != null && !textures.isEmpty()) {
            randomTextures = new ArrayList<>();
            RandomTextureVariant rtv = new RandomTextureVariant();
            rtv.textures = new ArrayList<>(textures);
            rtv.weight = 1;
            randomTextures.add(rtv);
        }

        // Compute bounding box from cuboids if needed
        if (cuboids != null && !cuboids.isEmpty() && boundingBox == null) {
            computeBoundingBoxFromCuboids();
        }

        // Create trivial cuboid from bounding box if needed
        if (boundingBox != null && (cuboids == null || cuboids.isEmpty())) {
            createCuboidFromBoundingBox();
        }
    }

    /**
     * Computes bounding box from cuboid list.
     */
    private void computeBoundingBoxFromCuboids() {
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

        boundingBox = new BoundingBox();
        boundingBox.xMin = minX;
        boundingBox.xMax = maxX;
        boundingBox.yMin = minY;
        boundingBox.yMax = maxY;
        boundingBox.zMin = minZ;
        boundingBox.zMax = maxZ;
    }

    /**
     * Creates a single cuboid from bounding box.
     */
    void createCuboidFromBoundingBox() {
        CuboidElement c = new CuboidElement();
        c.xMin = boundingBox.xMin;
        c.xMax = boundingBox.xMax;
        c.yMin = boundingBox.yMin;
        c.yMax = boundingBox.yMax;
        c.zMin = boundingBox.zMin;
        c.zMax = boundingBox.zMax;
        cuboids = List.of(c);
    }
}
