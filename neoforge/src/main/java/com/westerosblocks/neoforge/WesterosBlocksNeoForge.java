package com.westerosblocks.neoforge;

import com.westerosblocks.WesterosBlocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod(WesterosBlocks.MOD_ID)
public final class WesterosBlocksNeoForge {
    public WesterosBlocksNeoForge(IEventBus modBus) {
        WesterosBlocks.init();
        NeoForgePlatform.BLOCKS.register(modBus);
        NeoForgePlatform.ITEMS.register(modBus);
        NeoForgePlatform.BLOCK_ENTITIES.register(modBus);
        NeoForgePlatform.ENTITIES.register(modBus);
        modBus.addListener(NeoForgePlatform::fillTab);
        if (!FMLEnvironment.isProduction()) {
            NeoForgeGameTests.register(modBus);
        }
        NeoForgePlatform.TABS.register(modBus);
        modBus.addListener(FMLCommonSetupEvent.class, event -> WesterosBlocks.afterRegistration());
    }
}
