package com.westerosblocks.neoforge;

import com.westerosblocks.WesterosBlocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(WesterosBlocks.MOD_ID)
public final class WesterosBlocksNeoForge {
    public WesterosBlocksNeoForge(IEventBus modBus) {
        WesterosBlocks.init();
        NeoForgePlatform.BLOCKS.register(modBus);
        NeoForgePlatform.ITEMS.register(modBus);
    }
}
