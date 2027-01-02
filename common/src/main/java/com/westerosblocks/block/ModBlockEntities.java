package com.westerosblocks.block;

import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.platform.Platform;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The mod's block entity types. Each block that has a block entity has a type of its own,
 * named after the block: that is how existing worlds saved them.
 */
public final class ModBlockEntities {
    private static final Map<String, Supplier<? extends BlockEntityType<?>>> TYPES = new HashMap<>();

    private static final Map<String, List<Supplier<? extends BlockEntityType<?>>>> BY_BLOCK_TYPE = new HashMap<>();

    private ModBlockEntities() {
    }

    static void register(BlockDefinition definition, Supplier<Block> block, BlockTypes.BlockEntityMaker maker) {
        Supplier<BlockEntityType<BlockEntity>> type = Platform.INSTANCE.registerBlockEntity(definition.name(),
                (pos, state) -> maker.create(definition, pos, state), block);
        TYPES.put(definition.name(), type);
        BY_BLOCK_TYPE.computeIfAbsent(definition.type(), id -> new ArrayList<>()).add(type);
    }

    /** The block entity types of every block of one block type, such as {@code item-frame}. */
    @SuppressWarnings("unchecked")
    public static <T extends BlockEntity> List<BlockEntityType<T>> ofBlockType(String blockType) {
        List<BlockEntityType<T>> types = new ArrayList<>();
        for (Supplier<? extends BlockEntityType<?>> type : BY_BLOCK_TYPE.getOrDefault(blockType, List.of())) {
            types.add((BlockEntityType<T>) type.get());
        }
        return types;
    }

    /** The block entity type of the block a definition names. */
    public static BlockEntityType<?> type(BlockDefinition definition) {
        return TYPES.get(definition.name()).get();
    }
}
