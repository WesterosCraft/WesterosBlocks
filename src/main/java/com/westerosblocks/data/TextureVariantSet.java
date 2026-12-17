package com.westerosblocks.data;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Universal container for texture variants with weight and optional overlays.
 * Supports both List-based (from JSON) and array-based (exporter) workflows.
 *
 */
public class TextureVariantSet {
    public final List<String> textures;
    public final List<String> overlayTextures;
    public final int weight;

    /**
     * Primary constructor with full overlay support.
     *
     * @param textures        List of texture paths
     * @param weight          Variant weight for random selection (minimum 1)
     * @param overlayTextures Optional overlay texture paths
     */
    public TextureVariantSet(List<String> textures, int weight, List<String> overlayTextures) {
        this.textures = textures != null ? textures : new ArrayList<>();
        this.weight = Math.max(1, weight);
        this.overlayTextures = overlayTextures != null ? overlayTextures : new ArrayList<>();
    }

    /**
     * Constructor without overlays (for backward compatibility).
     */
    public TextureVariantSet(List<String> textures, int weight) {
        this(textures, weight, null);
    }

    /**
     * Array-based constructor with overlays (for exporter use).
     */
    public TextureVariantSet(String[] textures, int weight, String[] overlayTextures) {
        this(
                textures != null ? Arrays.asList(textures) : new ArrayList<>(),
                weight,
                overlayTextures != null ? Arrays.asList(overlayTextures) : null
        );
    }

    /**
     * Array-based constructor without overlays (for exporter use).
     */
    public TextureVariantSet(String[] textures, int weight) {
        this(textures, weight, (String[]) null);
    }

    /**
     * Single texture constructor (for simple cases like ladders).
     */
    public TextureVariantSet(String texture, int weight) {
        this(
                texture != null ? Collections.singletonList(texture) : new ArrayList<>(),
                weight,
                null
        );
    }

    /**
     * Checks if this variant has overlay textures.
     */
    public boolean hasOverlay() {
        return overlayTextures != null && !overlayTextures.isEmpty();
    }

    /**
     * Returns textures as array for exporter processing.
     */
    public String[] getTexturesAsArray() {
        return textures.toArray(new String[0]);
    }

    /**
     * Returns overlay textures as array for exporter processing.
     */
    public String[] getOverlayTexturesAsArray() {
        return overlayTextures != null ? overlayTextures.toArray(new String[0]) : new String[0];
    }

    /**
     * Gets the first texture with safe fallback.
     */
    public String getFirstTexture() {
        return textures.isEmpty() ? "missingno" : textures.get(0);
    }
}
