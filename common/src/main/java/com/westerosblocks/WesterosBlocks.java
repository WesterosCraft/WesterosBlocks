package com.westerosblocks;

import com.westerosblocks.block.ModBlocks;
import com.westerosblocks.contract.WorldContract;
import com.westerosblocks.definition.Definitions;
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

    private static Definitions definitions;
    private static WorldContract contract;

    /** Every block definition. Available once {@link #init()} has run. */
    public static Definitions definitions() {
        return definitions;
    }

    /** The ids and states saved worlds depend on. Available once {@link #init()} has run. */
    public static WorldContract contract() {
        return contract;
    }

    public static void init() {
        definitions = Definitions.load();
        contract = WorldContract.load();
        ModBlocks.register();
        LOG.info("WesterosBlocks loaded on {}: {} block definitions, {} blocks in the world contract",
                Platform.INSTANCE.name(), definitions.size(), contract.blocks().size());
    }
}
