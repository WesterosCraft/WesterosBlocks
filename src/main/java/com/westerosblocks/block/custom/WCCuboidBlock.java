package com.westerosblocks.block.custom;

import com.westerosblocks.block.shape.FacingShapes;
import com.westerosblocks.data.BlockDefinition;
import com.westerosblocks.utils.ModProperties;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.enums.SlabType;
import net.minecraft.block.Waterloggable;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

import java.util.List;

public class WCCuboidBlock extends Block implements Waterloggable, WCBlockDef {
    protected BlockDefinition def;
    public static final BooleanProperty WATERLOGGED = Properties.WATERLOGGED;
    public ModProperties.StateProperty STATE;
    /**
     * Set when the definition has {@code options.layerSensitive}: how far the block sinks to sit
     * on a layer block below it. 8 (the default) means no offset, so blocks saved before the
     * property existed load as 8 and look unchanged.
     */
    public IntProperty LAYERS;
    protected boolean toggleOnUse = false;
    /** Outline for each definition state, in state order, by facing. */
    protected final List<FacingShapes> shapesByState;

    public static class Factory extends BlockFactory {
        @Override
        public Block buildBlockClass(BlockDefinition definition) {
            ModProperties.StateProperty stateProperty = definition.buildStateProperty();
            AbstractBlock.Settings settings = definition.applyStateLuminance(definition.makeSettings(), stateProperty);
            boolean doToggleOnUse = definition.toggleOnUse();

            boolean layerSensitive = definition.isLayerSensitive();
            if (layerSensitive) {
                applyLayerOffset(settings);
            }

            return StagedProperties.builder()
                    .state(stateProperty)
                    .addIf(layerSensitive, Properties.LAYERS)
                    .construct(() -> new WCCuboidBlock(settings, definition, doToggleOnUse));
        }
    }

    public WCCuboidBlock(AbstractBlock.Settings settings, BlockDefinition def, boolean doToggleOnUse) {
        super(settings);
        this.def = def;
        this.toggleOnUse = doToggleOnUse;
        // Cuboid models are authored facing east; subclasses pick the facing per state.
        this.shapesByState = FacingShapes.forStates(def, Direction.EAST);

        // Set default state
        BlockState defbs = this.getDefaultState().with(WATERLOGGED, false);
        if (STATE != null) {
            defbs = defbs.with(STATE, STATE.defValue);
        }
        if (LAYERS != null) {
            defbs = defbs.with(LAYERS, 8);
        }
        this.setDefaultState(defbs);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
        StagedProperties staged = StagedProperties.appendTo(builder);
        STATE = staged.state();
        LAYERS = staged.has(Properties.LAYERS) ? Properties.LAYERS : null;
    }

    /**
     * Makes a layer-sensitive cuboid draw lower by its {@code layers} value, so one model serves
     * every layer height. Vanilla refuses an offset on a block with a cached collision shape, so
     * this also turns on dynamic bounds; {@link #shapeFor} applies the same offset to the shapes.
     */
    public static AbstractBlock.Settings applyLayerOffset(AbstractBlock.Settings settings) {
        settings.offsetter = (state, world, pos) -> layerOffset(state);
        return settings.dynamicBounds();
    }

    private static Vec3d layerOffset(BlockState state) {
        if (!state.contains(Properties.LAYERS)) {
            return Vec3d.ZERO;
        }
        int layers = state.get(Properties.LAYERS);
        return layers >= 8 ? Vec3d.ZERO : new Vec3d(0, (layers - 8) / 8.0, 0);
    }

    /**
     * Sets {@code layers} from the block below: the height of a layer block, 4 on a bottom slab,
     * else 8. Unlike layer-sensitive plants, cuboids don't sink two layers into snow or soft
     * layers: a solid object like a cabbage would be half buried.
     */
    protected BlockState withLayersFromBelow(BlockState state, ItemPlacementContext ctx) {
        if (LAYERS == null) {
            return state;
        }
        BlockState below = ctx.getWorld().getBlockState(ctx.getBlockPos().down());
        int layers = 8;
        if (below.contains(Properties.LAYERS)) {
            layers = below.get(Properties.LAYERS);
        } else if (below.getBlock() instanceof SlabBlock && below.get(Properties.SLAB_TYPE) == SlabType.BOTTOM) {
            layers = 4;
        }
        return state.with(LAYERS, Math.max(1, Math.min(8, layers)));
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        FluidState fluidState = ctx.getWorld().getFluidState(ctx.getBlockPos());
        BlockState bs = this.getDefaultState().with(WATERLOGGED, fluidState.getFluid() == Fluids.WATER);
        if (STATE != null) {
            bs = bs.with(STATE, STATE.defValue);
        }
        return withLayersFromBelow(bs, ctx);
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
    public FluidState getFluidState(BlockState state) {
        return state.get(WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(state);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (this.toggleOnUse) {
            ActionResult toggled = CreativeToggle.cycle(state, world, pos, player, STATE);
            if (toggled != ActionResult.PASS) {
                return toggled;
            }
        }
        return ActionResult.PASS;
    }

    /** Index of the definition state {@code state} shows. */
    protected int stateIndex(BlockState state) {
        return STATE != null ? STATE.getIndex(state.get(STATE)) : 0;
    }

    /**
     * Facing whose shape {@code state} uses. Cuboid models are authored facing east, so
     * blocks without a facing use the authored shape.
     */
    protected Direction shapeFacing(BlockState state) {
        return Direction.EAST;
    }

    protected VoxelShape shapeFor(BlockState state) {
        VoxelShape shape = shapesByState.get(stateIndex(state)).get(shapeFacing(state));
        if (LAYERS != null) {
            double dy = layerOffset(state).y;
            if (dy != 0) {
                shape = shape.offset(0, dy, 0);
            }
        }
        return shape;
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return shapeFor(state);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return shapeFor(state);
    }

    @Override
    public VoxelShape getCullingShape(BlockState state, BlockView world, BlockPos pos) {
        return VoxelShapes.empty();
    }

    /**
     * Ports 1.18.2's getBlockSupportShape override. The sides shape is what walls,
     * fences, panes and redstone read via isSideSolidFullSquare/isFaceSturdy to decide
     * whether a neighbor presents a sturdy face. Cuboid blocks expose an empty support
     * shape so decorative cuboids like banners are not connected to; a non-empty
     * default would reintroduce that bug.
     */
    @Override
    public VoxelShape getSidesShape(BlockState state, BlockView world, BlockPos pos) {
        return VoxelShapes.empty();
    }

    public BlockDefinition getDefinition() {
        return def;
    }
}
