package com.westerosblocks.platform;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import java.util.ServiceLoader;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Everything that differs between Fabric and NeoForge. Each loader project has one implementation,
 * found through {@code META-INF/services}.
 */
public interface Platform {
    Platform INSTANCE = ServiceLoader.load(Platform.class, Platform.class.getClassLoader())
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No WesterosBlocks platform implementation found"));

    String name();

    /**
     * Registers a block. The platform sets the block's id on {@code properties} before calling
     * {@code factory}, as Minecraft requires since 1.21.2.
     */
    <T extends Block> Supplier<T> registerBlock(String name, Function<BlockBehaviour.Properties, T> factory,
            BlockBehaviour.Properties properties);

    /** Registers an item. The platform sets the item's id on {@code properties} first. */
    <T extends Item> Supplier<T> registerItem(String name, Function<Item.Properties, T> factory,
            Item.Properties properties);

    /** Makes a block entity at a position. */
    @FunctionalInterface
    interface BlockEntityFactory<T extends BlockEntity> {
        T create(BlockPos pos, BlockState state);
    }

    /** Registers a block entity type that belongs to one block. */
    <T extends BlockEntity> Supplier<BlockEntityType<T>> registerBlockEntity(String name, BlockEntityFactory<T> factory,
            Supplier<? extends Block> block);

    /** Registers an entity type. The platform sets the type's id when it builds it. */
    <T extends Entity> Supplier<EntityType<T>> registerEntity(String name, EntityType.Builder<T> builder);

    /** Registers a creative tab. {@code items} is asked each time the game fills the tab. */
    void registerCreativeTab(String name, Component title, Supplier<ItemStack> icon,
            Supplier<List<Item>> items);

    /** Adds items to the end of one of the game's own creative tabs. */
    void addToCreativeTab(ResourceKey<CreativeModeTab> tab, Supplier<List<Item>> items);

    /**
     * Asks the loader's "a player used a block" listeners, as a real click does, so a mod that
     * protects an area can refuse. False means one of them refused.
     */
    boolean mayUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit);

    /** True in a development run, false in a game a player starts. */
    boolean isDevelopment();
}
