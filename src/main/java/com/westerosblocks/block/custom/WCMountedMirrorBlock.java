package com.westerosblocks.block.custom;

import com.westerosblocks.block.BlockSettingsFactory;
import com.westerosblocks.block.shape.Box;
import com.westerosblocks.block.shape.FacingShapes;
import com.westerosblocks.data.BlockDefinition;
import com.westerosblocks.data.BoundingBox;
import com.westerosblocks.data.StateVariant;
import com.westerosblocks.utils.ModProperties;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Wall-mounted block with a left/right pair of authored models, chosen from the
 * horizontal hit position at placement. Behaves like {@link WCMountedSlabBlock} but
 * swaps the top/bottom ({@code HALF}) axis for a left/right axis carried by the
 * {@code STATE} property (values {@code left}/{@code right}), so {@code toggleOnUse}
 * flips the two sides. Each side is its own authored model; the blockstate only applies
 * the FACING Y-rotation (Minecraft blockstates cannot truly mirror).
 */
public class WCMountedMirrorBlock extends Block implements WCBlockDef {
    protected BlockDefinition def;
    private final boolean allowUnsupported;
    private final boolean toggleOnUse;

    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;

    // STATE property (left/right), handed over through StagedProperties.
    public ModProperties.StateProperty STATE;

    // Key used for the shape map when the block has no STATE property.
    private static final String DEFAULT_KEY = "";

    // shapes keyed by stateID (or DEFAULT_KEY)
    private final Map<String, FacingShapes> shapesByState;

    public WCMountedMirrorBlock(Settings settings, BlockDefinition def,
                                Map<String, FacingShapes> shapes,
                                boolean allowUnsupported, boolean toggleOnUse) {
        super(settings);
        this.def = def;
        this.allowUnsupported = allowUnsupported;
        this.toggleOnUse = toggleOnUse;
        this.shapesByState = (shapes != null && !shapes.isEmpty()) ? shapes : wrapDefault();

        BlockState defbs = this.getStateManager().getDefaultState()
                .with(FACING, Direction.NORTH);
        if (STATE != null) {
            defbs = defbs.with(STATE, STATE.defValue);
        }
        this.setDefaultState(defbs);
    }

    public static class Factory extends BlockFactory {
        @Override
        public Block buildBlockClass(BlockDefinition definition) {
            AbstractBlock.Settings settings = BlockSettingsFactory.makeSettings(definition);

            ModProperties.StateProperty stateProperty = definition.buildStateProperty();
            Map<String, FacingShapes> shapes = createShapes(definition);
            boolean allowUnsupported = definition.isAllowUnsupported();
            boolean toggleOnUse = definition.toggleOnUse();
            return StagedProperties.builder()
                    .state(stateProperty)
                    .construct(() -> new WCMountedMirrorBlock(settings, definition, shapes, allowUnsupported, toggleOnUse));
        }

        /**
         * Builds VoxelShapes for every shape key. Multi-state blocks (more than one
         * state) get one shape set per stateID, each from that state's bounding box
         * (falling back to the block-level box). Single/no-state blocks get one set
         * under {@link #DEFAULT_KEY}.
         */
        private static Map<String, FacingShapes> createShapes(BlockDefinition definition) {
            Map<String, FacingShapes> result = new LinkedHashMap<>();

            if (definition.getStateCount() > 1) {
                for (StateVariant state : definition.getStates()) {
                    BoundingBox bbox = state.getBoundingBox();
                    if (bbox == null && definition.hasBoundingBox()) {
                        bbox = definition.getBoundingBox();
                    }
                    result.put(state.getStateID(), shapesFor(bbox));
                }
                return result;
            }

            // No (or single) state: a single shape set under DEFAULT_KEY.
            BoundingBox bbox = null;
            if (definition.hasStates() && !definition.getStates().isEmpty()
                    && definition.getStates().get(0).getBoundingBox() != null) {
                bbox = definition.getStates().get(0).getBoundingBox();
            } else if (definition.hasBoundingBox()) {
                bbox = definition.getBoundingBox();
            }
            result.put(DEFAULT_KEY, shapesFor(bbox));
            return result;
        }

        /**
         * The bounding box is authored for the NORTH facing (the model at "y": 0); a block
         * with no box is a full cube.
         */
        private static FacingShapes shapesFor(BoundingBox bbox) {
            return bbox != null
                    ? FacingShapes.of(Direction.NORTH, Box.of(bbox))
                    : FacingShapes.uniform(VoxelShapes.fullCube());
        }
    }

    private static Map<String, FacingShapes> wrapDefault() {
        return Map.of(DEFAULT_KEY, Factory.shapesFor(null));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
        STATE = StagedProperties.appendTo(builder).state();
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

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState state = this.getDefaultState();
        WorldView world = ctx.getWorld();
        BlockPos pos = ctx.getBlockPos();

        // Find a valid wall-facing direction (block faces away from the wall).
        for (Direction direction : ctx.getPlacementDirections()) {
            if (direction.getAxis().isHorizontal()) {
                Direction opposite = direction.getOpposite();
                state = state.with(FACING, opposite);
                if (state.canPlaceAt(world, pos)) {
                    return state.with(STATE, pickSide(ctx, opposite));
                }
            }
        }

        return null;
    }

    /**
     * Picks {@code left}/{@code right} from the horizontal hit position projected onto
     * the lateral axis ({@code facing.rotateYClockwise()}). If the model sides feel
     * reversed in-game, swap the authored left/right model files.
     */
    private String pickSide(ItemPlacementContext ctx, Direction facing) {
        String left = stateValueOrDefault("left");
        String right = stateValueOrDefault("right");
        if (STATE == null) {
            return left;
        }

        BlockPos pos = ctx.getBlockPos();
        Vec3d local = ctx.getHitPos().subtract(pos.getX(), pos.getY(), pos.getZ());
        // Signed distance from block center along the lateral axis (block's right when
        // facing). Positive => hit on the lateral/right side, negative => left.
        Direction lateral = facing.rotateYClockwise();
        double along = lateral.getOffsetX() * (local.x - 0.5) + lateral.getOffsetZ() * (local.z - 0.5);
        return along < 0 ? left : right;
    }

    private String stateValueOrDefault(String id) {
        if (STATE != null && STATE.valMap.containsKey(id)) {
            return id;
        }
        return STATE != null ? STATE.defValue : id;
    }

    @Override
    public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        if (this.allowUnsupported) {
            return true;
        }

        Direction facing = state.get(FACING);
        Direction attachmentDir = facing.getOpposite();
        BlockPos attachPos = pos.offset(attachmentDir);
        BlockState attachState = world.getBlockState(attachPos);

        return attachState.isSideSolidFullSquare(world, attachPos, facing);
    }

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
                                                 WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (direction.getOpposite() == state.get(FACING) && !this.canPlaceAt(state, world, pos)) {
            return Blocks.AIR.getDefaultState();
        }

        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }

    private VoxelShape getShape(BlockState state) {
        String key = (STATE != null && state.contains(STATE)) ? state.get(STATE) : DEFAULT_KEY;
        FacingShapes byFacing = shapesByState.get(key);
        if (byFacing == null) {
            byFacing = shapesByState.values().iterator().next();
        }
        return byFacing.get(state.get(FACING));
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return getShape(state);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return getShape(state);
    }

    @Override
    public BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        state = state.rotate(mirror.getRotation(state.get(FACING)));
        if (mirror != BlockMirror.NONE && STATE != null && state.contains(STATE)) {
            state = state.cycle(STATE);
        }
        return state;
    }

    public BlockDefinition getDefinition() {
        return def;
    }
}
