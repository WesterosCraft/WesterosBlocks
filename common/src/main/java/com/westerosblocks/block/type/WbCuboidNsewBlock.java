package com.westerosblocks.block.type;

import com.westerosblocks.block.FacingShapes;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.Cuboid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Block type {@code cuboid-nsew}: a cuboid block that faces north, south, east or west. Its
 * boxes are drawn facing east. Placed, it faces the player.
 *
 * <p>With the {@code trapdoor} option it also has a top and a bottom half and opens on use:
 * open, its boxes swing up against the wall it is hinged to.
 */
public class WbCuboidNsewBlock extends WbCuboidBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    private final boolean trapdoor;
    private final List<FacingShapes> topShapes;
    private final List<FacingShapes> openBottomShapes;
    private final List<FacingShapes> openTopShapes;

    public WbCuboidNsewBlock(BlockDefinition definition, Properties properties) {
        this.trapdoor = definition.options().trapdoor();
        this.topShapes = trapdoorShapes(definition, Cuboid::atTop);
        this.openBottomShapes = trapdoorShapes(definition, c -> c.atTop().tipped(Cuboid.Tip.UP));
        this.openTopShapes = trapdoorShapes(definition, c -> c.tipped(Cuboid.Tip.DOWN));
        super(definition, properties);
        BlockState state = defaultBlockState().setValue(FACING, Direction.EAST);
        registerDefaultState(trapdoor ? state.setValue(HALF, Half.BOTTOM).setValue(OPEN, false) : state);
    }

    private static List<FacingShapes> trapdoorShapes(BlockDefinition definition, UnaryOperator<Cuboid> move) {
        if (!definition.options().trapdoor()) {
            return List.of();
        }
        return definition.states().stream()
                .map(state -> FacingShapes.of(
                        state.cuboids() == null ? List.<Cuboid>of() : state.cuboids().stream().map(move).toList(),
                        Direction.EAST))
                .toList();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING);
        if (trapdoor) {
            builder.add(HALF, OPEN);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = Direction.EAST;
        for (Direction looking : context.getNearestLookingDirections()) {
            if (looking.getAxis().isHorizontal()) {
                facing = looking.getOpposite();
                break;
            }
        }
        BlockState state = super.getStateForPlacement(context).setValue(FACING, facing);
        if (trapdoor) {
            Direction side = context.getClickedFace();
            Half half;
            if (side.getAxis().isVertical()) {
                half = side == Direction.DOWN ? Half.TOP : Half.BOTTOM;
            } else {
                half = context.getClickLocation().y - context.getClickedPos().getY() > 0.5 ? Half.TOP : Half.BOTTOM;
                state = state.setValue(FACING, side); // hinged against the wall that was clicked
            }
            state = state.setValue(HALF, half);
        }
        return state;
    }

    @Override
    protected VoxelShape shapeFor(BlockState state) {
        if (!trapdoor) {
            return super.shapeFor(state);
        }
        boolean top = state.getValue(HALF) == Half.TOP;
        boolean open = state.getValue(OPEN);
        if (!top && !open) {
            return super.shapeFor(state);
        }
        List<FacingShapes> shapes = !open ? topShapes : top ? openTopShapes : openBottomShapes;
        return shapes.get(stateIndex(state)).get(shapeFacing(state));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!trapdoor) {
            return super.useWithoutItem(state, level, pos, player, hit);
        }
        BlockState toggled = state.cycle(OPEN);
        boolean open = toggled.getValue(OPEN);
        level.setBlock(pos, toggled, Block.UPDATE_CLIENTS);
        if (toggled.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        level.playSound(player, pos, open ? SoundEvents.WOODEN_TRAPDOOR_OPEN : SoundEvents.WOODEN_TRAPDOOR_CLOSE,
                SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.1F + 0.9F);
        level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected Direction shapeFacing(BlockState state) {
        return state.getValue(FACING);
    }
}
