package com.westerosblocks.contract;

import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.contract.WorldContract.BlockEntry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.Set;

/** Reads from the game's registries what the mod registered, in the world contract's form. */
public final class RegisteredContent {
    private RegisteredContent() {
    }

    public static Map<String, BlockEntry> blocks() {
        Map<String, BlockEntry> out = new TreeMap<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            if (!id.getNamespace().equals(WesterosBlocks.MOD_ID)) {
                continue;
            }
            Map<String, List<String>> properties = new LinkedHashMap<>();
            List<String> defaults = new ArrayList<>();
            BlockState defaultState = block.defaultBlockState();
            for (Property<?> property : block.getStateDefinition().getProperties()) {
                properties.put(property.getName(), valueNames(property));
                defaults.add(property.getName() + "=" + valueName(property, defaultState));
            }
            defaults.sort(null);
            out.put(id.getPath(), new BlockEntry(BuiltInRegistries.ITEM.containsKey(id),
                    String.join(",", defaults), properties));
        }
        return out;
    }

    public static Set<String> items() {
        Set<String> out = new TreeSet<>();
        for (Identifier id : BuiltInRegistries.ITEM.keySet()) {
            if (id.getNamespace().equals(WesterosBlocks.MOD_ID)) {
                out.add(id.getPath());
            }
        }
        return out;
    }

    /** Each of the mod's block entity types with the names of the blocks it belongs to. */
    public static Map<String, List<String>> blockEntities() {
        Map<String, List<String>> out = new TreeMap<>();
        for (BlockEntityType<?> type : BuiltInRegistries.BLOCK_ENTITY_TYPE) {
            Identifier id = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
            if (!id.getNamespace().equals(WesterosBlocks.MOD_ID)) {
                continue;
            }
            List<String> blocks = new ArrayList<>();
            for (Block block : BuiltInRegistries.BLOCK) {
                if (type.isValid(block.defaultBlockState())) {
                    blocks.add(BuiltInRegistries.BLOCK.getKey(block).getPath());
                }
            }
            blocks.sort(null);
            out.put(id.getPath(), blocks);
        }
        return out;
    }

    public static Set<String> entities() {
        Set<String> out = new TreeSet<>();
        for (Identifier id : BuiltInRegistries.ENTITY_TYPE.keySet()) {
            if (id.getNamespace().equals(WesterosBlocks.MOD_ID)) {
                out.add(id.getPath());
            }
        }
        return out;
    }

    private static <T extends Comparable<T>> List<String> valueNames(Property<T> property) {
        return property.getPossibleValues().stream().map(property::getName).toList();
    }

    private static <T extends Comparable<T>> String valueName(Property<T> property, BlockState state) {
        return property.getName(state.getValue(property));
    }
}
