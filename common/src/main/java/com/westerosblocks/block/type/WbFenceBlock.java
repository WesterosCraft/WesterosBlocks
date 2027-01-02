package com.westerosblocks.block.type;

import com.westerosblocks.block.Traits;
import com.westerosblocks.block.WbProperties;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Block type {@code fence}: the game's fence. With {@code unconnect} a builder can freeze a
 * fence so it neither changes with its neighbours nor is joined by them; a definition may
 * make that the state fences are placed in. Supports {@code state}.
 */
public class WbFenceBlock extends FenceBlock {
    private final BlockDefinition definition;
    private final Traits traits;

    public WbFenceBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.traits = Traits.of(definition).unconnectWithDefault().state().build();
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
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return traits.hasUnconnect() && traits.unconnectDefault()
                ? defaultBlockState()
                : super.getStateForPlacement(context);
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

    @Override
    public boolean connectsTo(BlockState state, boolean faceSolid, Direction direction) {
        boolean sameFence = state.is(BlockTags.FENCES)
                && state.is(BlockTags.WOODEN_FENCES) == defaultBlockState().is(BlockTags.WOODEN_FENCES)
                && !(state.hasProperty(WbProperties.UNCONNECT) && state.getValue(WbProperties.UNCONNECT));
        boolean gate = state.getBlock() instanceof FenceGateBlock
                && FenceGateBlock.connectsToDirection(state, direction);
        return (!isExceptionForConnection(state) && faceSolid) || sameFence || gate;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        return traits.use(state, level, pos, player);
    }
}
