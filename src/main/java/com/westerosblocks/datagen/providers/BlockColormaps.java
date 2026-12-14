package com.westerosblocks.datagen.providers;

import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.WesterosCreativeModeTabs;
import com.westerosblocks.data.BlockDefinition;
import com.westerosblocks.data.BlockDefinitionRegistry;
import com.westerosblocks.data.ColorMapDefinition;
import com.westerosblocks.data.ColorMapEntry;

import java.util.ArrayList;
import java.util.List;

/**
 * Which colormap tints which block, read from each definition's
 * {@code colorMult}/{@code colorMults} and from {@code color_maps.json}.
 * Shared by the Polytone and Dynmap providers so both tint the same blocks.
 */
final class BlockColormaps {
    private BlockColormaps() {
    }

    /**
     * One tinted block.
     *
     * @param blockId      full block id, e.g. {@code westerosblocks:stone_brick} or {@code minecraft:stone}
     * @param colormapIds  colormap ids without namespace, in tint index order
     *                     ({@code colormapIds[0]} tints {@code tintindex} 0)
     * @param indexed      true when the block uses {@code colorMults}: each entry tints only its own
     *                     tint index. False means the single colormap tints every tint index.
     */
    record Entry(String blockId, List<String> colormapIds, boolean indexed) {
    }

    /**
     * Collects every tinted block. Skips test blocks and {@code color_maps.json} entries whose
     * colorMult is a hex colour. Returns an empty list if the registry is not initialized.
     */
    static List<Entry> collect() {
        List<Entry> entries = new ArrayList<>();
        BlockDefinitionRegistry registry = BlockDefinitionRegistry.getInstance();
        if (!registry.isInitialized()) {
            return entries;
        }

        for (BlockDefinition definition : registry.getAllDefinitions()) {
            // Skip test blocks (blocks in westeros_test_tab)
            if (WesterosCreativeModeTabs.isTestBlock(definition)) {
                continue;
            }
            String blockId = WesterosBlocks.MOD_ID + ":" + definition.getBlockName();
            if (definition.hasColorMults()) {
                List<String> ids = definition.getColorMults().stream()
                        .map(BlockColormaps::colormapId)
                        .toList();
                entries.add(new Entry(blockId, ids, true));
            } else if (definition.hasColorMult()) {
                entries.add(new Entry(blockId, List.of(colormapId(definition.getColorMult())), false));
            }
        }

        // Vanilla and other blocks from color_maps.json
        ColorMapDefinition colorMaps = registry.getColorMaps();
        if (colorMaps != null && colorMaps.hasColorMaps()) {
            for (ColorMapEntry entry : colorMaps.getColorMaps()) {
                if (!entry.hasColorMult() || !entry.hasBlockNames()) {
                    continue;
                }
                String colorMult = entry.getColorMult();
                // Hex colors (e.g. "#FFFFFF") don't reference colormap textures
                if (colorMult.startsWith("#")) {
                    WesterosBlocks.LOGGER.debug("Skipping hex color {} for blocks: {}", colorMult, entry.getBlockNames());
                    continue;
                }
                String id = colormapId(colorMult);
                for (String blockId : entry.getBlockNames()) {
                    entries.add(new Entry(blockId, List.of(id), false));
                }
            }
        }
        return entries;
    }

    /**
     * Extracts the colormap identifier from a colorMult value.
     * E.g., "westerosblocks:sand" -> "sand", the older "textures/colormap/sand" -> "sand",
     * "birch" -> "birch". Colormaps live in assets/westerosblocks/polytone/colormaps/.
     */
    static String colormapId(String colorMult) {
        String id = colorMult.substring(colorMult.indexOf(':') + 1);
        return id.substring(id.lastIndexOf('/') + 1);
    }
}
