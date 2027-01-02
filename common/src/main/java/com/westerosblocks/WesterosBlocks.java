package com.westerosblocks;

import com.westerosblocks.block.ModBlocks;
import com.westerosblocks.platform.Platform;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shared entry point. Each loader calls {@link #init()} once, at the time its registries are open. */
public final class WesterosBlocks {
    public static final String MOD_ID = "westerosblocks";
    public static final Logger LOG = LoggerFactory.getLogger("WesterosBlocks");

    private WesterosBlocks() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void init() {
        ModBlocks.register();
        LOG.info("WesterosBlocks loaded on {}", Platform.INSTANCE.name());
    }
}
