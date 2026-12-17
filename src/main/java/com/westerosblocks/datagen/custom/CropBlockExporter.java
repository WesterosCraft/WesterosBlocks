package com.westerosblocks.datagen.custom;

import com.westerosblocks.datagen.ModTextureKey;
import com.westerosblocks.datagen.ModTextureMap;
import com.westerosblocks.data.BlockDefinition;
import com.westerosblocks.data.RandomTextureVariant;
import com.westerosblocks.data.StateVariant;
import com.westerosblocks.utils.ModProperties;
import net.minecraft.block.Block;
import net.minecraft.data.client.*;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

public class CropBlockExporter extends BaseBlockExporter {

    public static void registerCustomCropBlock(BlockStateModelGenerator generator, Block block, BlockDefinition definition) {
        boolean tinted = definition.isTinted() || definition.hasColorMult();
        boolean layerSensitive = definition.isLayerSensitive();
        boolean rotateRandom = definition.hasRotateRandom();
        var states = definition.getStates();

        if (states == null || states.isEmpty()) {
            throw new IllegalStateException("Crop block definition states should never be null/empty for block: " + getBlockName(block));
        }

        generateBlockState(generator, block, definition, states, layerSensitive, rotateRandom);

        for (StateVariant state : states) {
            if (state.isCustomModel()) continue;

            String stateID = state.getStateID();
            String baseName = getStateIdOrBase(stateID);

            for (int layer = 8; layer >= (layerSensitive ? 1 : 8); layer--) {
                String layerSuffix = layer != 8 ? "_layer" + layer : "";
                String modelName = baseName + layerSuffix;

                for (int setIdx = 0; setIdx < state.getRandomTextureSetCount(); setIdx++) {
                    generateCropModel(generator, block, modelName, state, setIdx, tinted, layer, layerSensitive);
                }
            }
        }

        StateVariant firstState = states.get(0);
        String firstName = getStateIdOrBase(firstState.getStateID());
        Identifier itemModelId = createGeneratedModelId(block, getModelName(firstName, 0));
        registerParentedItemModel(generator, block, itemModelId);
    }

    private static void generateBlockState(BlockStateModelGenerator generator, Block block,
                                          BlockDefinition definition, List<StateVariant> states,
                                          boolean layerSensitive, boolean rotateRandom) {
        int rotationCount = rotateRandom ? 4 : 1;
        ModProperties.StateProperty stateProperty = getStateProperty(block);
        boolean hasStateProperty = stateProperty != null && states.size() > 1;

        if (layerSensitive && hasStateProperty) {
            // DoubleProperty<Integer, String> on LAYERS + STATE
            generateLayerStateBlockState(generator, block, states, stateProperty, rotationCount);
        } else if (layerSensitive) {
            // SingleProperty<Integer> on LAYERS
            generateLayerBlockState(generator, block, states, rotationCount);
        } else if (hasStateProperty) {
            // SingleProperty<String> on STATE
            generateStateBlockState(generator, block, states, stateProperty, rotationCount);
        } else {
            // No properties — simple variant list
            generateSimpleBlockState(generator, block, states, rotationCount);
        }
    }

    private static void generateLayerStateBlockState(BlockStateModelGenerator generator, Block block,
                                                     List<StateVariant> states,
                                                     ModProperties.StateProperty stateProperty,
                                                     int rotationCount) {
        BlockStateVariantMap.DoubleProperty<Integer, String> variantMap =
            BlockStateVariantMap.create(Properties.LAYERS, stateProperty);

        // layers=8 first, then layers=1..7 (matches old layerConds order)
        int[] layerOrder = {8, 1, 2, 3, 4, 5, 6, 7};

        for (int layer : layerOrder) {
            for (StateVariant state : states) {
                String stateID = state.getStateID();
                if (stateID == null) continue;

                List<BlockStateVariant> variants = TextureSetVariants.variants(cropChoices(block, state, layer), TextureSetVariants.Transform.NONE, rotationCount);
                if (!variants.isEmpty()) {
                    variantMap.register(layer, stateID, variants);
                }
            }
        }

        generator.blockStateCollector.accept(
            VariantsBlockStateSupplier.create(block).coordinate(variantMap)
        );
    }

