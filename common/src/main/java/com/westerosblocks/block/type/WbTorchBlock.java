package com.westerosblocks.block.type;

import com.westerosblocks.block.ModBlocks;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block type {@code torch}: a vanilla standing torch. Placed where a wall gives it a hold,
 * it becomes its wall-mounted partner block instead. {@code noParticle} stops the flame and
 * smoke; {@code allowUnsupported} lets it stand on nothing.
 */
public class WbTorchBlock extends TorchBlock {
    private final BlockDefinition definition;
    private final boolean allowUnsupported;
    private final boolean noParticle;

    public WbTorchBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.allowUnsupported = definition.options().allowUnsupported();
        this.noParticle = definition.options().noParticle();
        super(ParticleTypes.FLAME, properties);
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        for (Direction looking : context.getNearestLookingDirections()) {
            if (looking.getAxis().isHorizontal()) {
                BlockPos behind = pos.relative(looking.getOpposite());
                if (level.getBlockState(behind).isFaceSturdy(level, behind, looking)) {
                    return ModBlocks.companion(definition).defaultBlockState()
                            .setValue(WallTorchBlock.FACING, looking);
                }
            }
        }
        return super.getStateForPlacement(context);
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
