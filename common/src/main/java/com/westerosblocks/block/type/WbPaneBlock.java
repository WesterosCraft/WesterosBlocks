package com.westerosblocks.block.type;

import com.westerosblocks.block.Traits;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluids;

/**
 * Block type {@code pane}: a vanilla glass pane or iron bars. With {@code unconnect} in its
 * definition it carries an {@code unconnect} property; while that is true the pane keeps its
 * arms as they are instead of reshaping to its neighbours.
 */
public class WbPaneBlock extends IronBarsBlock {
    private final BlockDefinition definition;
    private final Traits traits;

    public WbPaneBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.traits = Traits.of(definition).unconnect().build();
        super(properties);
        registerDefaultState(traits.defaults(defaultBlockState()));
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        traits.addTo(builder);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighbourPos, BlockState neighbourState,
                                     RandomSource random) {
        if (traits.isUnconnected(state)) {
            if (state.getValue(WATERLOGGED)) {
                ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
            }
            return state;
        }
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbourState, random);
    }
}
