package com.westerosblocks.neoforge;

import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.platform.Platform;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredRegister;

/** NeoForge queues registrations and runs them when it opens each registry. */
public final class NeoForgePlatform implements Platform {
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(WesterosBlocks.MOD_ID);
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(WesterosBlocks.MOD_ID);

    @Override
    public String name() {
        return "NeoForge";
    }

    @Override
    public <T extends Block> Supplier<T> registerBlock(String name, Function<BlockBehaviour.Properties, T> factory,
            BlockBehaviour.Properties properties) {
        return BLOCKS.register(name,
                id -> factory.apply(properties.setId(ResourceKey.create(Registries.BLOCK, id))));
    }

    @Override
    public <T extends Item> Supplier<T> registerItem(String name, Function<Item.Properties, T> factory,
            Item.Properties properties) {
        return ITEMS.register(name,
                id -> factory.apply(properties.setId(ResourceKey.create(Registries.ITEM, id))));
    }
}
