package com.westerosblocks.block.type;

import com.westerosblocks.definition.BlockDefinition;

/** Block type {@code crop}: a plant drawn as a square of four planes, as vanilla wheat. */
public class WbCropBlock extends WbPlantBlock {
    public WbCropBlock(BlockDefinition definition, Properties properties) {
        super(definition, properties);
    }

    public static void settings(BlockDefinition definition, Properties properties) {
        WbPlantBlock.settings(definition, properties);
        properties.noOcclusion();
    }
}
