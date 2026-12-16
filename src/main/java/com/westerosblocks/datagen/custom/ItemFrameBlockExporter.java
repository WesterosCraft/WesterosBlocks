package com.westerosblocks.datagen.custom;

import com.westerosblocks.data.BlockDefinition;
import net.minecraft.block.Block;
import net.minecraft.data.client.*;
import net.minecraft.util.Identifier;

import java.util.Optional;

/**
 * Item frame blocks draw nothing themselves (render type INVISIBLE); the model only gives
 * the break particle. The item uses the vanilla item frame icon.
 */
public class ItemFrameBlockExporter extends BaseBlockExporter {
    private static final Model PARTICLE_ONLY = new Model(Optional.empty(), Optional.empty(), TextureKey.PARTICLE);

    public static void registerCustomItemFrameBlock(BlockStateModelGenerator generator, Block block, BlockDefinition definition) {
        String[] textures = definition.getTexturesAsArray();
        Identifier particle = textures.length > 0 ? createBlockIdentifier(textures[0]) : Identifier.ofVanilla("block/birch_planks");
        Identifier model = PARTICLE_ONLY.upload(createModelId(block), TextureMap.particle(particle), generator.modelCollector);
        generator.blockStateCollector.accept(VariantsBlockStateSupplier.create(block, BlockStateVariant.create().put(VariantSettings.MODEL, model)));
        Models.GENERATED.upload(ModelIds.getItemModelId(block.asItem()), TextureMap.layer0(Identifier.ofVanilla("item/item_frame")), generator.modelCollector);
    }
}
