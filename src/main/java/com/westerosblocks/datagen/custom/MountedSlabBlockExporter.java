package com.westerosblocks.datagen.custom;

import com.westerosblocks.datagen.ModModels;
import com.westerosblocks.datagen.ModTextureKey;
import com.westerosblocks.datagen.ModTextureMap;
import com.westerosblocks.data.BlockDefinition;
import com.westerosblocks.data.RandomTextureVariant;
import com.westerosblocks.data.StateVariant;
import net.minecraft.block.Block;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.data.client.*;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;

public class MountedSlabBlockExporter extends BaseBlockExporter {

    private static final Direction[] DIRECTIONS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static final int[] ROTATIONS = {0, 90, 180, 270};

    public static void registerMountedSlabBlock(BlockStateModelGenerator generator, Block block, BlockDefinition definition) {
        // Determine variant count from randomTextures (or default to 1)
        int variantCount = 1;
        List<Integer> weights = new ArrayList<>();

        StateVariant state = null;
        if (definition.hasStates() && !definition.getStates().isEmpty()) {
            state = definition.getStates().get(0);
        }

        if (definition.hasRandomTextures()) {
            variantCount = definition.getRandomTextures().size();
            for (RandomTextureVariant rtv : definition.getRandomTextures()) {
                weights.add(rtv.getWeight());
            }
        } else if (state != null && state.hasRandomTextures()) {
            variantCount = state.getRandomTextures().size();
            for (RandomTextureVariant rtv : state.getRandomTextures()) {
                weights.add(rtv.getWeight());
            }
        }

        if (weights.isEmpty()) {
            for (int i = 0; i < variantCount; i++) {
                weights.add(1);
            }
        }

        boolean isCustom = definition.hasCustomModel() || (state != null && state.isCustomModel());

        // Build model ID lists and optionally generate models
        List<TextureSetVariants.Choice> topModels = new ArrayList<>();
        List<TextureSetVariants.Choice> bottomModels = new ArrayList<>();
        for (int i = 0; i < variantCount; i++) {
            String topVariant = "top_v" + (i + 1);
            String bottomVariant = "bottom_v" + (i + 1);

            int weight = weights.get(i);
            if (isCustom) {
                topModels.add(new TextureSetVariants.Choice(createCustomModelId(block, topVariant), weight));
                bottomModels.add(new TextureSetVariants.Choice(createCustomModelId(block, bottomVariant), weight));
            } else {
                topModels.add(new TextureSetVariants.Choice(createNestedModelId(block, topVariant), weight));
                bottomModels.add(new TextureSetVariants.Choice(createNestedModelId(block, bottomVariant), weight));
                generateMountedSlabModels(generator, block, i, state, definition);
            }
        }

        // Generate blockstate using Fabric API
        BlockStateVariantMap.DoubleProperty<Direction, BlockHalf> variantMap =
            BlockStateVariantMap.create(Properties.HORIZONTAL_FACING, Properties.BLOCK_HALF);

        for (int d = 0; d < 4; d++) {
            TextureSetVariants.Transform transform = TextureSetVariants.Transform.y(ROTATIONS[d]);
            variantMap.register(DIRECTIONS[d], BlockHalf.BOTTOM, TextureSetVariants.variants(bottomModels, transform));
            variantMap.register(DIRECTIONS[d], BlockHalf.TOP, TextureSetVariants.variants(topModels, transform));
        }

        generator.blockStateCollector.accept(
            VariantsBlockStateSupplier.create(block).coordinate(variantMap)
        );

        // Item model parented to first bottom variant
        registerParentedItemModel(generator, block, bottomModels.get(0).model());
    }

    private static void generateMountedSlabModels(BlockStateModelGenerator generator, Block block,
                                                   int setIdx, StateVariant state,
                                                   BlockDefinition definition) {
        RandomTextureVariant set = null;
        if (state != null && state.hasRandomTextures()) {
            set = state.getRandomTextureSet(setIdx);
        } else if (definition.hasRandomTextures()) {
            set = definition.getRandomTextures().get(setIdx);
        }

        String[] textures;
        if (set != null && set.getTextureCount() > 0) {
            textures = new String[set.getTextureCount()];
            for (int i = 0; i < set.getTextureCount(); i++) {
                textures[i] = set.getTextureByIndex(i);
            }
        } else if (definition.getTextures() != null && !definition.getTextures().isEmpty()) {
            textures = definition.getTextures().toArray(new String[0]);
        } else {
            textures = new String[]{"missing"};
        }

        boolean isTinted = definition.isTinted() || definition.hasColorMult();
        boolean isOverlay = state != null && state.hasOverlayTextures();

        String[] filledTextures = fillTextureArray(textures);
        TextureMap textureMap = ModTextureMap.customAllSides(filledTextures);

        if (isOverlay) {
            List<String> overlayTextures = state.getOverlayTextures();
            if (overlayTextures != null && !overlayTextures.isEmpty()) {
                textureMap.put(ModTextureKey.DOWN_OVERLAY, createBlockIdentifier(getOverlayTextureByIndex(overlayTextures, 0)));
                textureMap.put(ModTextureKey.UP_OVERLAY, createBlockIdentifier(getOverlayTextureByIndex(overlayTextures, 1)));
                textureMap.put(ModTextureKey.NORTH_OVERLAY, createBlockIdentifier(getOverlayTextureByIndex(overlayTextures, 2)));
                textureMap.put(ModTextureKey.SOUTH_OVERLAY, createBlockIdentifier(getOverlayTextureByIndex(overlayTextures, 3)));
                textureMap.put(ModTextureKey.WEST_OVERLAY, createBlockIdentifier(getOverlayTextureByIndex(overlayTextures, 4)));
                textureMap.put(ModTextureKey.EAST_OVERLAY, createBlockIdentifier(getOverlayTextureByIndex(overlayTextures, 5)));
            }
        }

        Model bottomModel, topModel;
        if (isOverlay) {
            bottomModel = isTinted ? ModModels.SLAB_BOTTOM_OVERLAY_TINTED : ModModels.SLAB_BOTTOM_OVERLAY_UNTINTED;
            topModel = isTinted ? ModModels.SLAB_TOP_OVERLAY_TINTED : ModModels.SLAB_TOP_OVERLAY_UNTINTED;
        } else if (isTinted) {
            bottomModel = ModModels.SLAB_BOTTOM_TINTED;
            topModel = ModModels.SLAB_TOP_TINTED;
        } else {
            bottomModel = ModModels.SLAB_BOTTOM;
            topModel = ModModels.SLAB_TOP;
        }

        Identifier bottomModelId = createNestedModelId(block, "bottom_v" + (setIdx + 1));
        bottomModel.upload(bottomModelId, textureMap, generator.modelCollector);

        Identifier topModelId = createNestedModelId(block, "top_v" + (setIdx + 1));
        topModel.upload(topModelId, textureMap, generator.modelCollector);
    }
}
