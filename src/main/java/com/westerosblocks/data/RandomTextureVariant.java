package com.westerosblocks.data;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * One weighted texture set from a block's or state's {@code randomTextures} list in definitions/WesterosBlocks.json.
 */
public class RandomTextureVariant {
    @SerializedName("textures")
    List<String> textures;

    @SerializedName("weight")
    Integer weight;

    public List<String> getTextures() {
        return textures;
    }

    public int getWeight() {
        return weight != null ? weight : 1;
    }

    public int getTextureCount() {
        return (textures != null) ? textures.size() : 0;
    }

    public String getTextureByIndex(int index) {
        if (textures == null || textures.isEmpty()) {
            return null;
        }
        if (index >= textures.size()) {
            index = textures.size() - 1;
        }
        return textures.get(index);
    }
}
