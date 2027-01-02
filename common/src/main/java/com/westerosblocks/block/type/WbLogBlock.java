package com.westerosblocks.block.type;

import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.world.level.block.RotatedPillarBlock;

/** Block type {@code log}: a pillar that lies along the axis of the face it is placed on. */
public class WbLogBlock extends RotatedPillarBlock {
    private final BlockDefinition definition;

    public WbLogBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        super(properties);
    }

    public BlockDefinition definition() {
        return definition;
    }
}
