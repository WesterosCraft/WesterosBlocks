package com.westerosblocks.block.type;

import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/**
 * Block type {@code talldoor}: a door three blocks tall. The item places the bottom block,
 * which adds the two above it; the three open, close and break together. Redstone opens it.
 * With {@code locked} a click does nothing.
 */
public class WbTallDoorBlock extends Block {
    /** Which of the door's three blocks this is. */
    public enum Part implements StringRepresentable {
        BOTTOM("bottom"), MIDDLE("middle"), TOP("top");

        private final String name;

        Part(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final EnumProperty<DoorHingeSide> HINGE = BlockStateProperties.DOOR_HINGE;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);

    /** The door's leaf against each side of the block. */
    private static final Map<Direction, VoxelShape> LEAF = Map.of(
            Direction.NORTH, Block.box(0, 0, 0, 16, 16, 3),
            Direction.SOUTH, Block.box(0, 0, 13, 16, 16, 16),
            Direction.WEST, Block.box(0, 0, 0, 3, 16, 16),
            Direction.EAST, Block.box(13, 0, 0, 16, 16, 16));
    /** Set while a broken door removes its other blocks, so that they do not drop items. */
    private static final ThreadLocal<Boolean> REMOVING = ThreadLocal.withInitial(() -> false);

    private final BlockDefinition definition;
    private final boolean locked;

    public WbTallDoorBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.locked = definition.options().locked();
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(FACING, Direction.NORTH).setValue(OPEN, false).setValue(HINGE, DoorHingeSide.LEFT)
                .setValue(POWERED, false).setValue(PART, Part.BOTTOM));
    }

    public static void settings(BlockDefinition definition, Properties properties) {
        properties.noOcclusion().pushReaction(PushReaction.BLOCK);
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, HINGE, POWERED, PART);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type != PathComputationType.WATER && state.getValue(OPEN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        if (!state.getValue(OPEN)) {
            return LEAF.get(facing.getOpposite());
        }
        return LEAF.get(state.getValue(HINGE) == DoorHingeSide.LEFT
                ? facing.getCounterClockWise() : facing.getClockWise());
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    /** The position of the door's bottom block. */
    private static BlockPos bottom(BlockPos pos, BlockState state) {
        return pos.below(state.getValue(PART).ordinal());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        boolean powered = false;
        for (int row = 0; row < 3; row++) {
            BlockPos part = pos.above(row);
            if (!level.getBlockState(part).canBeReplaced(context) || !level.getWorldBorder().isWithinBounds(part)) {
                return null;
            }
            powered |= level.hasNeighborSignal(part);
        }
        Direction facing = context.getHorizontalDirection();
        return defaultBlockState()
                .setValue(FACING, facing)
                .setValue(OPEN, powered)
                .setValue(POWERED, powered)
                .setValue(HINGE, hinge(context, facing));
    }

    /** The hinge side, picked as a vanilla door picks it but looking at all three rows. */
    private DoorHingeSide hinge(BlockPlaceContext context, Direction facing) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction left = facing.getCounterClockWise();
        Direction right = facing.getClockWise();
        int score = 0;
        for (int row = 0; row < 3; row++) {
            BlockPos leftPos = pos.above(row).relative(left);
            BlockPos rightPos = pos.above(row).relative(right);
            if (level.getBlockState(leftPos).isCollisionShapeFullBlock(level, leftPos)) {
                score--;
            }
            if (level.getBlockState(rightPos).isCollisionShapeFullBlock(level, rightPos)) {
                score++;
            }
        }
        boolean leftIsDoor = isBottom(level.getBlockState(pos.relative(left)));
        boolean rightIsDoor = isBottom(level.getBlockState(pos.relative(right)));
        if ((leftIsDoor && !rightIsDoor) || score > 0) {
            return DoorHingeSide.RIGHT;
        }
        if ((rightIsDoor && !leftIsDoor) || score < 0) {
            return DoorHingeSide.LEFT;
        }
        int stepX = facing.getStepX();
        int stepZ = facing.getStepZ();
        double x = context.getClickLocation().x - pos.getX();
        double z = context.getClickLocation().z - pos.getZ();
        return (stepX >= 0 || !(z < 0.5)) && (stepX <= 0 || !(z > 0.5))
                && (stepZ >= 0 || !(x > 0.5)) && (stepZ <= 0 || !(x < 0.5))
                ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT;
    }

    private boolean isBottom(BlockState state) {
        return state.is(this) && state.getValue(PART) == Part.BOTTOM;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide()) {
            level.setBlock(pos.above(1), state.setValue(PART, Part.MIDDLE), Block.UPDATE_ALL);
            level.setBlock(pos.above(2), state.setValue(PART, Part.TOP), Block.UPDATE_ALL);
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            REMOVING.set(true);
            try {
                BlockPos bottom = bottom(pos, state);
                for (int row = 0; row < 3; row++) {
                    BlockPos part = bottom.above(row);
                    BlockState partState = level.getBlockState(part);
                    if (!part.equals(pos) && partState.is(this)) {
                        level.setBlock(part, Blocks.AIR.defaultBlockState(),
                                Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                        level.levelEvent(player, 2001, part, Block.getId(partState));
                    }
                }
            } finally {
                REMOVING.set(false);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighbourPos, BlockState neighbourState,
                                     RandomSource random) {
        if (!REMOVING.get() && direction.getAxis() == Direction.Axis.Y && !neighbourState.is(this)) {
            int row = neighbourPos.getY() - bottom(pos, state).getY();
            if (row >= 0 && row < 3) {
                return Blocks.AIR.defaultBlockState();
            }
        }
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbourState, random);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (locked) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        setOpen(level, bottom(pos, state), !state.getValue(OPEN), player);
        return InteractionResult.CONSUME;
    }

    private void setOpen(Level level, BlockPos bottom, boolean open, Player player) {
        for (int row = 0; row < 3; row++) {
            BlockPos part = bottom.above(row);
            BlockState partState = level.getBlockState(part);
            if (partState.is(this) && partState.getValue(OPEN) != open) {
                level.setBlock(part, partState.setValue(OPEN, open), Block.UPDATE_ALL);
            }
        }
        level.playSound(null, bottom, open ? BlockSetType.OAK.doorOpen() : BlockSetType.OAK.doorClose(),
                SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.1F + 0.9F);
        level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, bottom);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation,
                                   boolean movedByPiston) {
        if (level.isClientSide() || block == this) {
            return;
        }
        BlockPos bottom = bottom(pos, state);
        boolean powered = false;
        for (int row = 0; row < 3; row++) {
            powered |= level.hasNeighborSignal(bottom.above(row));
        }
        if (powered == state.getValue(POWERED)) {
            return;
        }
        if (powered != state.getValue(OPEN)) {
            setOpen(level, bottom, powered, null);
        }
        for (int row = 0; row < 3; row++) {
            BlockPos part = bottom.above(row);
            BlockState partState = level.getBlockState(part);
            if (partState.is(this)) {
                level.setBlock(part, partState.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return mirror == Mirror.NONE ? state
                : state.rotate(mirror.getRotation(state.getValue(FACING))).cycle(HINGE);
    }
}
