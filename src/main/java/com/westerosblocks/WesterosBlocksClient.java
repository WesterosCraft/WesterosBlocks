package com.westerosblocks;

import com.westerosblocks.block.BlockTypes;
import com.westerosblocks.block.BlockType;
import com.westerosblocks.block.blockentity.ModBlockEntities;
import com.westerosblocks.block.blockentity.client.WCBigDoorBlockEntityRenderer;
import com.westerosblocks.block.blockentity.client.WCItemFrameBlockEntityRenderer;
import com.westerosblocks.block.blockentity.custom.WCItemFrameBlockEntity;
import com.westerosblocks.block.blockentity.custom.WCBigDoorBlockEntity;
import com.westerosblocks.client.ParticleEmitterHighlighter;
import com.westerosblocks.data.BlockDefinition;
import com.westerosblocks.data.BlockDefinitionRegistry;
import com.westerosblocks.entity.ModEntities;
import com.westerosblocks.entity.client.ChairRenderer;
import com.westerosblocks.entity.client.RopeRenderer;
import com.westerosblocks.item.ModItems;
import com.westerosblocks.item.client.ModShieldRenderer;
import com.westerosblocks.item.custom.ModShieldItem;
import mod.azure.azurelib.common.render.item.AzItemRendererRegistry;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.text.Text;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.RenderLayer;

import java.util.List;

public class WesterosBlocksClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        applyRenderLayersFromDefinitions();

        // The WesterosCraft look for vanilla blocks, items, mobs and menus ships as a
        // built-in resource pack (resourcepacks/vanilla_overrides). On by default;
        // players can turn it off in the resource pack screen.
        FabricLoader.getInstance().getModContainer(WesterosBlocks.MOD_ID).ifPresent(container ->
                ResourceManagerHelper.registerBuiltinResourcePack(
                        WesterosBlocks.id("vanilla_overrides"), container,
                        Text.literal("WesterosCraft Vanilla Overrides"),
                        ResourcePackActivationType.DEFAULT_ENABLED));

        // Chair Blocks
        EntityRendererRegistry.register(ModEntities.CHAIR, ChairRenderer::new);
        EntityRendererRegistry.register(ModEntities.ROPE_ENTITY, RopeRenderer::new);

        // Highlight particle emitter blocks (invisible) when held in creative
        ParticleEmitterHighlighter.register();

        // Shields Azurelib
        for (ModShieldItem shield : List.of(
                ModItems.TARGARYEN_HEATER_SHIELD, ModItems.BLACKFYRE_HEATER_SHIELD,
                ModItems.BLACKWOOD_HEATER_SHIELD, ModItems.BRACKEN_HEATER_SHIELD,
                ModItems.TULLY_HEATER_SHIELD, ModItems.HEDGE_KNIGHT_HEATER_SHIELD,
                ModItems.LAUGHING_TREE_HEATER_SHIELD, ModItems.GREYJOY_ROUND_SHIELD)) {
            registerShieldRenderer(shield);
        }

        registerBigDoorRenderers();
        registerItemFrameRenderers();
    }

    private static void registerShieldRenderer(ModShieldItem shield) {
        AzItemRendererRegistry.register(shield,
                () -> new ModShieldRenderer(shield.getGeoPath(), shield.getTexPath()));
    }

    @SuppressWarnings("unchecked")
    private void registerItemFrameRenderers() {
        BlockDefinitionRegistry registry = BlockDefinitionRegistry.getInstance();
        if (!registry.isInitialized()) {
            return;
        }
        for (BlockDefinition definition : registry.getByType(BlockTypes.ITEM_FRAME.id())) {
            BlockEntityType<?> type = ModBlockEntities.getBlockEntityType(definition.getBlockName());
            if (type != null) {
                BlockEntityRendererFactories.register((BlockEntityType<WCItemFrameBlockEntity>) type, WCItemFrameBlockEntityRenderer::new);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void registerBigDoorRenderers() {
        BlockDefinitionRegistry registry = BlockDefinitionRegistry.getInstance();
        if (!registry.isInitialized()) {
            return;
        }

        for (BlockDefinition definition : registry.getByType(BlockTypes.BIG_DOOR.id())) {
            BlockEntityType<?> type = ModBlockEntities.getBlockEntityType(definition.getBlockName());
            if (type != null) {
                BlockEntityRendererFactories.register(
                        (BlockEntityType<WCBigDoorBlockEntity>) type,
                        WCBigDoorBlockEntityRenderer::new
                );
            }
        }
    }

    private void applyRenderLayersFromDefinitions() {
        BlockDefinitionRegistry registry = BlockDefinitionRegistry.getInstance();

        if (!registry.isInitialized()) {
            return;
        }

        for (BlockDefinition definition : registry.getAllDefinitions()) {
            RenderLayer renderLayer = null;

            if (definition.hasRenderLayer()) {
                renderLayer = getRenderLayerFromString(definition.getRenderLayer());
            } else if (definition.hasOverlayTextures()) {
                renderLayer = RenderLayer.getCutout();
            } else if (definition.isAlphaRender()) {
                renderLayer = RenderLayer.getTranslucent();
            }


            if (renderLayer != null) {
                RenderLayer layer = renderLayer;
                Identifier blockId = WesterosBlocks.id(definition.getBlockName());
                Registries.BLOCK.getOrEmpty(blockId)
                        .ifPresent(block -> BlockRenderLayerMap.INSTANCE.putBlock(block, layer));

                // Companion blocks (wall torches and fans, ceiling buntings) render like their block
                BlockType type = BlockTypes.of(definition);
                String companion = type == null ? null : type.companionName(definition.getBlockName());
                if (companion != null) {
                    Registries.BLOCK.getOrEmpty(WesterosBlocks.id(companion))
                            .ifPresent(companionBlock -> BlockRenderLayerMap.INSTANCE.putBlock(companionBlock, layer));
                }
            }
        }
    }

    private RenderLayer getRenderLayerFromString(String renderLayerName) {
        return switch (renderLayerName.toLowerCase()) {
            case "cutout" -> RenderLayer.getCutout();
            case "translucent" -> RenderLayer.getTranslucent();
            case "cutout_mipped" -> RenderLayer.getCutoutMipped();
            default -> null;
        };
    }
}
