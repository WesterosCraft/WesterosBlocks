package com.westerosblocks.block.type;

import com.westerosblocks.block.Traits;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.Map;

/**
 * Block type {@code balcony}: a railing on any of the four sides of its block. Using another
 * balcony item on it adds the railing on the side clicked. A railing hangs just outside the
 * block unless {@code wall} is set, which happens when a railing has a solid block behind it;
 * then it is drawn inside. It can hold water.
 */
public class WbBalconyBlock extends Block implements SimpleWaterloggedBlock {
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final BooleanProperty WALL = BooleanProperty.create("wall");
    private static final Map<Direction, BooleanProperty> SIDES = Map.of(
            Direction.NORTH, NORTH, Direction.SOUTH, SOUTH, Direction.EAST, EAST, Direction.WEST, WEST);
    /** In the order the shapes are joined: north, south, east, west. */
    private static final List<Direction> ORDER = List.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST);

    private static final VoxelShape[] OUTSIDE = shapes(Block.box(0, 0, -2, 16, 14, 0), Block.box(0, 0, 16, 16, 14, 18),
            Block.box(16, 0, 0, 18, 14, 16), Block.box(-2, 0, 0, 0, 14, 16));
    private static final VoxelShape[] INSIDE = shapes(Block.box(0, 0, 0, 16, 14, 2), Block.box(0, 0, 14, 16, 14, 16),
            Block.box(14, 0, 0, 16, 14, 16), Block.box(0, 0, 0, 2, 14, 16));

    private final BlockDefinition definition;
    private final Traits traits;

    public WbBalconyBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.traits = Traits.of(definition).state().build();
        super(properties);
        registerDefaultState(traits.defaults(defaultBlockState()
                .setValue(NORTH, false).setValue(SOUTH, false).setValue(EAST, false).setValue(WEST, false)
                .setValue(WALL, false).setValue(WATERLOGGED, false)));
    }

    public BlockDefinition definition() {
        return definition;
    }

    private static VoxelShape[] shapes(VoxelShape... sides) {
        VoxelShape[] out = new VoxelShape[16];
        for (int i = 0; i < 16; i++) {
            VoxelShape shape = Shapes.empty();
            for (int side = 0; side < 4; side++) {
                if ((i >> side & 1) == 1) {
                    shape = Shapes.or(shape, sides[side]);
                }
            }
            out[i] = shape;
        }
        return out;
    }

    private static int index(BlockState state) {
        int index = 0;
        for (int side = 0; side < 4; side++) {
            if (state.getValue(SIDES.get(ORDER.get(side)))) {
                index |= 1 << side;
            }
        }
        return index;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, SOUTH, EAST, WEST, WALL, WATERLOGGED);
        traits.addTo(builder);
    }

    private static boolean solidBehind(BlockGetter level, BlockPos pos, Direction side) {
        BlockPos behind = pos.relative(side);
        return level.getBlockState(behind).isFaceSturdy(level, behind, side.getOpposite());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getHorizontalDirection();
        BlockPos pos = context.getClickedPos();
        return defaultBlockState()
                .setValue(SIDES.get(side), true)
                .setValue(WATERLOGGED, context.getLevel().getFluidState(pos).is(Fluids.WATER))
                .setValue(WALL, solidBehind(context.getLevel(), pos, side));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (state.getValue(WALL) ? INSIDE : OUTSIDE)[index(state)];
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                           CollisionContext context) {
        return INSIDE[index(state)];
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return Shapes.empty();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        InteractionResult toggled = traits.use(state, level, pos, player);
        if (toggled != InteractionResult.PASS) {
            return toggled;
        }
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof WbBalconyBlock)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BooleanProperty side = SIDES.get(clickedSide(hit, pos));
        if (state.getValue(side)) {
            return InteractionResult.PASS;
        }
        BlockState added = state.setValue(side, true);
        boolean wall = false;
        for (Direction direction : ORDER) {
            wall |= added.getValue(SIDES.get(direction)) && solidBehind(level, pos, direction);
        }
        level.setBlock(pos, added.setValue(WALL, wall), Block.UPDATE_ALL);
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    /** The side clicked, or for a click on the top or bottom the side nearest the click. */
    private static Direction clickedSide(BlockHitResult hit, BlockPos pos) {
        if (hit.getDirection().getAxis().isHorizontal()) {
            return hit.getDirection();
        }
        Vec3 local = hit.getLocation().subtract(Vec3.atLowerCornerOf(pos));
        double north = local.z;
        double south = 1 - local.z;
        double west = local.x;
        double east = 1 - local.x;
        double nearest = Math.min(Math.min(north, south), Math.min(west, east));
        if (nearest == north) {
            return Direction.NORTH;
        }
        if (nearest == south) {
            return Direction.SOUTH;
        }
        return nearest == west ? Direction.WEST : Direction.EAST;
    }

    /** A balcony with several railings gives back one item for each railing after the first. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && !player.isCreative()) {
            for (int extra = Integer.bitCount(index(state)) - 1; extra > 0; extra--) {
                level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        new ItemStack(this)));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighbourPos, BlockState neighbourState,
                                     RandomSource random) {
        if (state.getValue(WATERLOGGED)) {
            ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return state;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState out = state;
        for (Direction side : ORDER) {
            out = out.setValue(SIDES.get(rotation.rotate(side)), state.getValue(SIDES.get(side)));
        }
        return out;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState out = state;
        for (Direction side : ORDER) {
            out = out.setValue(SIDES.get(mirror.mirror(side)), state.getValue(SIDES.get(side)));
        }
        return out;
    }
}
