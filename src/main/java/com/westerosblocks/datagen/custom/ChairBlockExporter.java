package com.westerosblocks.datagen.custom;

import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.data.BlockDefinition;
import com.westerosblocks.datagen.ModModels;
import com.westerosblocks.block.custom.WCChairBlock;
import net.minecraft.block.Block;
import net.minecraft.data.client.*;
import net.minecraft.util.Identifier;

public class ChairBlockExporter extends BaseBlockExporter {
    public static void registerChairBlock(BlockStateModelGenerator generator, Block block, String texturePath) {
        registerCustomChairBlock(generator, block, texturePath);
    }

    public static void registerChairBlock(BlockStateModelGenerator generator, Block block, BlockDefinition definition) {
        java.util.List<String> textureList = definition.getTextures();
        String texturePath = (textureList != null && !textureList.isEmpty()) ? textureList.get(0) : "missingno";
        registerCustomChairBlock(generator, block, texturePath);
    }

    private static void registerCustomChairBlock(BlockStateModelGenerator generator, Block block, String texturePath) {
        Identifier cardinalModelId = createChairModel(generator, block, texturePath, "cardinal", ModModels.CHAIR);
        Identifier diagonalModelId = createChairModel(generator, block, texturePath, "diagonal", ModModels.CHAIR_45);

        BlockStateVariantMap variants = BlockStateVariantMap.create(WCChairBlock.ROTATION)
                .register(r -> r % 4 == 2 || r % 4 == 3 || r % 4 == 1 ? createVariant(diagonalModelId, r / 4 * 90) : createVariant(cardinalModelId, r / 4 * 90));

        generator.blockStateCollector.accept(VariantsBlockStateSupplier.create(block).coordinate(variants));

        generator.registerParentedItemModel(block, cardinalModelId);
    }

    private static Identifier createChairModel(BlockStateModelGenerator generator, Block block, String texturePath, String variant, Model model) {
        String blockName = getBlockName(block);
        String modelPath = "block/" + blockName + "/" + variant;
        Identifier modelId = WesterosBlocks.id(modelPath);

        TextureMap textureMap = new TextureMap()
                .put(TextureKey.ALL, createBlockIdentifier(texturePath))
                .put(TextureKey.PARTICLE, createBlockIdentifier(texturePath));

        model.upload(modelId, textureMap, generator.modelCollector);

        return modelId;
    }
}