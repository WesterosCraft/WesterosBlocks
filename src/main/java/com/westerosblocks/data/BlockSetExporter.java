package com.westerosblocks.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.WesterosCreativeModeTabs;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Exports block set information to blocksets.json for external tools.
 * Matches the format from the 1.18.2 WesterosBlocksCompatibility.dumpBlockSets().
 */
public class BlockSetExporter {

    private static final String BLOCKSET_FILENAME = "blocksets.json";

    private static class BlockSetFileDef {
        public String id = "";
        public String variant = "";

        BlockSetFileDef() {}

        BlockSetFileDef(String id, String variant) {
            this.id = id;
            this.variant = variant;
        }
    }

    private static class BlockSetFileSetDef {
        public String id = "";
        public String altname = "";
        public List<BlockSetFileDef> blocks = new ArrayList<>();
    }

    private static class BlockSetFile {
        public List<BlockSetFileSetDef> blocksets = new ArrayList<>();
    }

    /**
     * Sets made of blocks that are defined one by one instead of as a block set. They exist only in
     * this export, so the blocks themselves do not change.
     *
     * <p>The grass slab and stairs go with two full blocks, and WesterosTools allows one block per
     * shape in a set, so each full block has its own set. When a block is in several sets, picking it
     * selects the last one: keep classic_grass_block last, because the slab and stairs use its texture.
     */
    private static List<BlockSetFileSetDef> looseBlockSets() {
        return List.of(
                grassSet("minecraft:grass_block", "grass_block"),
                grassSet(WesterosBlocks.MOD_ID + ":classic_grass_block", "classic_grass_block"));
    }

    private static BlockSetFileSetDef grassSet(String fullBlockId, String altname) {
        BlockSetFileSetDef set = new BlockSetFileSetDef();
        set.id = fullBlockId;
        set.altname = altname;
        set.blocks.add(new BlockSetFileDef(fullBlockId, "solid"));
        set.blocks.add(new BlockSetFileDef(WesterosBlocks.MOD_ID + ":grass_stairs", "stairs"));
        set.blocks.add(new BlockSetFileDef(WesterosBlocks.MOD_ID + ":grass_slab", "slab"));
        return set;
    }

    public static void export() {
        File configDir = FabricLoader.getInstance().getConfigDir().toFile();
        File outputFile = new File(configDir, BLOCKSET_FILENAME);

        WesterosBlocks.LOGGER.info("Exporting block sets to: {}", outputFile.getAbsolutePath());

        List<BlockSetDefinition> blockSets = BlockDefinitionRegistry.getInstance().getBlockSetDefinitions();

        // Test blocks are only registered in development (see ModBlocks), so leave them out otherwise.
        boolean isDevelopment = FabricLoader.getInstance().isDevelopmentEnvironment();

        BlockSetFile bsf = new BlockSetFile();
        for (BlockSetDefinition blockSet : blockSets) {
            if (!isDevelopment && WesterosCreativeModeTabs.TEST_TAB_NAME.equals(blockSet.getCreativeTab())) {
                continue;
            }

            BlockSetFileSetDef bsfSet = new BlockSetFileSetDef();
            bsfSet.id = WesterosBlocks.MOD_ID + ":" + blockSet.getBaseBlockName();
            if (blockSet.getBaseLabel() != null) {
                bsfSet.altname = blockSet.getBaseLabel().replaceAll(" ", "_").toLowerCase();
            }

            List<String> enabledVariants = blockSet.hasVariants()
                    ? blockSet.getVariants()
                    : BlockSetExpander.DEFAULT_VARIANTS;

            // Emit in the fixed SUPPORTED_VARIANTS order (matches 1.18.2 dumpBlockSets
            // and BlockSetExpander.expand), not the order variants are listed in the JSON.
            for (String variant : BlockSetExpander.SUPPORTED_VARIANTS) {
                if (!enabledVariants.contains(variant)) continue;

                BlockSetFileDef bsfDef = new BlockSetFileDef();
                Map<String, String> altNames = blockSet.getAltNames();
                if (altNames != null && altNames.containsKey(variant)) {
                    bsfDef.id = WesterosBlocks.MOD_ID + ":" + altNames.get(variant);
                } else {
                    String suffix = variant.equals("solid") ? "" : "_" + variant;
                    bsfDef.id = WesterosBlocks.MOD_ID + ":" + blockSet.getBaseBlockName() + suffix;
                }
                bsfDef.variant = variant;
                bsfSet.blocks.add(bsfDef);
            }

            bsf.blocksets.add(bsfSet);
        }
        bsf.blocksets.addAll(looseBlockSets());

        try (FileWriter writer = new FileWriter(outputFile)) {
            Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
            gson.toJson(bsf, writer);
            WesterosBlocks.LOGGER.info("Successfully exported {} block sets to {}", bsf.blocksets.size(), BLOCKSET_FILENAME);
        } catch (IOException e) {
            WesterosBlocks.LOGGER.error("Failed to export " + BLOCKSET_FILENAME, e);
        }
    }
}
