package com.westerosblocks.data;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * One element of a {@code cuboid-nsew-stack} block's {@code stack} list.
 */
public class StackElement {
    @SerializedName("textures")
    private List<String> textures;

    @SerializedName("boundingBox")
    private BoundingBox boundingBox;

    public List<String> getTextures() {
        return textures;
    }

    public BoundingBox getBoundingBox() {
        return boundingBox;
    }

    public boolean hasBoundingBox() {
        return boundingBox != null;
    }

}
