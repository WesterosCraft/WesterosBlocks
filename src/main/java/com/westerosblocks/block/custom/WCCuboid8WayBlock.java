package com.westerosblocks.block.custom;

import com.westerosblocks.data.BlockDefinition;
import com.westerosblocks.utils.ModProperties;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/**
 * Cuboid that turns in eight 45 degree steps. Needs a base model and a base_rotn45 model;
 * the blockstate turns them by whole quarter turns.
 */
public class WCCuboid8WayBlock extends WCCuboidBlock {
    /*
     * Eight 45 degree steps stored as a horizontal FACING plus a DIAGONAL flag (45 degrees past it),
     * not as an 8-value "rotation": WorldEdit/FAWE read any "rotation" property as 16 steps and
     * turn an 8-value one wrongly, but they turn "facing" correctly and keep "diagonal".
     * Step k = facing Direction.fromHorizontal(k / 2) (south, west, north, east) plus diagonal k % 2.
     * Step 0 (south, not diagonal) is the unrotated model, like rotation 0 of cuboid-16way.
     */
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty DIAGONAL = BooleanProperty.of("diagonal");

    public static int step(BlockState state) {
        return state.get(FACING).getHorizontal() * 2 + (state.get(DIAGONAL) ? 1 : 0);
    }

    public static BlockState withStep(BlockState state, int step) {
        step &= 7;
        return state.with(FACING, Direction.fromHorizontal(step / 2)).with(DIAGONAL, (step & 1) == 1);
    }

    public static class Factory extends BlockFactory {
        @Override
        public Block buildBlockClass(BlockDefinition definition) {
            AbstractBlock.Settings settings = definition.makeSettings();
            ModProperties.StateProperty stateProperty = definition.buildStateProperty();
            boolean doToggleOnUse = definition.toggleOnUse();

            return StagedProperties.builder()
                    .state(stateProperty)
                    .construct(() -> new WCCuboid8WayBlock(settings, definition, doToggleOnUse));
        }
    }

    public WCCuboid8WayBlock(AbstractBlock.Settings settings, BlockDefinition def, boolean doToggleOnUse) {
        super(settings, def, doToggleOnUse);

        // Set default state with rotation 0
        BlockState defbs = this.getDefaultState()
            .with(FACING, Direction.SOUTH)
            .with(DIAGONAL, false)
            .with(WATERLOGGED, false);

        if (STATE != null) {
            defbs = defbs.with(STATE, STATE.defValue);
        }
        this.setDefaultState(defbs);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(FACING, DIAGONAL);
    }

    /**
     * Shapes only follow whole quarter turns: rotations 0-1 use the east shape, 2-3 south,
     * 4-5 west and 6-7 north. The 45 degree steps between are model-only.
     */
    @Override
    protected Direction shapeFacing(BlockState state) {
        Direction facing = Direction.EAST;
        for (int i = 0; i < step(state) / 2; i++) {
            facing = facing.rotateYClockwise();
        }
        return facing;
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        FluidState fluidState = ctx.getWorld().getFluidState(ctx.getBlockPos());
        int rotation = MathHelper.floor((double)(ctx.getPlayerYaw() * 8.0F / 360.0F) + 0.5D) & 7;

        BlockState state = withStep(this.getDefaultState(), rotation)
            .with(WATERLOGGED, fluidState.getFluid() == Fluids.WATER);

        if (STATE != null) {
            state = state.with(STATE, STATE.defValue);
        }

        return state;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!this.toggleOnUse) {
            return ActionResult.PASS;
        }
        // Cycle the definition's states first; blocks without states rotate instead.
        ActionResult toggled = CreativeToggle.cycle(state, world, pos, player, STATE);
        if (toggled != ActionResult.PASS) {
            return toggled;
        }
        if (!CreativeToggle.canToggle(player)) {
            return ActionResult.PASS;
        }
        return CreativeToggle.apply(withStep(state, step(state) + 1), world, pos, player);
    }

    @Override
    public BlockState rotate(BlockState state, BlockRotation rotation) {
        return withStep(state, rotation.rotate(step(state), 8));
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        return withStep(state, mirror.mirror(step(state), 8));
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.get(WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(state);
    }
}
