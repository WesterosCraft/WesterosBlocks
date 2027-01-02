package com.westerosblocks.neoforge;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.CommonHooks;
import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.platform.Platform;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.loading.FMLEnvironment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredRegister;

/** NeoForge queues registrations and runs them when it opens each registry. */
public final class NeoForgePlatform implements Platform {
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(WesterosBlocks.MOD_ID);
    static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, WesterosBlocks.MOD_ID);
    static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, WesterosBlocks.MOD_ID);
    static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, WesterosBlocks.MOD_ID);
    private static final Map<ResourceKey<CreativeModeTab>, List<Supplier<List<Item>>>> TAB_ADDITIONS = new HashMap<>();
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

    @Override
    public <T extends BlockEntity> Supplier<BlockEntityType<T>> registerBlockEntity(String name,
            BlockEntityFactory<T> factory, Supplier<? extends Block> block) {
        return BLOCK_ENTITIES.register(name, () -> new BlockEntityType<T>(factory::create, block.get()));
    }

    @Override
    public <T extends Entity> Supplier<EntityType<T>> registerEntity(String name, EntityType.Builder<T> builder) {
        return ENTITIES.register(name, id -> builder.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    }

    @Override
    public void registerCreativeTab(String name, Component title, Supplier<ItemStack> icon,
            Supplier<List<Item>> items) {
        TABS.register(name, () -> CreativeModeTab.builder()
                .title(title)
                .icon(icon)
                .displayItems((parameters, output) -> items.get().forEach(output::accept))
                .build());
    }

    @Override
    public void addToCreativeTab(ResourceKey<CreativeModeTab> tab, Supplier<List<Item>> items) {
        TAB_ADDITIONS.computeIfAbsent(tab, key -> new ArrayList<>()).add(items);
    }

    /** Called when the game fills a creative tab. */
    static void fillTab(BuildCreativeModeTabContentsEvent event) {
        for (Supplier<List<Item>> items : TAB_ADDITIONS.getOrDefault(event.getTabKey(), List.of())) {
            items.get().forEach(event::accept);
        }
    }

    @Override
    public boolean mayUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        return !CommonHooks.onRightClickBlock(player, hand, hit.getBlockPos(), hit).isCanceled();
    }

    @Override
    public boolean isDevelopment() {
        return !FMLEnvironment.isProduction();
    }
}
