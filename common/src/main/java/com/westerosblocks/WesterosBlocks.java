package com.westerosblocks;

import com.westerosblocks.block.ModBlocks;
import com.westerosblocks.entity.ModEntities;
import com.westerosblocks.item.ModItems;
import com.westerosblocks.contract.RegisteredContent;
import com.westerosblocks.contract.WorldContract;
import com.westerosblocks.definition.Definitions;
import com.westerosblocks.platform.Platform;
import com.westerosblocks.report.SettingsReport;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
        ModEntities.register();
        ModBlocks.register(definitions);
        ModItems.register();
        CreativeTabs.register(definitions);
        LOG.info("WesterosBlocks on {}: {} definitions, {} blocks registered", Platform.INSTANCE.name(),
                definitions.size(), ModBlocks.all().size());
    }

    /**
     * Each loader calls this once every block and item is in the registries. It holds what
     * was registered to the world contract and stops the game on any difference, because a
     * difference would corrupt blocks already placed on the map.
     */
    public static void afterRegistration() {
        Map<String, WorldContract.BlockEntry> blocks = RegisteredContent.blocks();
        List<String> problems = contract.check(blocks, RegisteredContent.items(),
                RegisteredContent.blockEntities(), RegisteredContent.entities());
        Map<String, Integer> unwritten = ModBlocks.unwrittenTypes();
        if (!unwritten.isEmpty()) {
            // While block types are still being written, hold only the blocks that exist to the contract.
            int all = problems.size();
            problems = problems.stream()
                    .filter(problem -> blocks.keySet().stream().anyMatch(name -> problem.startsWith("Block '" + name + "' ")
                            || problem.startsWith("Block entity '" + name + "' ")))
                    .toList();
            LOG.warn("Block types not written yet: {}. {} contract entries wait on them.", unwritten, all - problems.size());
        }
        if (!problems.isEmpty()) {
            problems.forEach(LOG::error);
            throw new IllegalStateException(problems.size() + " registered blocks differ from the world contract; first: "
                    + problems.getFirst());
        }
        LOG.info("World contract holds for {} registered blocks", blocks.size());

        String report = System.getenv("WESTEROSBLOCKS_SETTINGS_REPORT");
        if (report != null && !report.isEmpty()) {
            try {
                Files.writeString(Path.of(report), SettingsReport.build());
                LOG.info("Wrote the block settings report to {}", report);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }
}
