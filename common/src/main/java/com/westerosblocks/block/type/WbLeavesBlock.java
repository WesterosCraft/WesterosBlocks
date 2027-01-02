package com.westerosblocks.block.type;

import com.mojang.serialization.MapCodec;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;

/**
 * Block type {@code leaves}: the game's leaves, without falling-leaf particles. The default
 * state is kept as in the 1.21.1 mod: {@code persistent} is false for {@code noDecay}
 * blocks and true for the others. Leaves a player places are always persistent.
 */
public class WbLeavesBlock extends LeavesBlock {
    private final BlockDefinition definition;

    public WbLeavesBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        super(0.0F, properties);
        registerDefaultState(defaultBlockState()
                .setValue(DISTANCE, 7)
                .setValue(PERSISTENT, !definition.options().noDecay()));
    }

    public static void settings(BlockDefinition definition, Properties properties) {
        properties.noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false);
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    public MapCodec<? extends LeavesBlock> codec() {
        return MapCodec.unit(this);
    }

    @Override
    protected void spawnFallingLeavesParticle(Level level, BlockPos pos, RandomSource random) {
    }
}
