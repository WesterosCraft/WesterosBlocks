package com.westerosblocks.data;

import com.google.gson.annotations.SerializedName;

/**
 * Represents a single tooltip entry with text and optional formatting.
 * Used in block definitions to provide per-line tooltip formatting.
 */
public class TooltipEntry {
    @SerializedName("text")
    private String text;

    @SerializedName("format")
    private String format;  // Optional, defaults to "GRAY"

    public TooltipEntry() {
    }

    public TooltipEntry(String text, String format) {
        this.text = text;
        this.format = format;
    }

    public String getText() {
        return text;
    }

    public String getFormat() {
        return format != null ? format : "GRAY";
    }
}
