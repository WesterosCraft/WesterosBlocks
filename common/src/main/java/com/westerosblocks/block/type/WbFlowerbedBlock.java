package com.westerosblocks.block.type;

import com.mojang.serialization.MapCodec;
import com.westerosblocks.block.LayerSupport;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Block type {@code flowerbed}: one to four clumps of flowers in a block, like pink petals.
 * Placing the item on an existing bed adds a clump. It stands on anything with a solid
 * middle, and with {@code layerSensitive} also on slabs and thin layers, sitting lower.
 */
public class WbFlowerbedBlock extends VegetationBlock {
    public static final int MAX_FLOWERS = 4;
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty FLOWER_AMOUNT = BlockStateProperties.FLOWER_AMOUNT;
    public static final IntegerProperty LAYERS = BlockStateProperties.LAYERS;

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 3, 16);

    private final BlockDefinition definition;
    private final boolean layerSensitive;

    public WbFlowerbedBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.layerSensitive = definition.options().layerSensitive();
        super(properties);
        BlockState state = defaultBlockState().setValue(FACING, Direction.NORTH).setValue(FLOWER_AMOUNT, 1);
        registerDefaultState(layerSensitive ? state.setValue(LAYERS, 8) : state);
    }

    public static void settings(BlockDefinition definition, Properties properties) {
        properties.noCollision().pushReaction(PushReaction.DESTROY);
        if (definition.options().layerSensitive()) {
            LayerSupport.applyOffset(properties);
        }
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    protected MapCodec<? extends VegetationBlock> codec() {
        return MapCodec.unit(this);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FLOWER_AMOUNT);
        if (layerSensitive) {
            builder.add(LAYERS);
        }
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return !context.isSecondaryUseActive() && context.getItemInHand().is(asItem())
                && state.getValue(FLOWER_AMOUNT) < MAX_FLOWERS
                || super.canBeReplaced(state, context);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return layerSensitive ? LayerSupport.offsetShape(SHAPE, state) : SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState existing = context.getLevel().getBlockState(context.getClickedPos());
        if (existing.is(this)) {
            return existing.setValue(FLOWER_AMOUNT, Math.min(MAX_FLOWERS, existing.getValue(FLOWER_AMOUNT) + 1));
        }
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        return layerSensitive
                ? state.setValue(LAYERS, LayerSupport.layersFromBelow(context.getLevel(), context.getClickedPos(), 0))
                : state;
    }

    @Override
    protected boolean mayPlaceOn(BlockState floor, BlockGetter level, BlockPos pos) {
        return floor.isFaceSturdy(level, pos, Direction.UP, SupportType.CENTER)
                || (layerSensitive && (floor.hasProperty(LAYERS) || floor.getBlock() instanceof SlabBlock))
                || super.mayPlaceOn(floor, level, pos);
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
