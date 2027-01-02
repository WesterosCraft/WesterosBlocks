package com.westerosblocks.block.type;

import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The wall-mounted partner of a {@code torch} block. It has no item of its own. */
public class WbWallTorchBlock extends WallTorchBlock {
    private final BlockDefinition definition;
    private final boolean allowUnsupported;
    private final boolean noParticle;

    public WbWallTorchBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.allowUnsupported = definition.options().allowUnsupported();
        this.noParticle = definition.options().noParticle();
        super(ParticleTypes.FLAME, properties);
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!noParticle) {
            super.animateTick(state, level, pos, random);
        }
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return allowUnsupported || super.canSurvive(state, level, pos);
    }
}
