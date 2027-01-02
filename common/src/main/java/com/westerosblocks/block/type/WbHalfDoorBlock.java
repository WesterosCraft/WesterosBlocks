package com.westerosblocks.block.type;

import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Block type {@code halfdoor}: a door one block tall. It opens by hand (unless
 * {@code locked}) and by redstone, and hinges on the side a full door would.
 */
public class WbHalfDoorBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final EnumProperty<DoorHingeSide> HINGE = BlockStateProperties.DOOR_HINGE;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    /** A slab three pixels thick against each side of the block, named for the facing that shows it closed. */
    private static final VoxelShape NORTH = Block.box(0, 0, 13, 16, 16, 16);
    private static final VoxelShape SOUTH = Block.box(0, 0, 0, 16, 16, 3);
    private static final VoxelShape EAST = Block.box(0, 0, 0, 3, 16, 16);
    private static final VoxelShape WEST = Block.box(13, 0, 0, 16, 16, 16);

    private final BlockDefinition definition;
    private final boolean locked;
    private final boolean allowUnsupported;

    public WbHalfDoorBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.locked = definition.options().locked();
        this.allowUnsupported = definition.options().allowUnsupported();
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(OPEN, false)
                .setValue(HINGE, DoorHingeSide.LEFT)
                .setValue(POWERED, false));
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, HINGE, POWERED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean closed = !state.getValue(OPEN);
        boolean right = state.getValue(HINGE) == DoorHingeSide.RIGHT;
        return switch (state.getValue(FACING)) {
            case EAST -> closed ? EAST : right ? NORTH : SOUTH;
            case SOUTH -> closed ? SOUTH : right ? EAST : WEST;
            case WEST -> closed ? WEST : right ? SOUTH : NORTH;
            default -> closed ? NORTH : right ? WEST : EAST;
        };
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean powered = context.getLevel().hasNeighborSignal(context.getClickedPos());
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(HINGE, hinge(context))
                .setValue(POWERED, powered)
                .setValue(OPEN, powered);
    }

    /** The hinge goes next to a full block or away from a neighbouring half door, else where the player aimed. */
    private static DoorHingeSide hinge(BlockPlaceContext context) {
        BlockGetter level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction looking = context.getHorizontalDirection();
        BlockPos leftPos = pos.relative(looking.getCounterClockWise());
        BlockPos rightPos = pos.relative(looking.getClockWise());
        BlockState left = level.getBlockState(leftPos);
        BlockState right = level.getBlockState(rightPos);
        int solid = (left.isCollisionShapeFullBlock(level, leftPos) ? -1 : 0)
                + (right.isCollisionShapeFullBlock(level, rightPos) ? 1 : 0);
        boolean leftIsDoor = left.getBlock() instanceof WbHalfDoorBlock;
        boolean rightIsDoor = right.getBlock() instanceof WbHalfDoorBlock;
        if ((leftIsDoor && !rightIsDoor) || solid > 0) {
            return DoorHingeSide.RIGHT;
        }
        if ((rightIsDoor && !leftIsDoor) || solid < 0) {
            return DoorHingeSide.LEFT;
        }
        Vec3 hit = context.getClickLocation();
        double x = hit.x - pos.getX();
        double z = hit.z - pos.getZ();
        int dx = looking.getStepX();
        int dz = looking.getStepZ();
        return (dx >= 0 || z >= 0.5) && (dx <= 0 || z <= 0.5) && (dz >= 0 || x <= 0.5) && (dz <= 0 || x >= 0.5)
                ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (locked) {
            return InteractionResult.PASS;
        }
        BlockState toggled = state.cycle(OPEN);
        boolean open = toggled.getValue(OPEN);
        level.setBlock(pos, toggled, Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
        playSound(level, pos, open);
        level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
        return InteractionResult.SUCCESS;
    }

    private static void playSound(Level level, BlockPos pos, boolean open) {
        level.playSound(null, pos, open ? SoundEvents.WOODEN_DOOR_OPEN : SoundEvents.WOODEN_DOOR_CLOSE,
                SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.1F + 0.9F);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation,
                                   boolean movedByPiston) {
        boolean powered = level.hasNeighborSignal(pos);
        if (!state.is(block) && powered != state.getValue(POWERED)) {
            if (powered != state.getValue(OPEN)) {
                playSound(level, pos, powered);
                level.gameEvent(null, powered ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
            }
            level.setBlock(pos, state.setValue(POWERED, powered).setValue(OPEN, powered), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighbourPos, BlockState neighbourState,
                                     RandomSource random) {
        if (direction == Direction.DOWN && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbourState, random);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (allowUnsupported) {
            return true;
        }
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP, SupportType.RIGID);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return mirror == Mirror.NONE ? state : state.rotate(mirror.getRotation(state.getValue(FACING))).cycle(HINGE);
    }
}
