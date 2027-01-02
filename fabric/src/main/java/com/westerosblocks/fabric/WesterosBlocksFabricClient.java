package com.westerosblocks.fabric;

import com.westerosblocks.client.ModRenderers;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public final class WesterosBlocksFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModRenderers.entities(EntityRendererRegistry::register);
    }
}
