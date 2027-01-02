package com.westerosblocks.fabric;

import com.westerosblocks.client.ModRenderers;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public final class WesterosBlocksFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModRenderers.entities(EntityRendererRegistry::register);
        ModRenderers.blockEntities(BlockEntityRenderers::register);
        ModRenderers.items();
    }
}
