package com.westerosblocks.neoforge;

import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.client.ModRenderers;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@Mod(value = WesterosBlocks.MOD_ID, dist = Dist.CLIENT)
public final class WesterosBlocksNeoForgeClient {
    public WesterosBlocksNeoForgeClient(IEventBus modBus) {
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class,
                event -> {
                    ModRenderers.entities(event::registerEntityRenderer);
                    ModRenderers.blockEntities(event::registerBlockEntityRenderer);
                    ModRenderers.items();
                });
    }
}
