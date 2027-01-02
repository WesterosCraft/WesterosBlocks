package com.westerosblocks.block.type;

import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.world.level.block.SoulSandBlock;

/** Block type {@code soul-sand}: the game's soul sand, which you sink into a little. */
public class WbSoulSandBlock extends SoulSandBlock {
    private final BlockDefinition definition;

    public WbSoulSandBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        super(properties);
    }

    public BlockDefinition definition() {
        return definition;
    }
}
