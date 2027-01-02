package com.westerosblocks.block.type;

import com.mojang.math.OctahedralGroup;
import com.westerosblocks.block.Traits;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/**
 * Block type {@code stair}. It has the game's stair properties and shapes but is its own
 * class, for two reasons the map depends on: our stairs turn corners only with other
 * stairs of this mod, never with the game's, and a stair with {@code unconnect=true} keeps
 * its shape whatever is placed beside it.
 */
public class WbStairBlock extends Block implements SimpleWaterloggedBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
    public static final EnumProperty<StairsShape> SHAPE = BlockStateProperties.STAIRS_SHAPE;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private static final VoxelShape OUTER = Shapes.or(Block.column(16, 0, 8), Block.box(0, 8, 0, 8, 16, 8));
    private static final VoxelShape STRAIGHT = Shapes.or(OUTER, Shapes.rotate(OUTER, OctahedralGroup.BLOCK_ROT_Y_90));
    private static final VoxelShape INNER = Shapes.or(STRAIGHT, Shapes.rotate(STRAIGHT, OctahedralGroup.BLOCK_ROT_Y_90));
    private static final Map<Direction, VoxelShape> BOTTOM_OUTER = Shapes.rotateHorizontal(OUTER);
    private static final Map<Direction, VoxelShape> BOTTOM_STRAIGHT = Shapes.rotateHorizontal(STRAIGHT);
    private static final Map<Direction, VoxelShape> BOTTOM_INNER = Shapes.rotateHorizontal(INNER);
    private static final Map<Direction, VoxelShape> TOP_OUTER = Shapes.rotateHorizontal(OUTER, OctahedralGroup.INVERT_Y);
    private static final Map<Direction, VoxelShape> TOP_STRAIGHT = Shapes.rotateHorizontal(STRAIGHT, OctahedralGroup.INVERT_Y);
    private static final Map<Direction, VoxelShape> TOP_INNER = Shapes.rotateHorizontal(INNER, OctahedralGroup.INVERT_Y);

    private final BlockDefinition definition;
    private final Traits traits;

    public WbStairBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.traits = Traits.of(definition).unconnect().connectstate().state().build();
        super(properties);
        registerDefaultState(traits.defaults(defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(HALF, Half.BOTTOM)
                .setValue(SHAPE, StairsShape.STRAIGHT)
                .setValue(WATERLOGGED, false)));
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, SHAPE, WATERLOGGED);
        traits.addTo(builder);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean bottom = state.getValue(HALF) == Half.BOTTOM;
        Direction facing = state.getValue(FACING);
        return switch (state.getValue(SHAPE)) {
            case STRAIGHT -> (bottom ? BOTTOM_STRAIGHT : TOP_STRAIGHT).get(facing);
            case OUTER_LEFT -> (bottom ? BOTTOM_OUTER : TOP_OUTER).get(facing);
            case OUTER_RIGHT -> (bottom ? BOTTOM_OUTER : TOP_OUTER).get(facing.getClockWise());
            case INNER_RIGHT -> (bottom ? BOTTOM_INNER : TOP_INNER).get(facing);
            case INNER_LEFT -> (bottom ? BOTTOM_INNER : TOP_INNER).get(facing.getCounterClockWise());
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        BlockPos pos = context.getClickedPos();
        boolean top = face == Direction.DOWN
                || (face != Direction.UP && context.getClickLocation().y - pos.getY() > 0.5);
        BlockState state = defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection())
                .setValue(HALF, top ? Half.TOP : Half.BOTTOM)
                .setValue(WATERLOGGED, context.getLevel().getFluidState(pos).is(Fluids.WATER));
        return state.setValue(SHAPE, shapeFor(state, context.getLevel(), pos));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighbourPos, BlockState neighbourState,
                                     RandomSource random) {
        if (state.getValue(WATERLOGGED)) {
            ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        if (traits.isUnconnected(state)) {
            return state;
        }
        return direction.getAxis().isHorizontal()
                ? state.setValue(SHAPE, shapeFor(state, level, pos))
                : super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbourState, random);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        return traits.use(state, level, pos, player);
    }

    private static StairsShape shapeFor(BlockState state, BlockGetter level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockState behind = level.getBlockState(pos.relative(facing));
        if (isOurStair(behind) && state.getValue(HALF) == behind.getValue(HALF)) {
            Direction behindFacing = behind.getValue(FACING);
            if (behindFacing.getAxis() != facing.getAxis() && canTurn(state, level, pos, behindFacing.getOpposite())) {
                return behindFacing == facing.getCounterClockWise() ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
            }
        }
        BlockState front = level.getBlockState(pos.relative(facing.getOpposite()));
        if (isOurStair(front) && state.getValue(HALF) == front.getValue(HALF)) {
            Direction frontFacing = front.getValue(FACING);
            if (frontFacing.getAxis() != facing.getAxis() && canTurn(state, level, pos, frontFacing)) {
                return frontFacing == facing.getCounterClockWise() ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
            }
        }
        return StairsShape.STRAIGHT;
    }

    private static boolean canTurn(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        BlockState neighbour = level.getBlockState(pos.relative(side));
        return !isOurStair(neighbour)
                || neighbour.getValue(FACING) != state.getValue(FACING)
                || neighbour.getValue(HALF) != state.getValue(HALF);
    }

    private static boolean isOurStair(BlockState state) {
        return state.getBlock() instanceof WbStairBlock;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) {
            return state;
        }
        StairsShape shape = switch (state.getValue(SHAPE)) {
            case INNER_LEFT -> StairsShape.INNER_RIGHT;
            case INNER_RIGHT -> StairsShape.INNER_LEFT;
            case OUTER_LEFT -> StairsShape.OUTER_RIGHT;
            case OUTER_RIGHT -> StairsShape.OUTER_LEFT;
            case STRAIGHT -> StairsShape.STRAIGHT;
        };
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING))).setValue(SHAPE, shape);
    }
}
