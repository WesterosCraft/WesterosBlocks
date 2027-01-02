package com.westerosblocks.client;

import com.westerosblocks.WesterosBlocks;
import mod.azure.azurelib.render.item.AzItemRenderer;
import mod.azure.azurelib.render.item.AzItemRendererConfig;

/** Draws a shield item with AzureLib from {@code geo/item/<name>.geo.json} and {@code textures/item/<name>.png}. */
public class ShieldRenderer extends AzItemRenderer {
    public ShieldRenderer(String name) {
        super(AzItemRendererConfig.builder(WesterosBlocks.id("geo/item/" + name + ".geo.json"),
                WesterosBlocks.id("textures/item/" + name + ".png")).useNewOffset(true).build());
    }
}
