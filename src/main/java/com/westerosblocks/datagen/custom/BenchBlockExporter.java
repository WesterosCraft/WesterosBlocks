package com.westerosblocks.datagen.custom;

import com.westerosblocks.block.custom.WCBenchBlock;
import com.westerosblocks.data.BlockDefinition;
import com.westerosblocks.datagen.ModModels;
import com.westerosblocks.datagen.ModTextureKey;

import net.minecraft.block.Block;
import net.minecraft.data.client.BlockStateModelGenerator;
import net.minecraft.data.client.BlockStateVariant;
import net.minecraft.data.client.BlockStateSupplier;
import net.minecraft.data.client.BlockStateVariantMap;
import net.minecraft.data.client.TextureKey;
import net.minecraft.data.client.TextureMap;
import net.minecraft.data.client.VariantSettings;
import net.minecraft.data.client.VariantsBlockStateSupplier;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;

import java.util.List;

public class BenchBlockExporter extends BaseBlockExporter {

    public static void registerCustomBenchBlock(BlockStateModelGenerator generator, Block block, BlockDefinition definition) {
        List<String> textureList = definition.getTextures();
        String texturePath = (textureList != null && !textureList.isEmpty()) ? textureList.get(0) : "missingno";

        registerCustomBenchBlock(generator, block, texturePath, texturePath);
    }

    private static void registerCustomBenchBlock(BlockStateModelGenerator generator, Block block, String texturePath, String particleTexture) {
        TextureMap textureMap = new TextureMap()
                .put(ModTextureKey.BENCH, createBlockIdentifier(texturePath))
                .put(TextureKey.PARTICLE, createBlockIdentifier(particleTexture));

        // Upload all 12 models (4 connection templates × 3 offsets) with block-specific textures.
        Identifier singleMiddle = ModModels.BENCH_SINGLE_MIDDLE.upload(createNestedModelId(block, "single_middle"), textureMap, generator.modelCollector);
        Identifier singleLeft = ModModels.BENCH_SINGLE_LEFT.upload(createNestedModelId(block, "single_left"), textureMap, generator.modelCollector);
        Identifier singleRight = ModModels.BENCH_SINGLE_RIGHT.upload(createNestedModelId(block, "single_right"), textureMap, generator.modelCollector);
        Identifier leftMiddle = ModModels.BENCH_LEFT_MIDDLE.upload(createNestedModelId(block, "left_middle"), textureMap, generator.modelCollector);
        Identifier leftLeft = ModModels.BENCH_LEFT_LEFT.upload(createNestedModelId(block, "left_left"), textureMap, generator.modelCollector);
        Identifier leftRight = ModModels.BENCH_LEFT_RIGHT.upload(createNestedModelId(block, "left_right"), textureMap, generator.modelCollector);
        Identifier rightMiddle = ModModels.BENCH_RIGHT_MIDDLE.upload(createNestedModelId(block, "right_middle"), textureMap, generator.modelCollector);
        Identifier rightLeft = ModModels.BENCH_RIGHT_LEFT.upload(createNestedModelId(block, "right_left"), textureMap, generator.modelCollector);
        Identifier rightRight = ModModels.BENCH_RIGHT_RIGHT.upload(createNestedModelId(block, "right_right"), textureMap, generator.modelCollector);
        Identifier middleMiddle = ModModels.BENCH_MIDDLE_MIDDLE.upload(createNestedModelId(block, "middle_middle"), textureMap, generator.modelCollector);
        Identifier middleLeft = ModModels.BENCH_MIDDLE_LEFT.upload(createNestedModelId(block, "middle_left"), textureMap, generator.modelCollector);
        Identifier middleRight = ModModels.BENCH_MIDDLE_RIGHT.upload(createNestedModelId(block, "middle_right"), textureMap, generator.modelCollector);

        generator.blockStateCollector.accept(new BlockStateSupplier() {
            @Override public Block getBlock() { return block; }
            @Override public com.google.gson.JsonElement get() {
                com.google.gson.JsonObject variants = new com.google.gson.JsonObject();
                for (net.minecraft.block.BlockState s : block.getStateManager().getStates()) {
                    Direction f = s.get(WCBenchBlock.FACING);
                    WCBenchBlock.ConnectionType c = WCBenchBlock.connectionOf(f, s.get(WCBenchBlock.N), s.get(WCBenchBlock.E), s.get(WCBenchBlock.S), s.get(WCBenchBlock.W));
                    String key = "east=" + s.get(WCBenchBlock.E) + ",facing=" + f.asString() + ",north=" + s.get(WCBenchBlock.N) + ",offset=" + s.get(WCBenchBlock.OFFSET).asString() + ",south=" + s.get(WCBenchBlock.S) + ",west=" + s.get(WCBenchBlock.W);
                    variants.add(key, BlockStateVariant.create().put(VariantSettings.MODEL, createNestedModelId(block, c.asString() + "_" + s.get(WCBenchBlock.OFFSET).asString()))
                            .put(VariantSettings.Y, toYRotation(getFacingSouthDefaultRotation(f))).get());
                }
                com.google.gson.JsonObject json = new com.google.gson.JsonObject();
                json.add("variants", variants);
                return json;
            }
        });

        // Register item model using the default (single, middle offset) variant.
        registerParentedItemModel(generator, block, singleMiddle);
    }

}
