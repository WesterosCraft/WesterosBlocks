package com.westerosblocks.block;

import com.westerosblocks.platform.Platform;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Block registration. Holds one test block until the definition loader exists. */
public final class ModBlocks {
    public static Supplier<Block> TEST_BLOCK;

    private ModBlocks() {
    }

    public static void register() {
        TEST_BLOCK = Platform.INSTANCE.registerBlock("test_block", Block::new,
                BlockBehaviour.Properties.of().strength(1.5f, 10.0f).sound(SoundType.STONE));
        Platform.INSTANCE.registerItem("test_block",
                properties -> new BlockItem(TEST_BLOCK.get(), properties),
                new Item.Properties().useBlockDescriptionPrefix());
    }
}
