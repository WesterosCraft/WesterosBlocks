package com.westerosblocks.definition;

/** A line shown under the item's name. {@code format} is a chat colour name. */
public record Tooltip(String text, String format) {
    public static final String DEFAULT_FORMAT = "GRAY";
}
