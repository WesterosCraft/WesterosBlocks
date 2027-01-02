package com.westerosblocks.block.type;

import com.westerosblocks.block.entity.WbBigDoorBlockEntity;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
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
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * Block type {@code bigdoor}: a double door three blocks wide and three tall, made of nine
 * blocks that open, close and break together. It is placed by its bottom centre block, which
 * holds the swing (see {@link WbBigDoorBlockEntity}) and is the one block the door is drawn
 * from. Open, each leaf stands along the side of the doorway, one block out in the direction
 * the door faces, and the centre column is empty. With {@code locked} a click does nothing.
 */
public class WbBigDoorBlock extends Block implements EntityBlock {
    /** One of the door's nine blocks, named as a player facing the door's way sees them. */
    public enum Part implements StringRepresentable {
        BOTTOM_LEFT("bottom_left", 0, 0),
        BOTTOM_CENTER("bottom_center", 1, 0),
        BOTTOM_RIGHT("bottom_right", 2, 0),
        MIDDLE_LEFT("middle_left", 0, 1),
        MIDDLE_CENTER("middle_center", 1, 1),
        MIDDLE_RIGHT("middle_right", 2, 1),
        TOP_LEFT("top_left", 0, 2),
        TOP_CENTER("top_center", 1, 2),
        TOP_RIGHT("top_right", 2, 2);

        private final String name;
        private final int column;
        private final int row;

        Part(String name, int column, int row) {
            this.name = name;
            this.column = column;
            this.row = row;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        /** Where this part is, counted from the bottom centre block of a door facing {@code facing}. */
        BlockPos from(BlockPos origin, Direction facing) {
            return origin.relative(facing.getCounterClockWise(), 1 - column).above(row);
        }

        /** The side of the doorway this part's leaf stands along when open, or null for the centre column. */
        Direction leafSide(Direction facing) {
            return column == 0 ? facing.getCounterClockWise() : column == 2 ? facing.getClockWise() : null;
        }
    }

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);

    private static final Map<Direction, VoxelShape> CLOSED = new EnumMap<>(Map.of(
            Direction.NORTH, Block.box(0, 0, 0, 16, 16, 3),
            Direction.SOUTH, Block.box(0, 0, 13, 16, 16, 16),
            Direction.WEST, Block.box(0, 0, 0, 3, 16, 16),
            Direction.EAST, Block.box(13, 0, 0, 16, 16, 16)));
    /** Set while a broken door takes its other blocks away, so that they do not answer each other. */
    private static final ThreadLocal<Boolean> REMOVING = ThreadLocal.withInitial(() -> false);

    private final BlockDefinition definition;
    private final boolean locked;

    public WbBigDoorBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.locked = definition.options().locked();
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(OPEN, false)
                .setValue(PART, Part.BOTTOM_CENTER));
    }

    public static void settings(BlockDefinition definition, Properties properties) {
        properties.noOcclusion().pushReaction(PushReaction.BLOCK);
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, PART);
    }

    private static BlockPos origin(BlockPos pos, BlockState state) {
        BlockPos offset = state.getValue(PART).from(BlockPos.ZERO, state.getValue(FACING));
        return pos.subtract(offset);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        if (!state.getValue(OPEN)) {
            return CLOSED.get(facing);
        }
        Direction side = state.getValue(PART).leafSide(facing);
        return side == null ? Shapes.empty() : openLeaf(side, facing);
    }

    /** An open leaf: three wide along {@code side}, reaching one block out of its own block the way the door faces. */
    private static VoxelShape openLeaf(Direction side, Direction facing) {
        double minX = 0, minZ = 0, maxX = 16, maxZ = 16;
        switch (side) {
            case NORTH -> maxZ = 3;
            case SOUTH -> minZ = 13;
            case WEST -> maxX = 3;
            default -> minX = 13;
        }
        switch (facing) {
            case NORTH -> { minZ = -16; maxZ = 3; }
            case SOUTH -> { minZ = 13; maxZ = 32; }
            case WEST -> { minX = -16; maxX = 3; }
            default -> { minX = 13; maxX = 32; }
        }
        return Block.box(minX, 0, minZ, maxX, 16, maxZ);
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        Level level = context.getLevel();
        for (Part part : Part.values()) {
            BlockPos at = part.from(context.getClickedPos(), facing);
            if (!level.getBlockState(at).canBeReplaced(context) || !level.getWorldBorder().isWithinBounds(at)) {
                return null;
            }
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level.isClientSide()) {
            return;
        }
        for (Part part : Part.values()) {
            if (part != Part.BOTTOM_CENTER) {
                level.setBlock(part.from(pos, state.getValue(FACING)), state.setValue(PART, part), Block.UPDATE_ALL);
            }
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            REMOVING.set(true);
            try {
                BlockPos origin = origin(pos, state);
                for (Part part : Part.values()) {
                    BlockPos at = part.from(origin, state.getValue(FACING));
                    BlockState there = level.getBlockState(at);
                    if (!at.equals(pos) && there.is(this)) {
                        level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                        level.levelEvent(player, 2001, at, Block.getId(there));
                    }
                }
            } finally {
                REMOVING.set(false);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** A door that loses one of its blocks any other way goes with it. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighbourPos, BlockState neighbour,
                                     RandomSource random) {
        if (!REMOVING.get() && !neighbour.is(this)) {
            BlockPos origin = origin(pos, state);
            for (Part part : Part.values()) {
                if (part.from(origin, state.getValue(FACING)).equals(neighbourPos)) {
                    return Blocks.AIR.defaultBlockState();
                }
            }
        }
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbour, random);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (locked) {
            return InteractionResult.PASS;
        }
        boolean opening = !state.getValue(OPEN);
        BlockPos origin = origin(pos, state);
        Direction facing = state.getValue(FACING);
        if (opening && !roomToSwing(level, origin, facing)) {
            level.playSound(player, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.4F, 0.6F);
            return InteractionResult.FAIL;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(origin) instanceof WbBigDoorBlockEntity door) {
            door.startSwing(player, opening);
        }
        for (Part part : Part.values()) {
            BlockPos at = part.from(origin, facing);
            BlockState there = level.getBlockState(at);
            if (there.is(this)) {
                level.setBlock(at, there.setValue(OPEN, opening), Block.UPDATE_CLIENTS);
            }
        }
        return InteractionResult.CONSUME;
    }

    /** Whether nothing solid stands where the open leaves will be. */
    private boolean roomToSwing(Level level, BlockPos origin, Direction facing) {
        for (Part part : Part.values()) {
            if (part.leafSide(facing) == null) {
                continue;
            }
            BlockPos ahead = part.from(origin, facing).relative(facing);
            BlockState there = level.getBlockState(ahead);
            if (!there.is(this) && !there.getCollisionShape(level, ahead).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == Part.BOTTOM_CENTER ? new WbBigDoorBlockEntity(definition, pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof WbBigDoorBlockEntity door) {
                WbBigDoorBlockEntity.serverTick(tickLevel, pos, tickState, door);
            }
        };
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
