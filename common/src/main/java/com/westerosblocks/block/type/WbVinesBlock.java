package com.westerosblocks.block.type;

import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.HashMap;
import java.util.Map;

/**
 * Block type {@code vines}: a vanilla vine that can also cover the bottom of its block
 * ({@code hasDown}) and hold water. With {@code allowUnsupported} a face stays with nothing
 * behind it. It never grows.
 */
public class WbVinesBlock extends VineBlock implements SimpleWaterloggedBlock {
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private static final Map<BooleanProperty, VoxelShape> FACES = Map.of(
            UP, Block.box(0, 15, 0, 16, 16, 16),
            DOWN, Block.box(0, 0, 0, 16, 1, 16),
            WEST, Block.box(0, 0, 0, 1, 16, 16),
            EAST, Block.box(15, 0, 0, 16, 16, 16),
            NORTH, Block.box(0, 0, 0, 16, 16, 1),
            SOUTH, Block.box(0, 0, 15, 16, 16, 16));
    private static final BooleanProperty[] FACE_ORDER = {UP, DOWN, NORTH, SOUTH, EAST, WEST};

    private final BlockDefinition definition;
    private final boolean allowUnsupported;
    private final boolean hasDown;
    private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

    public WbVinesBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.allowUnsupported = definition.options().allowUnsupported();
        this.hasDown = definition.options().hasDown();
        super(properties);
        registerDefaultState(defaultBlockState().setValue(DOWN, false).setValue(WATERLOGGED, false));
        for (BlockState state : getStateDefinition().getPossibleStates()) {
            VoxelShape shape = Shapes.empty();
            for (BooleanProperty face : FACE_ORDER) {
                if (state.getValue(face)) {
                    shape = Shapes.or(shape, FACES.get(face));
                }
            }
            shapes.put(state, shape);
        }
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(DOWN, WATERLOGGED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state);
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return allowUnsupported || hasFaces(supported(state, level, pos));
    }

    private boolean hasFaces(BlockState state) {
        for (BooleanProperty face : PROPERTY_BY_DIRECTION.values()) {
            if (state.getValue(face)) {
                return true;
            }
        }
        return hasDown && state.getValue(DOWN);
    }

    /** Whether a face on {@code direction} has something to hold on to. */
    private boolean canHold(BlockGetter level, BlockPos pos, Direction direction) {
        if (direction == Direction.DOWN && !hasDown) {
            return false;
        }
        if (allowUnsupported || isAcceptableNeighbour(level, pos.relative(direction), direction)) {
            return true;
        }
        if (direction.getAxis() == Direction.Axis.Y) {
            return false;
        }
        BlockState above = level.getBlockState(pos.above());
        return above.is(this) && above.getValue(PROPERTY_BY_DIRECTION.get(direction));
    }

    /** The state with every face that has lost its hold removed. */
    private BlockState supported(BlockState state, BlockGetter level, BlockPos pos) {
        if (allowUnsupported) {
            return state;
        }
        if (state.getValue(UP)) {
            state = state.setValue(UP, isAcceptableNeighbour(level, pos.above(), Direction.DOWN));
        }
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BooleanProperty face = PROPERTY_BY_DIRECTION.get(direction);
            if (state.getValue(face)) {
                state = state.setValue(face, canHold(level, pos, direction));
            }
        }
        if (hasDown && state.getValue(DOWN)) {
            state = state.setValue(DOWN, canHold(level, pos, Direction.DOWN));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighbourPos, BlockState neighbourState,
                                     RandomSource random) {
        if (state.getValue(WATERLOGGED)) {
            ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        if (direction == Direction.DOWN && !hasDown) {
            return state;
        }
        BlockState kept = supported(state, level, pos);
        return hasFaces(kept) ? kept : Blocks.AIR.defaultBlockState();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        BlockState existing = context.getLevel().getBlockState(pos);
        boolean adding = existing.is(this);
        BlockState state = (adding ? existing : defaultBlockState())
                .setValue(WATERLOGGED, context.getLevel().getFluidState(pos).is(FluidTags.WATER));
        for (Direction direction : context.getNearestLookingDirections()) {
            if (direction == Direction.DOWN && !hasDown) {
                continue;
            }
            BooleanProperty face = direction == Direction.DOWN ? DOWN : PROPERTY_BY_DIRECTION.get(direction);
            if (face != null && !(adding && existing.getValue(face))
                    && canHold(context.getLevel(), pos, direction)) {
                return state.setValue(face, true);
            }
        }
        return adding ? state : null;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type == PathComputationType.WATER && state.getFluidState().is(FluidTags.WATER);
    }
}
