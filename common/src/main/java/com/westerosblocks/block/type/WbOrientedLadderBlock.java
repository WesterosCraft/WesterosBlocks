package com.westerosblocks.block.type;

import com.westerosblocks.block.CreativeToggle;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/**
 * Block type {@code oriented_ladder}: a ladder that hangs on a wall or stands on the floor.
 * {@code rotated} is its second form: lying flat when on the floor. A creative player with
 * an empty hand switches it when the definition has {@code toggleOnUse}.
 */
public class WbOrientedLadderBlock extends Block implements SimpleWaterloggedBlock {
    public static final EnumProperty<AttachFace> FACE =
            EnumProperty.create("face", AttachFace.class, AttachFace.FLOOR, AttachFace.WALL);
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ROTATED = BooleanProperty.create("rotated");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private static final VoxelShape FLOOR_FLAT = Block.box(0, 0, 0, 16, 3, 16);
    private static final VoxelShape FLOOR_UPRIGHT_NS = Block.box(0, 0, 6.5, 16, 16, 9.5);
    private static final VoxelShape FLOOR_UPRIGHT_EW = Block.box(6.5, 0, 0, 9.5, 16, 16);
    /** On a wall: the slab against the block behind the ladder, by the way the ladder faces. */
    private static final Map<Direction, VoxelShape> WALL = Map.of(
            Direction.SOUTH, Block.box(0, 0, 0, 16, 16, 3),
            Direction.WEST, Block.box(13, 0, 0, 16, 16, 16),
            Direction.NORTH, Block.box(0, 0, 13, 16, 16, 16),
            Direction.EAST, Block.box(0, 0, 0, 3, 16, 16));

    private final BlockDefinition definition;
    private final boolean allowUnsupported;
    private final boolean toggleOnUse;

    public WbOrientedLadderBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.allowUnsupported = definition.options().allowUnsupported();
        this.toggleOnUse = definition.options().toggleOnUse();
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(FACE, AttachFace.WALL)
                .setValue(FACING, Direction.NORTH)
                .setValue(ROTATED, false)
                .setValue(WATERLOGGED, false));
    }

    public static void settings(BlockDefinition definition, Properties properties) {
        properties.noOcclusion();
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACE, FACING, ROTATED, WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        LevelReader level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState base = defaultBlockState()
                .setValue(WATERLOGGED, level.getFluidState(pos).is(Fluids.WATER));
        BlockState floor = base.setValue(FACE, AttachFace.FLOOR)
                .setValue(FACING, context.getHorizontalDirection().getOpposite());
        if (context.getClickedFace() == Direction.UP && floor.canSurvive(level, pos)) {
            return floor;
        }
        for (Direction direction : context.getNearestLookingDirections()) {
            if (direction.getAxis().isHorizontal()) {
                BlockState wall = base.setValue(FACE, AttachFace.WALL).setValue(FACING, direction.getOpposite());
                if (wall.canSurvive(level, pos)) {
                    return wall;
                }
            }
        }
        return floor.canSurvive(level, pos) ? floor : null;
    }

    /** The side the ladder leans on: the floor, or the wall behind it. */
    private static Direction support(BlockState state) {
        return state.getValue(FACE) == AttachFace.FLOOR ? Direction.DOWN : state.getValue(FACING).getOpposite();
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (allowUnsupported) {
            return true;
        }
        Direction support = support(state);
        BlockPos behind = pos.relative(support);
        return level.getBlockState(behind).isFaceSturdy(level, behind, support.getOpposite());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighbourPos, BlockState neighbourState,
                                     RandomSource random) {
        if (!allowUnsupported && direction == support(state) && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (state.getValue(WATERLOGGED)) {
            ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbourState, random);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        return toggleOnUse ? CreativeToggle.cycle(state, level, pos, player, ROTATED) : InteractionResult.PASS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(FACE) == AttachFace.FLOOR) {
            if (state.getValue(ROTATED)) {
                return FLOOR_FLAT;
            }
            return state.getValue(FACING).getAxis() == Direction.Axis.Z ? FLOOR_UPRIGHT_NS : FLOOR_UPRIGHT_EW;
        }
        return WALL.get(state.getValue(FACING));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
