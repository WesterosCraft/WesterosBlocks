package com.westerosblocks.block;

import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.Companions;
import com.westerosblocks.definition.Definitions;
import com.westerosblocks.platform.Platform;
import com.westerosblocks.CreativeTabs;
import com.westerosblocks.item.HangingPlantItem;
import com.westerosblocks.item.WbBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

/** Registers a block and its item for every definition, in definition order. */
public final class ModBlocks {
    private static final Map<String, Supplier<Block>> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, Supplier<Block>> COMPANIONS = new LinkedHashMap<>();
    private static final Map<String, Integer> UNWRITTEN = new TreeMap<>();

    private ModBlocks() {
    }

    public static void register(Definitions definitions) {
        boolean development = Platform.INSTANCE.isDevelopment();
        for (BlockDefinition def : definitions.all()) {
            if (!development && CreativeTabs.TEST_TAB.equals(def.creativeTab())) {
                continue; // test blocks exist only in a development run
            }
            BlockTypes.Type type = BlockTypes.get(def.type());
            if (type == null) {
                UNWRITTEN.merge(def.type(), 1, Integer::sum);
                continue;
            }
            if (type.companion() != null) {
                String companion = Companions.of(def.type(), def.name());
                COMPANIONS.put(def.name(), Platform.INSTANCE.registerBlock(companion,
                        properties -> type.companion().create(def, properties), BlockSettings.properties(def)));
            }
            BlockBehaviour.Properties settings = BlockSettings.properties(def);
            type.settings().apply(def, settings);
            Supplier<Block> block = Platform.INSTANCE.registerBlock(def.name(),
                    properties -> type.factory().create(def, properties), settings);
            Platform.INSTANCE.registerItem(def.name(),
                    properties -> def.options().hangingLayer()
                            ? new HangingPlantItem(block.get(), def, properties)
                            : new WbBlockItem(block.get(), def, properties),
                    new Item.Properties().useBlockDescriptionPrefix());
            BLOCKS.put(def.name(), block);
            if (type.blockEntity() != null) {
                ModBlockEntities.register(def, block, type.blockEntity());
            }
        }
    }

    /** Every registered block by name, in registration order. */
    public static Map<String, Supplier<Block>> all() {
        return BLOCKS;
    }

    /** The second block registered for a definition, such as a bunting's ceiling form. It has no item. */
    public static Block companion(BlockDefinition definition) {
        return COMPANIONS.get(definition.name()).get();
    }

    /** Block types no class exists for yet, with how many definitions wait on each. */
    public static Map<String, Integer> unwrittenTypes() {
        return UNWRITTEN;
    }
}
