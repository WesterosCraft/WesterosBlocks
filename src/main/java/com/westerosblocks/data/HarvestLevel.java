package com.westerosblocks.data;

import com.google.gson.annotations.SerializedName;

/**
 * One {@code harvestLevel} entry (tool and level) from definitions/WesterosBlocks.json.
 */
public class HarvestLevel {
    @SerializedName("tool")
    private String tool;

    @SerializedName("level")
    private int level;

    public String getTool() {
        return tool;
    }

    public int getLevel() {
        return level;
    }
}
