package com.westerosblocks.client;

import com.westerosblocks.block.ModBlockEntities;
import com.westerosblocks.block.entity.WbBigDoorBlockEntity;
import com.westerosblocks.block.entity.WbItemFrameBlockEntity;
import com.westerosblocks.item.ModItems;
import mod.azure.azurelib.render.item.AzItemRendererRegistry;
import com.westerosblocks.entity.ModEntities;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/** Which renderer draws each of the mod's entities. Each loader's client start-up passes its own registry. */
public final class ModRenderers {
    private ModRenderers() {
    }

    @FunctionalInterface
    public interface EntityRegistry {
        <T extends Entity> void register(EntityType<? extends T> type, EntityRendererProvider<T> renderer);
    }

    @FunctionalInterface
    public interface BlockEntityRegistry {
        <T extends BlockEntity, S extends BlockEntityRenderState> void register(BlockEntityType<? extends T> type,
                                                                                BlockEntityRendererProvider<T, S> renderer);
    }

    public static void blockEntities(BlockEntityRegistry registry) {
        for (BlockEntityType<WbItemFrameBlockEntity> type : ModBlockEntities.<WbItemFrameBlockEntity>ofBlockType("item-frame")) {
            registry.register(type, ItemFrameRenderer::new);
        }
        for (BlockEntityType<WbBigDoorBlockEntity> type : ModBlockEntities.<WbBigDoorBlockEntity>ofBlockType("bigdoor")) {
            registry.register(type, BigDoorRenderer::new);
        }
    }

    /** Hands the shields to AzureLib, which draws them wherever an item is shown. */
    public static void items() {
        for (int i = 0; i < ModItems.SHIELD_NAMES.size(); i++) {
            String name = ModItems.SHIELD_NAMES.get(i);
            AzItemRendererRegistry.register(ModItems.SHIELDS.get(i).get(), () -> new ShieldRenderer(name));
        }
    }

    public static void entities(EntityRegistry registry) {
        registry.register(ModEntities.SEAT.get(), NoopRenderer::new);
        registry.register(ModEntities.ROPE.get(), RopeRenderer::new);
    }
}
