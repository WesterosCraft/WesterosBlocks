package com.westerosblocks.block.type;

import com.westerosblocks.block.FacingShapes;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.Cuboid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * Block type {@code mounted_slab}: a wall-hung block that sits in the top or the bottom half
 * of its space, chosen by where the player clicks. The definition's bounding box is the
 * bottom form, drawn facing east. {@code mountedSlabDefault} sets the half of the default state.
 */
public class WbMountedSlabBlock extends WbMountedBlock {
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;

    private final FacingShapes bottomShapes;
    private final FacingShapes topShapes;

    public WbMountedSlabBlock(BlockDefinition definition, Properties properties) {
        Cuboid box = definition.boundingBox() != null
                ? Cuboid.of(definition.boundingBox())
                : Cuboid.of(0, 0, 0, 2 / 16.0, 0.5, 1, null);
        this.bottomShapes = FacingShapes.of(List.of(box), Direction.EAST);
        this.topShapes = FacingShapes.of(List.of(box.atTop()), Direction.EAST);
        super(definition, properties);
        registerDefaultState(defaultBlockState()
                .setValue(HALF, definition.options().mountedSlabDefaultTop() ? Half.TOP : Half.BOTTOM));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(HALF);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (state == null) {
            return null;
        }
        Direction face = context.getClickedFace();
        boolean top = face == Direction.DOWN
                || face != Direction.UP && context.getClickLocation().y - context.getClickedPos().getY() > 0.5;
        return state.setValue(HALF, top ? Half.TOP : Half.BOTTOM);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (state.getValue(HALF) == Half.TOP ? topShapes : bottomShapes).get(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return Shapes.empty();
    }
}
