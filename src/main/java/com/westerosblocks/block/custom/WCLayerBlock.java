package com.westerosblocks.block.custom;

import com.westerosblocks.block.BlockSettingsFactory;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.Waterloggable;
import net.minecraft.entity.ai.pathing.NavigationType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;

import java.util.List;

import com.westerosblocks.data.BlockDefinition;

public class WCLayerBlock extends Block implements WCBlockDef, Waterloggable {
    protected BlockDefinition def;
    public static final BooleanProperty WATERLOGGED = Properties.WATERLOGGED;
    public static final IntProperty LAYERS = Properties.LAYERS;
    public final int layerCount;
    public final boolean softLayer;

    public static final VoxelShape[] SHAPE_BY_LAYER = new VoxelShape[]{VoxelShapes.empty(),
            Block.createCuboidShape(0.0D, 0.0D, 0.0D, 16.0D, 2.0D, 16.0D),
            Block.createCuboidShape(0.0D, 0.0D, 0.0D, 16.0D, 4.0D, 16.0D),
            Block.createCuboidShape(0.0D, 0.0D, 0.0D, 16.0D, 6.0D, 16.0D),
            Block.createCuboidShape(0.0D, 0.0D, 0.0D, 16.0D, 8.0D, 16.0D),
            Block.createCuboidShape(0.0D, 0.0D, 0.0D, 16.0D, 10.0D, 16.0D),
            Block.createCuboidShape(0.0D, 0.0D, 0.0D, 16.0D, 12.0D, 16.0D),
            Block.createCuboidShape(0.0D, 0.0D, 0.0D, 16.0D, 14.0D, 16.0D),
            Block.createCuboidShape(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D)};

    public static class Factory extends BlockFactory {
        @Override
        public Block buildBlockClass(BlockDefinition definition) {
            // layerCount stays at 8, matching the 1.18.2 source (which also hardcoded it).
            // softLayer is read from the definition so plants/snow can sink into soft layers
            // (consumed by WCPlantBlock when placed on top of a layer block).
            int layerCount = 8;
            boolean softLayer = definition.isSoftLayer();

            // Apply custom block vision settings for layers
            AbstractBlock.Settings settings = BlockSettingsFactory.makeSettings(definition)
                    .blockVision((state, level, pos) -> state.get(LAYERS) >= 8);

            return new WCLayerBlock(settings, definition, layerCount, softLayer);
        }
    }

    protected WCLayerBlock(AbstractBlock.Settings settings, BlockDefinition def, int layerCount, boolean softLayer) {
        super(settings);
        this.def = def;
        this.layerCount = layerCount;
        this.softLayer = softLayer;

        this.setDefaultState(this.getDefaultState()
                .with(LAYERS, 1)
                .with(WATERLOGGED, Boolean.FALSE));
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE_BY_LAYER[state.get(LAYERS)];
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE_BY_LAYER[state.get(LAYERS) - 1];
    }

    @Override
    public VoxelShape getSidesShape(BlockState state, BlockView world, BlockPos pos) {
        return SHAPE_BY_LAYER[state.get(LAYERS)];
    }

    @Override
    public VoxelShape getCameraCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE_BY_LAYER[state.get(LAYERS)];
    }

    @Override
    protected boolean canReplace(BlockState state, ItemPlacementContext context) {
        int i = state.get(LAYERS);
        if (context.getStack().getItem() == this.asItem() && i < layerCount) {
            if (context.canReplaceExisting()) {
                return context.getSide() == Direction.UP;
            } else {
                return true;
            }
        } else {
            return false;
        }
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos blockpos = ctx.getBlockPos();
        BlockState blockstate = ctx.getWorld().getBlockState(blockpos);
        FluidState fluidstate = ctx.getWorld().getFluidState(blockpos);

        if (blockstate.isOf(this)) {
            int i = blockstate.get(LAYERS);
            int newCount = Math.min(layerCount, i + 1);
            return blockstate
                    .with(LAYERS, newCount).
                    with(WATERLOGGED, (newCount < layerCount) && fluidstate.isIn(FluidTags.WATER));
        }
        else {
            return this.getDefaultState().with(WATERLOGGED, fluidstate.isIn(FluidTags.WATER));
        }
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.get(WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(state);
    }

    // A full layer block (LAYERS == layerCount) is a solid cube and cannot hold water;
    // only partial layers waterlog. Mirrors the 1.18.2 placeLiquid/canPlaceLiquid guards.
    @Override
    public boolean canFillWithFluid(PlayerEntity player, BlockView world, BlockPos pos, BlockState state, Fluid fluid) {
        return state.get(LAYERS) < layerCount && Waterloggable.super.canFillWithFluid(player, world, pos, state, fluid);
    }

    @Override
    public boolean tryFillWithFluid(WorldAccess world, BlockPos pos, BlockState state, FluidState fluidState) {
        return state.get(LAYERS) < layerCount && Waterloggable.super.tryFillWithFluid(world, pos, state, fluidState);
    }

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
                                                WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (state.get(WATERLOGGED)) {
            world.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        }
        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }

    @Override
    protected boolean canPathfindThrough(BlockState state, NavigationType type) {
        return switch (type) {
            case LAND -> state.get(LAYERS) <= (layerCount / 2);
            case WATER -> state.getFluidState().isIn(FluidTags.WATER);
            case AIR -> false;
        };
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(LAYERS, WATERLOGGED);
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Text> tooltip, TooltipType options) {
        super.appendTooltip(stack, context, tooltip, options);
    }

    public BlockDefinition getDefinition() {
        return def;
    }
}
