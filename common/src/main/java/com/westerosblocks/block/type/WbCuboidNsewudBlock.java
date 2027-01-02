package com.westerosblocks.block.type;

import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Block type {@code cuboid-nsewud}: a cuboid block that faces any of the six directions.
 * Placed, it faces back at the player.
 */
public class WbCuboidNsewudBlock extends WbCuboidBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    public WbCuboidNsewudBlock(BlockDefinition definition, Properties properties) {
        super(definition, properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.EAST));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getPlayer() == null
                ? context.getClickedFace().getOpposite()
                : context.getNearestLookingDirection().getOpposite();
        return super.getStateForPlacement(context).setValue(FACING, facing);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected Direction shapeFacing(BlockState state) {
        return state.getValue(FACING);
    }
}
