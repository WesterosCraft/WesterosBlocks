package com.westerosblocks;

import com.westerosblocks.block.ModBlocks;
import com.westerosblocks.block.blockentity.ModBlockEntities;
import com.westerosblocks.config.ModConfig;
import com.westerosblocks.data.BlockCompatibilityValidator;
import com.westerosblocks.data.BlockDefinitionRegistry;
import com.westerosblocks.data.BlockSetExporter;
import com.westerosblocks.data.KnownBlocksExporter;
import com.westerosblocks.data.WorldIdManifest;
import com.westerosblocks.data.WorldPainterExporter;
import com.westerosblocks.entity.ModEntities;
import com.westerosblocks.item.ModItems;
import com.westerosblocks.sound.ModSounds;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WesterosBlocks implements ModInitializer {
    public static final String MOD_ID = "westerosblocks";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static ModConfig CONFIG;

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing WesterosBlocks mod...");
        CONFIG = ModConfig.load();

        initializeBlockDefinitions();

        WesterosCreativeModeTabs.registerCreativeModeTabs();
        ModBlocks.registerModBlocks();
        ModItems.registerModItems();
        ModSounds.registerSounds();
        ModBlockEntities.registerModBlockEntities();
        ModEntities.registerModEntities();
        registerWorldHeightPack();

        // World-save compatibility guard: everything existing worlds rely on (block ids, every
        // property value and default, items, block entities, entities) must match the committed
        // baseline definitions/known_blocks.json. With exportKnownBlocks it only reports, so a new
        // baseline can be written. See BlockCompatibilityValidator.
        westeroscraft.blockstateconverter.minecraft.ConverterHooks.install(com.westerosblocks.data.BlockStateRules.CONVERTER);
        BlockCompatibilityValidator.validate(WorldIdManifest.capture(), CONFIG != null && CONFIG.exportKnownBlocks);

        if (CONFIG.dumpWorldPainterCSV) {
            LOGGER.info("WorldPainter CSV export enabled in config");
            WorldPainterExporter.exportToCSV();
        }

        if (CONFIG.exportBlockDefinitions) {
            BlockSetExporter.export();
        }

        if (CONFIG.exportKnownBlocks) {
            KnownBlocksExporter.export();
        }

        LOGGER.info("WesterosBlocks mod initialization complete!");
    }

    /**
     * The WesterosCraft world height (Y 0 to 639) ships as a built-in data pack
     * (resourcepacks/world_height). It is listed under Create World, Data Packs but off by default.
     * Never make it DEFAULT_ENABLED or ALWAYS_ENABLED: it would switch on in existing worlds and
     * delete every block below Y 0.
     *
     * <p>Skipped on the game test server (gradlew runGametest): it enables every listed pack, and its
     * tests are placed at Y -59, below this pack's world.
     */
    private static void registerWorldHeightPack() {
        // Fabric's game test server runs when this property is present, even if it is empty
        if (System.getProperty("fabric-api.gametest") != null) return;

        FabricLoader.getInstance().getModContainer(MOD_ID).ifPresent(container ->
                ResourceManagerHelper.registerBuiltinResourcePack(
                        id("world_height"), container,
                        Text.literal("WesterosCraft world height"),
                        ResourcePackActivationType.NORMAL));
    }

    private void initializeBlockDefinitions() {
        try {
            BlockDefinitionRegistry registry = BlockDefinitionRegistry.getInstance();
            registry.initialize("definitions/WesterosBlocks.json");
            registry.printStatistics();
        } catch (Exception e) {
            LOGGER.error("Failed to initialize block definitions", e);
            throw new RuntimeException("WesterosBlocks cannot start without block definitions", e);
        }
    }

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }
}