    private static void generateLayerBlockState(BlockStateModelGenerator generator, Block block,
                                               List<StateVariant> states,
                                               int rotationCount) {
        BlockStateVariantMap.SingleProperty<Integer> variantMap =
            BlockStateVariantMap.create(Properties.LAYERS);

        int[] layerOrder = {8, 1, 2, 3, 4, 5, 6, 7};

        for (int layer : layerOrder) {
            List<TextureSetVariants.Choice> choices = new ArrayList<>();
            for (StateVariant state : states) {
                choices.addAll(cropChoices(block, state, layer));
            }
            List<BlockStateVariant> variants = TextureSetVariants.variants(choices, TextureSetVariants.Transform.NONE, rotationCount);
            if (!variants.isEmpty()) {
                variantMap.register(layer, variants);
            }
        }

        generator.blockStateCollector.accept(
            VariantsBlockStateSupplier.create(block).coordinate(variantMap)
        );
    }

    private static void generateStateBlockState(BlockStateModelGenerator generator, Block block,
                                               List<StateVariant> states,
                                               ModProperties.StateProperty stateProperty,
                                               int rotationCount) {
        BlockStateVariantMap.SingleProperty<String> variantMap =
            BlockStateVariantMap.create(stateProperty);

        for (StateVariant state : states) {
            String stateID = state.getStateID();
            if (stateID == null) continue;

            List<BlockStateVariant> variants = TextureSetVariants.variants(cropChoices(block, state, 8), TextureSetVariants.Transform.NONE, rotationCount);
            if (!variants.isEmpty()) {
                variantMap.register(stateID, variants);
            }
        }

        generator.blockStateCollector.accept(
            VariantsBlockStateSupplier.create(block).coordinate(variantMap)
        );
    }

    private static void generateSimpleBlockState(BlockStateModelGenerator generator, Block block,
                                                List<StateVariant> states,
                                                int rotationCount) {
        List<TextureSetVariants.Choice> choices = new ArrayList<>();
        for (StateVariant state : states) {
            choices.addAll(cropChoices(block, state, 8));
        }
        List<BlockStateVariant> variants = TextureSetVariants.variants(choices, TextureSetVariants.Transform.NONE, rotationCount);

        if (!variants.isEmpty()) {
            generator.blockStateCollector.accept(
                VariantsBlockStateSupplier.create(block, variants.toArray(new BlockStateVariant[0]))
            );
        }
    }

    private static List<TextureSetVariants.Choice> cropChoices(Block block, StateVariant state, int layer) {
        String baseName = getStateIdOrBase(state.getStateID());
        String layerSuffix = layer != 8 ? "_layer" + layer : "";
        String modelName = baseName + layerSuffix;

        return TextureSetVariants.choices(state, (setIdx, set) -> {
            if (set == null || set.getTextureCount() == 0) return null;
            return state.isCustomModel()
                ? createCustomModelId(block, getModelName(modelName, setIdx))
                : createGeneratedModelId(block, getModelName(modelName, setIdx));
        });
    }

    private static void generateCropModel(BlockStateModelGenerator generator, Block block, String modelName,
                                         StateVariant state, int setIdx, boolean tinted,
                                         int layer, boolean layerSensitive) {
        RandomTextureVariant set = state.getRandomTextureSet(setIdx);
        if (set == null || set.getTextureCount() == 0) return;

        String fullModelName = getModelName(modelName, setIdx);
        Identifier modelId = createGeneratedModelId(block, fullModelName);

        String layerSuffix = (layerSensitive && layer != 8) ? "_layer" + layer : "";
        String parentPath = "crop" + layerSuffix;

        Model model = createTintedModel(tinted, parentPath, ModTextureKey.CROP, TextureKey.PARTICLE);
        TextureMap textureMap = ModTextureMap.cropTextures(set.getTextureByIndex(0));

        model.upload(modelId, textureMap, generator.modelCollector);
    }
}
