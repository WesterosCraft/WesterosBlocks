package com.westerosblocks.block.type;

import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;

/**
 * Block type {@code flowerpot}: a flower pot whose plant is part of its model. To the game
 * it is an empty pot, as in the 1.21.1 mod.
 */
public class WbFlowerPotBlock extends FlowerPotBlock {
    private final BlockDefinition definition;

    public WbFlowerPotBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        super(Blocks.AIR, properties);
    }

    public BlockDefinition definition() {
        return definition;
    }
}
