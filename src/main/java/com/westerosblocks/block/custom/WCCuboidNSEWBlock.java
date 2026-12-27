package com.westerosblocks.block.custom;

import com.westerosblocks.block.BlockSettingsFactory;
import com.westerosblocks.block.shape.Box;
import com.westerosblocks.block.shape.FacingShapes;
import com.westerosblocks.data.BlockDefinition;
import com.westerosblocks.utils.ModProperties;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * A cuboid that faces north, south, east or west. With {@code options.trapdoor} it is placed,
 * opened and closed like a trapdoor, with the vanilla {@code half} and {@code open} properties.
 * The defaults, {@code half=bottom,open=false}, are the shape as defined, so blocks saved before
 * the properties existed load unchanged. {@code half=top} lies against the top of the block, and
 * an open one stands on edge at the side away from its facing, as vanilla trapdoors do. Redstone
 * does not move it, so shutters already placed near redstone stay shut.
 */
public class WCCuboidNSEWBlock extends WCCuboidBlock {
    public static final DirectionProperty FACING = HorizontalFacingBlock.FACING;

    /** Shapes besides {@code half=bottom,open=false}, in state order; empty without {@code options.trapdoor}. */
    private final List<FacingShapes> topShapes, openBottomShapes, openTopShapes;

    public static class Factory extends BlockFactory {
        @Override
        public Block buildBlockClass(BlockDefinition definition) {
            AbstractBlock.Settings settings = BlockSettingsFactory.makeSettings(definition);
            ModProperties.StateProperty stateProperty = definition.buildStateProperty();
            boolean doToggleOnUse = definition.toggleOnUse();

            return StagedProperties.builder()
                    .state(stateProperty)
                    .addIf(definition.isTrapdoorLike(), Properties.BLOCK_HALF)
                    .addIf(definition.isTrapdoorLike(), Properties.OPEN)
                    .construct(() -> new WCCuboidNSEWBlock(settings, definition, doToggleOnUse));
        }
    }

    public WCCuboidNSEWBlock(AbstractBlock.Settings settings, BlockDefinition def, boolean doToggleOnUse) {
        super(settings, def, doToggleOnUse);

        // Set default state with facing
        BlockState defbs = this.getDefaultState()
            .with(FACING, Direction.EAST)
            .with(WATERLOGGED, false);

        if (STATE != null) {
            defbs = defbs.with(STATE, STATE.defValue);
        }
        if (HALF != null) {
            defbs = defbs.with(HALF, BlockHalf.BOTTOM).with(OPEN, false);
        }
        this.topShapes = trapdoorShapes(Box::atTop);
        // The same turns as the models, see CuboidNSEWBlockExporter: the hinge edge stays where it is.
        this.openBottomShapes = trapdoorShapes(box -> box.atTop().tipUp());
        this.openTopShapes = trapdoorShapes(Box::tipDown);
        this.setDefaultState(defbs);
    }

    private List<FacingShapes> trapdoorShapes(UnaryOperator<Box> move) {
        return HALF == null ? List.of() : def.getStates().stream()
                .map(s -> FacingShapes.of(Direction.EAST, Box.of(s.getCuboids()).stream().map(move).toList()))
                .toList();
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(FACING);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        FluidState fluidState = ctx.getWorld().getFluidState(ctx.getBlockPos());
        Direction[] placementDirections = ctx.getPlacementDirections();
        Direction facing = Direction.EAST;

        for (Direction direction : placementDirections) {
            if (direction == Direction.EAST || direction == Direction.WEST ||
                direction == Direction.NORTH || direction == Direction.SOUTH) {
                facing = direction.getOpposite();
                break;
            }
        }

        BlockState state = this.getDefaultState()
            .with(FACING, facing)
            .with(WATERLOGGED, fluidState.getFluid() == Fluids.WATER);

        if (STATE != null) {
            state = state.with(STATE, STATE.defValue);
        }
        if (HALF != null) {
            state = state.with(HALF, halfFor(ctx));
            if (ctx.getSide().getAxis().isHorizontal()) {
                state = state.with(FACING, ctx.getSide()); // hinge against the clicked wall
            }
        }

        return state;
    }

    /** Top when placed under a block or on the upper half of a side, like a trapdoor. */
    private static BlockHalf halfFor(ItemPlacementContext ctx) {
        Direction side = ctx.getSide();
        if (side.getAxis().isVertical()) {
            return side == Direction.DOWN ? BlockHalf.TOP : BlockHalf.BOTTOM;
        }
        return ctx.getHitPos().y - ctx.getBlockPos().getY() > 0.5 ? BlockHalf.TOP : BlockHalf.BOTTOM;
    }

    @Override
    protected VoxelShape shapeFor(BlockState state) {
        if (HALF == null) {
            return super.shapeFor(state);
        }
        boolean top = state.get(HALF) == BlockHalf.TOP;
        if (!top && !state.get(OPEN)) {
            return super.shapeFor(state);
        }
        List<FacingShapes> shapes = !state.get(OPEN) ? topShapes : top ? openTopShapes : openBottomShapes;
        return shapes.get(stateIndex(state)).get(shapeFacing(state));
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (OPEN == null) {
            return super.onUse(state, world, pos, player, hit);
        }
        BlockState toggled = state.cycle(OPEN);
        boolean open = toggled.get(OPEN);
        world.setBlockState(pos, toggled, Block.NOTIFY_LISTENERS);
        if (toggled.get(WATERLOGGED)) {
            world.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        }
        world.playSound(player, pos, open ? SoundEvents.BLOCK_WOODEN_TRAPDOOR_OPEN : SoundEvents.BLOCK_WOODEN_TRAPDOOR_CLOSE,
                SoundCategory.BLOCKS, 1.0F, world.getRandom().nextFloat() * 0.1F + 0.9F);
        world.emitGameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
        return ActionResult.success(world.isClient);
    }

    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }

    @Override
    protected Direction shapeFacing(BlockState state) {
        return state.get(FACING);
    }
}
