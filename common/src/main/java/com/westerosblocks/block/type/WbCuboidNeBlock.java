package com.westerosblocks.block.type;

import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Block type {@code cuboid-ne}: a cuboid block that lies along the east-west or the
 * north-south line, for things that look the same from both ends. Its boxes are drawn
 * lying east-west.
 */
public class WbCuboidNeBlock extends WbCuboidBlock {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    public WbCuboidNeBlock(BlockDefinition definition, Properties properties) {
        super(definition, properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X));
    }

    public static void settings(BlockDefinition definition, Properties properties) {
        properties.noOcclusion();
        WbCuboidBlock.settings(definition, properties);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(AXIS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction.Axis axis = Direction.Axis.X;
        for (Direction looking : context.getNearestLookingDirections()) {
            if (looking.getAxis().isHorizontal()) {
                axis = looking.getAxis();
                break;
            }
        }
        return super.getStateForPlacement(context).setValue(AXIS, axis);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        if (rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90) {
            return state.cycle(AXIS);
        }
        return state;
    }

    @Override
    protected Direction shapeFacing(BlockState state) {
        return state.getValue(AXIS) == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
    }
}
