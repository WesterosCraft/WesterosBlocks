package com.westerosblocks.definition;

import java.util.List;

/** One of the texture lists a block picks between at random, with its weight. */
public record TextureSet(List<String> textures, Integer weight) {

    public static TextureSet single(List<String> textures) {
        return new TextureSet(List.copyOf(textures), 1);
    }
}
