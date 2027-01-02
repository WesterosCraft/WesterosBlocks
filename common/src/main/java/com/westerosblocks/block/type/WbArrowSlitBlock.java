package com.westerosblocks.block.type;

import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Block type {@code arrow-slit}: a wall piece with a vertical slit. {@code up} and
 * {@code down} say whether another arrow slit of the same kind is above or below, so a stack
 * reads as one tall slit.
 */
public class WbArrowSlitBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;

    private static final VoxelShape SILL = Block.box(0, 0, 0, 16, 3, 16);
    private static final VoxelShape LINTEL = Block.box(0, 13, 0, 16, 16, 16);
    private static final VoxelShape SIDES_NORTH_SOUTH =
            Shapes.or(Block.box(0, 0, 0, 6, 16, 13), Block.box(10, 0, 0, 16, 16, 13));
    private static final VoxelShape SIDES_EAST_WEST =
            Shapes.or(Block.box(3, 0, 0, 13, 16, 6), Block.box(3, 0, 10, 13, 16, 16));

    private final BlockDefinition definition;

    public WbArrowSlitBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(FACING, Direction.NORTH).setValue(UP, false).setValue(DOWN, false));
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, UP, DOWN);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighbourPos, BlockState neighbourState,
                                     RandomSource random) {
        if (direction == Direction.UP) {
            return state.setValue(UP, neighbourState.is(this));
        }
        return direction == Direction.DOWN ? state.setValue(DOWN, neighbourState.is(this)) : state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(UP, context.getLevel().getBlockState(pos.above()).is(this))
                .setValue(DOWN, context.getLevel().getBlockState(pos.below()).is(this));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = state.getValue(FACING).getAxis() == Direction.Axis.Z ? SIDES_NORTH_SOUTH : SIDES_EAST_WEST;
        if (!state.getValue(DOWN)) {
            shape = Shapes.or(shape, SILL);
        }
        return state.getValue(UP) ? shape : Shapes.or(shape, LINTEL);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }
}
