package com.westerosblocks.block.custom;

import com.westerosblocks.block.BlockSettingsFactory;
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
import net.minecraft.state.property.IntProperty;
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
     * Stored as vanilla's 16-step ROTATION (the property signs, banners and cuboid-16way use), so
     * vanilla, WorldEdit and FAWE all turn and flip it the same way. Placement and use only pick
     * the 8 even values (45 degree steps). Rotation 0 is the unrotated model, like cuboid-16way.
     * Odd values (22.5 degrees: only from a debug stick, /setblock or an odd-angle FAWE turn) show
     * the even step below them.
     */
    public static final IntProperty ROTATION = Properties.ROTATION;

    /** The 45 degree step (0-7) a state shows. */
    public static int step(BlockState state) {
        return state.get(ROTATION) / 2;
    }

    public static BlockState withStep(BlockState state, int step) {
        return state.with(ROTATION, (step & 7) * 2);
    }

    public static class Factory extends BlockFactory {
        @Override
        public Block buildBlockClass(BlockDefinition definition) {
            AbstractBlock.Settings settings = BlockSettingsFactory.makeSettings(definition);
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
            .with(ROTATION, 0)
            .with(WATERLOGGED, false);

        if (STATE != null) {
            defbs = defbs.with(STATE, STATE.defValue);
        }
        this.setDefaultState(defbs);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(ROTATION);
    }

    /**
     * Shapes only follow whole quarter turns: rotations 0-3 use the east shape, 4-7 south,
     * 8-11 west and 12-15 north. The steps between are model-only.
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
        return state.with(ROTATION, rotation.rotate(state.get(ROTATION), 16));
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.with(ROTATION, mirror.mirror(state.get(ROTATION), 16));
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.get(WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(state);
    }
}
