package com.westerosblocks.block;

import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.Definitions;
import com.westerosblocks.platform.Platform;
import net.minecraft.world.item.BlockItem;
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
    private static final Map<String, Integer> UNWRITTEN = new TreeMap<>();

    private ModBlocks() {
    }

    public static void register(Definitions definitions) {
        for (BlockDefinition def : definitions.all()) {
            BlockTypes.Type type = BlockTypes.get(def.type());
            if (type == null) {
                UNWRITTEN.merge(def.type(), 1, Integer::sum);
                continue;
            }
            BlockBehaviour.Properties settings = BlockSettings.properties(def);
            type.settings().apply(def, settings);
            Supplier<Block> block = Platform.INSTANCE.registerBlock(def.name(),
                    properties -> type.factory().create(def, properties), settings);
            Platform.INSTANCE.registerItem(def.name(),
                    properties -> new BlockItem(block.get(), properties),
                    new Item.Properties().useBlockDescriptionPrefix());
            BLOCKS.put(def.name(), block);
        }
    }

    /** Every registered block by name, in registration order. */
    public static Map<String, Supplier<Block>> all() {
        return BLOCKS;
    }

    /** Block types no class exists for yet, with how many definitions wait on each. */
    public static Map<String, Integer> unwrittenTypes() {
        return UNWRITTEN;
    }
}
