package com.westerosblocks.block.type;

import com.westerosblocks.block.Traits;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Block type {@code wall}: the game's wall with our own outline. A normal wall's sides are
 * a full block tall and a {@code wallSize: short} wall's are 13 pixels, where the game's
 * are 14; the post is always full height. Supports {@code unconnect}, {@code connectstate}
 * and {@code state}.
 */
public class WbWallBlock extends WallBlock {
    private static final VoxelShape[] NORMAL = shapes(16, 16, 16);
    private static final VoxelShape[] SHORT = shapes(16, 13, 16);
    /** One and a half blocks tall, so that nothing jumps over a wall. */
    private static final VoxelShape[] COLLISION = shapes(24, 24, 24);

    private final BlockDefinition definition;
    private final Traits traits;
    private final VoxelShape[] outline;

    public WbWallBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.traits = Traits.of(definition).unconnect().connectstate().state().toggleConnectstate().build();
        this.outline = "short".equals(definition.options().wallSize()) ? SHORT : NORMAL;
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
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return outline[index(state)];
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
                                           CollisionContext context) {
        return COLLISION[index(state)];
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
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        return traits.use(state, level, pos, player);
    }

    private static int index(BlockState state) {
        return index(state.getValue(UP), state.getValue(NORTH), state.getValue(EAST), state.getValue(SOUTH),
                state.getValue(WEST));
    }

    private static int index(boolean up, WallSide north, WallSide east, WallSide south, WallSide west) {
        return (up ? 1 : 0) + east.ordinal() * 2 + west.ordinal() * 6 + north.ordinal() * 18 + south.ordinal() * 54;
    }

    /** Every wall shape for a post 8 wide and sides 6 wide, by {@link #index}. Heights are in pixels. */
    private static VoxelShape[] shapes(double postHeight, double lowHeight, double tallHeight) {
        VoxelShape post = Block.box(4, 0, 4, 12, postHeight, 12);
        WallSide[] sides = WallSide.values();
        VoxelShape[] out = new VoxelShape[2 * 81];
        for (WallSide north : sides) {
            for (WallSide east : sides) {
                for (WallSide south : sides) {
                    for (WallSide west : sides) {
                        VoxelShape shape = Shapes.empty();
                        shape = add(shape, east, lowHeight, tallHeight, 5, 5, 16, 11);
                        shape = add(shape, west, lowHeight, tallHeight, 0, 5, 11, 11);
                        shape = add(shape, north, lowHeight, tallHeight, 5, 0, 11, 11);
                        shape = add(shape, south, lowHeight, tallHeight, 5, 5, 11, 16);
                        out[index(false, north, east, south, west)] = shape;
                        out[index(true, north, east, south, west)] = Shapes.or(shape, post);
                    }
                }
            }
        }
        return out;
    }

    private static VoxelShape add(VoxelShape shape, WallSide side, double lowHeight, double tallHeight,
                                  double x1, double z1, double x2, double z2) {
        return switch (side) {
            case NONE -> shape;
            case LOW -> Shapes.or(shape, Block.box(x1, 0, z1, x2, lowHeight, z2));
            case TALL -> Shapes.or(shape, Block.box(x1, 0, z1, x2, tallHeight, z2));
        };
    }
}
