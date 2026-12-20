package com.westerosblocks.block.custom;

import com.westerosblocks.block.BlockSettingsFactory;
import com.mojang.serialization.MapCodec;
import com.westerosblocks.data.BlockDefinition;
import net.minecraft.block.*;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/**
 * Pink-petals-style block: one to four clusters per block, turned by FACING.
 * Tuned for a creative build server: no collision, no bone meal, and it can sit on any
 * block with a solid top centre (stone, planks, paths), not only dirt.
 */
public class WCFlowerbedBlock extends PlantBlock implements WCBlockDef {
    protected BlockDefinition def;
    public static final MapCodec<WCFlowerbedBlock> CODEC = createCodec(WCFlowerbedBlock::new);
    public static final int MIN_FLOWERS = 1;
    public static final int MAX_FLOWERS = 4;
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final IntProperty FLOWER_AMOUNT = Properties.FLOWER_AMOUNT;
    /** Set with {@code options.layerSensitive}: lets it lie on layer blocks. See {@link LayerSupport}. */
    public IntProperty LAYERS;

    // Same outline as vanilla pink petals: one easy-to-click 3 px slab for every amount.
    private static final VoxelShape SHAPE = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 3.0, 16.0);

    public MapCodec<WCFlowerbedBlock> getCodec() {
        return CODEC;
    }

    public static class Factory extends BlockFactory {
        @Override
        public Block buildBlockClass(BlockDefinition definition) {
            // Handle null definition for manual block creation
            AbstractBlock.Settings settings = definition != null
                    ? BlockSettingsFactory.makeSettings(definition)
                    : AbstractBlock.Settings.create();
            // Like vanilla pink petals: walk through it, pistons break it.
            AbstractBlock.Settings finalSettings = settings.noCollision().pistonBehavior(PistonBehavior.DESTROY);
            boolean layerSensitive = definition != null && definition.isLayerSensitive();
            if (layerSensitive) {
                LayerSupport.applyOffset(finalSettings);
            }
            return StagedProperties.builder()
                    .addIf(layerSensitive, Properties.LAYERS)
                    .construct(() -> new WCFlowerbedBlock(finalSettings, definition));
        }
    }

    // Single-arg constructor required by createCodec(WCFlowerbedBlock::new) above (block CODEC) - do not remove.
    public WCFlowerbedBlock(AbstractBlock.Settings settings) {
        this(settings, null);
    }

    public WCFlowerbedBlock(AbstractBlock.Settings settings, BlockDefinition def) {
        super(settings);
        this.def = def;
        BlockState defbs = this.stateManager.getDefaultState()
            .with(FACING, Direction.NORTH)
            .with(FLOWER_AMOUNT, 1);
        if (LAYERS != null) {
            defbs = defbs.with(LAYERS, 8);
        }
        this.setDefaultState(defbs);
    }

    public BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    public BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }

    public boolean canReplace(BlockState state, ItemPlacementContext context) {
        return !context.shouldCancelInteraction() 
            && context.getStack().isOf(this.asItem()) 
            && state.get(FLOWER_AMOUNT) < MAX_FLOWERS 
            || super.canReplace(state, context);
    }

    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return LAYERS != null ? LayerSupport.offsetShape(SHAPE, state) : SHAPE;
    }

    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState existingState = ctx.getWorld().getBlockState(ctx.getBlockPos());
        if (existingState.isOf(this)) {
            return existingState.with(FLOWER_AMOUNT, Math.min(MAX_FLOWERS, existingState.get(FLOWER_AMOUNT) + 1));
        }
        BlockState state = this.getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
        if (LAYERS != null) {
            // Leaves lie on top of snow and soft layers rather than sinking into them.
            state = state.with(LAYERS, LayerSupport.layersFromBelow(ctx.getWorld(), ctx.getBlockPos(), 0));
        }
        return state;
    }

    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return floor.isSideSolid(world, pos, Direction.UP, SideShapeType.CENTER)
            || (LAYERS != null && (floor.contains(Properties.LAYERS) || floor.getBlock() instanceof SlabBlock))
            || super.canPlantOnTop(floor, world, pos);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, FLOWER_AMOUNT);
        LAYERS = StagedProperties.appendTo(builder).has(Properties.LAYERS) ? Properties.LAYERS : null;
    }

    public BlockDefinition getDefinition() {
        return def;
    }
}
