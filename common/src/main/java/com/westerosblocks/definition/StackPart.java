package com.westerosblocks.definition;

import java.util.List;

/** One half of a two-block-tall block: its textures and its box. */
public record StackPart(List<String> textures, Box boundingBox) {
}
