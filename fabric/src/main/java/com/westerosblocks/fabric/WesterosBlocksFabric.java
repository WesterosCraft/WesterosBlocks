package com.westerosblocks.fabric;

import com.westerosblocks.WesterosBlocks;
import net.fabricmc.api.ModInitializer;

public final class WesterosBlocksFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        WesterosBlocks.init();
        WesterosBlocks.afterRegistration();
    }
}
