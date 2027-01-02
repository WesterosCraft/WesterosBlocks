package com.westerosblocks.fabric;

import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.platform.Platform;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Fabric registers straight into the built-in registries during mod initialisation. */
public final class FabricPlatform implements Platform {
    @Override
    public String name() {
        return "Fabric";
    }

    @Override
    public <T extends Block> Supplier<T> registerBlock(String name, Function<BlockBehaviour.Properties, T> factory,
            BlockBehaviour.Properties properties) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, WesterosBlocks.id(name));
        T block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
        return () -> block;
    }

    @Override
    public <T extends Item> Supplier<T> registerItem(String name, Function<Item.Properties, T> factory,
            Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, WesterosBlocks.id(name));
        T item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
        return () -> item;
    }
}
