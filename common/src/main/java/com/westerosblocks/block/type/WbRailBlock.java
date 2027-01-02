package com.westerosblocks.block.type;

import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;

/**
 * Block type {@code rail}: a vanilla rail used for flat things that turn and climb like
 * track, such as carpets and chains. With {@code allowUnsupported} it needs no floor.
 */
public class WbRailBlock extends RailBlock {
    private final BlockDefinition definition;
    private final boolean allowUnsupported;

    public WbRailBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.allowUnsupported = definition.options().allowUnsupported();
        super(properties);
    }

    public static void settings(BlockDefinition definition, Properties properties) {
        properties.noOcclusion().noCollision();
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return allowUnsupported || super.canSurvive(state, level, pos);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation,
                                   boolean movedByPiston) {
        if (!allowUnsupported) {
            super.neighborChanged(state, level, pos, block, orientation, movedByPiston);
        } else if (!level.isClientSide() && level.getBlockState(pos).is(this)) {
            updateState(state, level, pos, block);
        }
    }
}
