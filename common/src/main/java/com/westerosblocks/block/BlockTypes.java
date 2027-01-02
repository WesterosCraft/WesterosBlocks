package com.westerosblocks.block;

import com.westerosblocks.block.type.SolidBlock;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** The one list of block types: the {@code blockType} ids and the block class each makes. */
public final class BlockTypes {
    private BlockTypes() {
    }

    @FunctionalInterface
    public interface Factory {
        Block create(BlockDefinition definition, BlockBehaviour.Properties properties);
    }

    private static final Map<String, Factory> FACTORIES = new LinkedHashMap<>();

    static {
        FACTORIES.put("solid", SolidBlock::new);
    }

    /** The factory for a {@code blockType}, or {@code null} while that type is not written yet. */
    public static Factory get(String type) {
        return FACTORIES.get(type);
    }

    public static Set<String> ids() {
        return FACTORIES.keySet();
    }
}
