package com.westerosblocks.block;

import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.WesterosCreativeModeTabs;
import com.westerosblocks.block.custom.*;
import com.westerosblocks.data.BlockDefinition;
import com.westerosblocks.data.BlockDefinitionRegistry;

import net.fabricmc.loader.api.FabricLoader;
import com.westerosblocks.item.custom.HangingPlantItem;
import com.westerosblocks.item.custom.WCBlockItem;
import com.westerosblocks.utils.ModProperties;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public class ModBlocks {
    private static final Map<String, Block> AUTO_REGISTERED_BLOCKS = new HashMap<>();
    /** Ids registered only in a dev environment (test-tab blocks, their companions and items). */
    private static final Set<String> DEV_ONLY_IDS = new TreeSet<>();
    /** True while a test-tab definition is being registered, so its companions count as dev-only too. */
    private static boolean registeringDevOnly = false;

    private static void registerBlocksFromDefinitions() {
        BlockDefinitionRegistry registry = BlockDefinitionRegistry.getInstance();

        if (!registry.isInitialized()) {
            throw new IllegalStateException("BlockDefinitionRegistry is not initialized - cannot register blocks");
        }

        WesterosBlocks.LOGGER.info("Starting automatic block registration from JSON definitions...");
        int registeredCount = 0;
        int skippedTestCount = 0;
        // Every block that cannot be built is collected and reported together after the loop;
        // registration never drops a block silently (a missing block turns placed blocks into air).
        List<String> errors = new ArrayList<>();

        boolean isDevelopment = FabricLoader.getInstance().isDevelopmentEnvironment();

        for (BlockDefinition definition : registry.getAllDefinitions()) {
            // Skip test blocks in production (blocks in westeros_test_tab)
            if (!isDevelopment && WesterosCreativeModeTabs.isTestBlock(definition)) {
                skippedTestCount++;
                WesterosBlocks.LOGGER.debug("Skipped test block (production): {}", definition.getBlockName());
                continue;
            }

            BlockType type = BlockTypes.of(definition);
            if (type == null) {
                errors.add("Block '" + definition.getBlockName() + "' has unknown blockType '"
                        + definition.getBlockType() + "'");
                continue;
            }

            registeringDevOnly = WesterosCreativeModeTabs.isTestBlock(definition);
            try {
                Block block = type.create(definition);
                if (block == null) {
                    errors.add("Block '" + definition.getBlockName() + "' (" + definition.getBlockType()
                            + "): factory returned no block");
                    continue;
                }
                Block registeredBlock = registerBlock(definition.getBlockName(), block);
                AUTO_REGISTERED_BLOCKS.put(definition.getBlockName(), registeredBlock);
                registeredCount++;

                WesterosBlocks.LOGGER.debug("Auto-registered block: {} ({})",
                        definition.getBlockName(), definition.getBlockType());
            } catch (Exception e) {
                WesterosBlocks.LOGGER.error("Failed to register block '{}'", definition.getBlockName(), e);
                errors.add("Block '" + definition.getBlockName() + "' (" + definition.getBlockType()
                        + ") failed to register: " + e);
            } finally {
                registeringDevOnly = false;
            }
        }

        if (!errors.isEmpty()) {
            throw BlockDefinitionRegistry.definitionErrors("WesterosBlocks could not register every block", errors);
        }

        WesterosBlocks.LOGGER.info("Automatic block registration complete: {} registered, {} test blocks skipped",
                registeredCount, skippedTestCount);
    }

    public static Block getAutoRegisteredBlock(String blockName) {
        return AUTO_REGISTERED_BLOCKS.get(blockName);
    }

    public static Map<String, Block> getAllAutoRegisteredBlocks() {
        return new HashMap<>(AUTO_REGISTERED_BLOCKS);
    }

    private static void registerAutoBlocksToCreativeTabs() {
        // No catch here: a failure must stop startup rather than leave blocks out of their tabs.
        BlockDefinitionRegistry registry = BlockDefinitionRegistry.getInstance();

        if (!registry.isInitialized()) {
            throw new IllegalStateException("BlockDefinitionRegistry is not initialized - cannot fill creative tabs");
        }

        // Group blocks by creative tab. LinkedHashMap preserves JSON declaration
        // order so each tab lists blocks in the order their definitions were loaded
        // (file-walk order, then JSON array order within each file) rather than
        // alphabetically by label.
        Map<String, List<Block>> blocksByTab = new LinkedHashMap<>();
        List<String> errors = new ArrayList<>();

        for (BlockDefinition definition : registry.getAllDefinitions()) {
            String creativeTab = definition.getCreativeTab();
            String blockName = definition.getBlockName();

            Block block = AUTO_REGISTERED_BLOCKS.get(blockName);
            if (block == null) {
                continue; // test block skipped in production
            }
            if (creativeTab == null || creativeTab.isEmpty()) {
                errors.add("Block '" + blockName + "' has no creativeTab");
            } else if (!WesterosCreativeModeTabs.hasTab(creativeTab)) {
                errors.add("Block '" + blockName + "' names unknown creativeTab '" + creativeTab + "'");
            } else {
                blocksByTab.computeIfAbsent(creativeTab, k -> new ArrayList<>())
                           .add(block);
            }
        }

        if (!errors.isEmpty()) {
            throw BlockDefinitionRegistry.definitionErrors("WesterosBlocks could not fill its creative tabs", errors);
        }

        int totalRegistered = 0;
        for (Map.Entry<String, List<Block>> entry : blocksByTab.entrySet()) {
            String tabName = entry.getKey();
            List<Block> blocks = entry.getValue();

            if (!blocks.isEmpty()) {
                WesterosCreativeModeTabs.addToTab(tabName, blocks.toArray(new Block[0]));

                totalRegistered += blocks.size();
                WesterosBlocks.LOGGER.info("Added {} blocks to creative tab '{}'", blocks.size(), tabName);
            }
        }

        WesterosBlocks.LOGGER.info("Successfully registered {} auto-blocks to {} creative tabs",
                totalRegistered, blocksByTab.size());
    }

    public static void registerModBlocks() {
        WesterosBlocks.LOGGER.info("Registering Mod Blocks for " + WesterosBlocks.MOD_ID);

        // Build and register all blocks from JSON definitions, then group them into
        // creative tabs. Called explicitly (and in order) from WesterosBlocks.onInitialize()
        // after the BlockDefinitionRegistry has been initialized — no static-init side effects.
        registerBlocksFromDefinitions();
        registerAutoBlocksToCreativeTabs();
    }

    /** True for ids that exist only in a dev environment; production never registers them. */
    public static boolean isDevOnly(String name) {
        return DEV_ONLY_IDS.contains(name);
    }

    public static Block registerBlock(String name, Block block) {
        if (registeringDevOnly) DEV_ONLY_IDS.add(name);
        registerBlockItem(name, block);
        return Registry.register(Registries.BLOCK, Identifier.of(WesterosBlocks.MOD_ID, name), block);
    }

    private static void registerBlockItem(String name, Block block) {
        Registry.register(Registries.ITEM, Identifier.of(WesterosBlocks.MOD_ID, name),
                block.getDefaultState().contains(ModProperties.LAYER)
                        ? new HangingPlantItem(block, new Item.Settings())
                        : new WCBlockItem(block, new Item.Settings()));
    }

    /**
     * Registers a block without creating a BlockItem (used for wall torches, wall fans, etc.)
     * Made public so factories can register wall variants internally.
     * Also adds the block to AUTO_REGISTERED_BLOCKS for tracking.
     */
    public static Block registerBlockWithoutItem(String name, Block block) {
        if (registeringDevOnly) DEV_ONLY_IDS.add(name);
        Block registered = Registry.register(Registries.BLOCK, Identifier.of(WesterosBlocks.MOD_ID, name), block);
        AUTO_REGISTERED_BLOCKS.put(name, registered);
        return registered;
    }
}
