package com.westerosblocks.datagen.custom;

import com.westerosblocks.block.custom.WCTableBlock;
import com.westerosblocks.data.BlockDefinition;
import com.westerosblocks.datagen.ModModels;
import com.westerosblocks.datagen.ModTextureKey;
import net.minecraft.block.Block;
import net.minecraft.data.client.*;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;

import java.util.List;

/**
 * Exporter for WCTableBlock — generates blockstate and model JSON files for
 * table blocks with connection-based model variants.
 */
public class TableBlockExporter extends BaseBlockExporter {

    public static void registerCustomTableBlock(BlockStateModelGenerator generator, Block block, BlockDefinition definition) {
        List<String> textureList = definition.getTextures();
        String texturePath = (textureList != null && !textureList.isEmpty()) ? textureList.get(0) : "missingno";

        registerCustomTableBlock(generator, block, texturePath, texturePath);
    }

    private static void registerCustomTableBlock(BlockStateModelGenerator generator, Block block, String texturePath, String particleTexture) {
        String blockName = getBlockName(block);

        // Use ModTextureKey.TABLE and TextureKey.PARTICLE
        TextureMap textureMap = new TextureMap()
                .put(ModTextureKey.TABLE, createBlockIdentifier(texturePath))
                .put(TextureKey.PARTICLE, createBlockIdentifier(particleTexture));

        // Upload model variants with texture mappings
        Identifier singleModelId = ModModels.TABLE_SINGLE.upload(createNestedModelId(block, "single"), textureMap, generator.modelCollector);
        Identifier leftModelId = ModModels.TABLE_LEFT.upload(createNestedModelId(block, "left"), textureMap, generator.modelCollector);
        Identifier rightModelId = ModModels.TABLE_RIGHT.upload(createNestedModelId(block, "right"), textureMap, generator.modelCollector);
        Identifier middleModelId = ModModels.TABLE_MIDDLE.upload(createNestedModelId(block, "middle"), textureMap, generator.modelCollector);

        generator.blockStateCollector.accept(new BlockStateSupplier() {
            @Override public Block getBlock() { return block; }
            @Override public com.google.gson.JsonElement get() {
                com.google.gson.JsonObject variants = new com.google.gson.JsonObject();
                for (net.minecraft.block.BlockState s : block.getStateManager().getStates()) {
                    Direction f = s.get(WCTableBlock.FACING);
                    WCTableBlock.ConnectionType c = WCTableBlock.connectionOf(f, s.get(WCTableBlock.N), s.get(WCTableBlock.E), s.get(WCTableBlock.S), s.get(WCTableBlock.W));
                    String key = "east=" + s.get(WCTableBlock.E) + ",facing=" + f.asString() + ",north=" + s.get(WCTableBlock.N) + ",south=" + s.get(WCTableBlock.S) + ",west=" + s.get(WCTableBlock.W);
                    variants.add(key, BlockStateVariant.create().put(VariantSettings.MODEL, switch (c) { case SINGLE -> singleModelId; case LEFT -> leftModelId; case RIGHT -> rightModelId; case MIDDLE -> middleModelId; })
                            .put(VariantSettings.Y, toYRotation(getFacingSouthDefaultRotation(f))).get());
                }
                com.google.gson.JsonObject json = new com.google.gson.JsonObject();
                json.add("variants", variants);
                return json;
            }
        });

        // Register item model (uses single variant)
        registerParentedItemModel(generator, block, singleModelId);
    }

}
