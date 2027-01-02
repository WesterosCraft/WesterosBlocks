package com.westerosblocks.block.type;

import com.mojang.serialization.MapCodec;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Block type {@code sand}: a full block that falls when nothing holds it up. */
public class WbSandBlock extends FallingBlock {
    /** The colour of the dust that trickles from under sand with nothing below it. */
    private static final int DUST_COLOR = 14406560;

    private final BlockDefinition definition;

    public WbSandBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        super(properties);
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    protected MapCodec<? extends FallingBlock> codec() {
        return MapCodec.unit(this);
    }

    @Override
    public int getDustColor(BlockState state, BlockGetter level, BlockPos pos) {
        return DUST_COLOR;
    }
}
