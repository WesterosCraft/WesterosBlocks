package com.westerosblocks.datagen.custom;

import com.westerosblocks.data.BlockDefinition;
import com.westerosblocks.data.RandomTextureVariant;
import com.westerosblocks.data.StateVariant;
import com.westerosblocks.datagen.ModModels;
import net.minecraft.block.Block;
import net.minecraft.data.client.*;
import net.minecraft.state.property.Properties;

import net.minecraft.util.Identifier;
import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.utils.ModProperties;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CrossBlockExporter extends BaseBlockExporter {

    public static void registerCustomCrossBlock(BlockStateModelGenerator generator, Block block, BlockDefinition definition) {
        boolean isTinted = definition.hasColorMult();
        boolean isLayerSensitive = definition.isLayerSensitive();
        int rotationCount = definition.hasRotateRandom() ? 4 : 1;

        List<StateVariant> states = definition.getStates();
        if (states == null || states.isEmpty()) {
            return;
        }

        if (definition.hasHangingLayer()) {
            generateHangingLayers(generator, block, states.get(0));
            return;
        }

        // Phase 1: Generate blockstate (matches old doBlockStateExport)
        generateBlockState(generator, block, states, isLayerSensitive, rotationCount);

        // Phase 2: Generate models (matches old doModelExports)
        String firstTexture = generateModels(generator, block, states, isLayerSensitive, isTinted);

        // Phase 3: Item model
        if (firstTexture != null) {
            Identifier textureId = createBlockIdentifier(firstTexture);
            TextureMap itemTextures = new TextureMap().put(TextureKey.LAYER0, textureId);
            Models.GENERATED.upload(ModelIds.getItemModelId(block.asItem()), itemTextures, generator.modelCollector);
        } else {
            // All states are custom models - use first custom model as item parent
            for (StateVariant state : states) {
                if (state.isCustomModel()) {
                    // A custom model that also names a texture gets that texture as a flat icon
                    RandomTextureVariant set = state.getRandomTextureSet(0);
                    String icon = set == null ? null : set.getTextureByIndex(0);
                    if (icon != null) {
                        registerSimpleItemModel(generator, block, createBlockIdentifier(icon));
                        break;
                    }
                    String stateID = getStateIdOrBase(state.getStateID());
                    Identifier customModelId = createCustomModelId(block, getModelName(stateID, 0));
                    registerParentedItemModel(generator, block, customModelId);
                    break;
                }
            }
        }
    }

    /**
     * A hanging plant: one hand-made model, drawn 2 pixels lower for each step of {@code layer}.
     * Layer 0 is the hand-made model itself; the others are copies of it with the heights moved.
     */
    private static void generateHangingLayers(BlockStateModelGenerator generator, Block block, StateVariant state) {
        Identifier handMade = createCustomModelId(block, getModelName(getStateIdOrBase(state.getStateID()), 0));
        BlockStateVariantMap.SingleProperty<Integer> map = BlockStateVariantMap.create(ModProperties.LAYER);
        map.register(0, TextureSetVariants.variant(handMade));
        for (int layer = 1; layer <= 7; layer++) {
            Identifier lowered = createNestedModelId(block, getModelName("layer" + layer, 0));
            JsonObject model = loweredModel(handMade, 2 * layer);
            generator.modelCollector.accept(lowered, () -> model);
            map.register(layer, TextureSetVariants.variant(lowered));
        }
        generator.blockStateCollector.accept(VariantsBlockStateSupplier.create(block).coordinate(map));
        registerSimpleItemModel(generator, block, createBlockIdentifier(state.getRandomTextureSet(0).getTextureByIndex(0)));
    }

    private static JsonObject loweredModel(Identifier modelId, int pixels) {
        String path = "/assets/" + modelId.getNamespace() + "/models/" + modelId.getPath() + ".json";
        JsonObject source;
        try (InputStream in = CrossBlockExporter.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("No hand-made model at " + path);
            source = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        JsonObject model = new JsonObject();
        for (String key : List.of("parent", "ambientocclusion", "textures", "elements")) {
            if (source.has(key)) model.add(key, source.get(key));
        }
        for (JsonElement entry : model.getAsJsonArray("elements")) {
            JsonObject element = entry.getAsJsonObject();
            lowerY(element.getAsJsonArray("from"), pixels);
            lowerY(element.getAsJsonArray("to"), pixels);
            if (element.has("rotation")) lowerY(element.getAsJsonObject("rotation").getAsJsonArray("origin"), pixels);
        }
        return model;
    }

    private static void lowerY(JsonArray point, int pixels) {
        point.set(1, new JsonPrimitive(point.get(1).getAsBigDecimal().subtract(BigDecimal.valueOf(pixels))));
    }

    private static void generateBlockState(BlockStateModelGenerator generator, Block block,
                                          List<StateVariant> states,
                                          boolean isLayerSensitive, int rotationCount) {
        boolean useStateMap = states.size() > 1
            && states.stream().allMatch(s -> s.getStateID() != null)
            && hasStateProperty(block);

        if (useStateMap && !isLayerSensitive) {
            BlockStateVariantMap.SingleProperty<String> stateMap =
                BlockStateVariantMap.create(getStateProperty(block));

            for (StateVariant state : states) {
                String stateID = getStateIdOrBase(state.getStateID());
                List<BlockStateVariant> variants = TextureSetVariants.variants(
                    stateChoices(block, state, stateID), TextureSetVariants.Transform.NONE, rotationCount);
                if (variants.isEmpty()) continue;
                stateMap.register(stateID, variants);
            }

            generator.blockStateCollector.accept(
                VariantsBlockStateSupplier.create(block).coordinate(stateMap));
            return;
        }

        if (isLayerSensitive) {
            int[] layerConds = {8, 1, 2, 3, 4, 5, 6, 7};
            BlockStateVariantMap.SingleProperty<Integer> layerMap =
                BlockStateVariantMap.create(Properties.LAYERS);

            for (int layerIdx = 0; layerIdx < layerConds.length; layerIdx++) {
                List<TextureSetVariants.Choice> choices = new ArrayList<>();
                for (StateVariant state : states) {
                    String id = getStateIdOrBase(state.getStateID());
                    if (layerIdx > 0) id = id + "_layer" + layerIdx;
                    choices.addAll(stateChoices(block, state, id));
                }
                layerMap.register(layerConds[layerIdx],
                    TextureSetVariants.variants(choices, TextureSetVariants.Transform.NONE, rotationCount));
            }

            generator.blockStateCollector.accept(
                VariantsBlockStateSupplier.create(block).coordinate(layerMap));
            return;
        }

        List<TextureSetVariants.Choice> choices = new ArrayList<>();
        for (StateVariant state : states) {
            choices.addAll(stateChoices(block, state, getStateIdOrBase(state.getStateID())));
        }
        List<BlockStateVariant> variants =
            TextureSetVariants.variants(choices, TextureSetVariants.Transform.NONE, rotationCount);
        generator.blockStateCollector.accept(
            VariantsBlockStateSupplier.create(block, variants.toArray(new BlockStateVariant[0])));
    }

    /**
     * Phase 2: Generate model files
     * Matches old doModelExports pattern
     */
    private static String generateModels(BlockStateModelGenerator generator, Block block,
                                        List<StateVariant> states,
                                        boolean isLayerSensitive, boolean isTinted) {
        int[] layerConds = isLayerSensitive ? new int[] {8, 1, 2, 3, 4, 5, 6, 7} : new int[] {0};
        String firstTexture = null;

        for (int layerIdx = 0; layerIdx < layerConds.length; layerIdx++) {
            for (StateVariant state : states) {
                if (state.isCustomModel()) continue;

                String stateID = state.getStateID();
                String id = getStateIdOrBase(stateID);
                if (layerIdx > 0) {
                    id = id + "_layer" + layerIdx;
                }

                for (int setIdx = 0; setIdx < state.getRandomTextureSetCount(); setIdx++) {
                    RandomTextureVariant set = state.getRandomTextureSet(setIdx);
                    if (set == null) continue;

                    String texturePath = set.getTextureByIndex(0);
                    if (texturePath == null) continue;

                    if (firstTexture == null) {
                        firstTexture = texturePath;
                    }

                    // Generate model
                    Identifier modelId = createNestedModelId(block, getModelName(id, setIdx));
                    Identifier textureId = createBlockIdentifier(texturePath);
                    TextureMap textureMap = new TextureMap()
                            .put(TextureKey.CROSS, textureId)
                            .put(TextureKey.PARTICLE, textureId);

                    Model model;
                    if (layerIdx > 0) {
                        String parentPath = isTinted ? "block/tinted/cross_layer" + layerIdx : "block/untinted/cross_layer" + layerIdx;
                        model = new Model(Optional.of(WesterosBlocks.id(parentPath)), Optional.empty(), TextureKey.CROSS, TextureKey.PARTICLE);
                    } else {
                        model = isTinted ? ModModels.CROSS_TINTED : ModModels.CROSS_UNTINTED;
                    }
                    model.upload(modelId, textureMap, generator.modelCollector);
                }
            }
        }

        return firstTexture;
    }

}
