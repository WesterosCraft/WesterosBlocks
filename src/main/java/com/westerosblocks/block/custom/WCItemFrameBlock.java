package com.westerosblocks.block.custom;

import com.westerosblocks.block.BlockSettingsFactory;
import com.mojang.serialization.MapCodec;
import com.westerosblocks.block.blockentity.custom.WCItemFrameBlockEntity;
import com.westerosblocks.data.BlockDefinition;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * An item frame as a block, with no frame drawn: only the item shows. Unlike the vanilla
 * item frame it is not an entity, so it copies with WorldEdit and schematics like any block.
 *
 * <p>Creative only: use with an item to put it in, use again to turn it in 45 degree steps,
 * sneak-use with an empty hand to take it out. Players not in creative can't change it.
 * Placed on any face; it needs no supporting block.
 */
public class WCItemFrameBlock extends Block implements WCBlockDef, BlockEntityProvider {
    public static final MapCodec<WCItemFrameBlock> CODEC = createCodec(s -> new WCItemFrameBlock(s, null));
    public static final DirectionProperty FACING = Properties.FACING;

    // Same size as the vanilla item frame's hitbox: 12x12, 1 px deep, against the wall.
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Map.of(
            Direction.NORTH, Block.createCuboidShape(2, 2, 15, 14, 14, 16),
            Direction.SOUTH, Block.createCuboidShape(2, 2, 0, 14, 14, 1),
            Direction.WEST, Block.createCuboidShape(15, 2, 2, 16, 14, 14),
            Direction.EAST, Block.createCuboidShape(0, 2, 2, 1, 14, 14),
            Direction.UP, Block.createCuboidShape(2, 0, 2, 14, 1, 14),
            Direction.DOWN, Block.createCuboidShape(2, 15, 2, 14, 16, 14)));

    private final BlockDefinition def;

    public static class Factory extends BlockFactory {
        @Override
        public Block buildBlockClass(BlockDefinition definition) {
            return new WCItemFrameBlock(BlockSettingsFactory.makeSettings(definition), definition);
        }
    }

    public WCItemFrameBlock(Settings settings, BlockDefinition def) {
        super(settings.noCollision().nonOpaque().pistonBehavior(PistonBehavior.DESTROY));
        this.def = def;
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    public BlockDefinition getDefinition() {
        return def;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getSide());
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPES.get(state.get(FACING));
    }

    // The block itself draws nothing; the block entity renderer draws the item.
    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.INVISIBLE;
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
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new WCItemFrameBlockEntity(pos, state, def.getBlockName());
    }

    @Override
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                             PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!player.getAbilities().creativeMode) {
            return ItemActionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(world.getBlockEntity(pos) instanceof WCItemFrameBlockEntity frame) || !frame.getItem().isEmpty()) {
            return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.isEmpty()) {
            return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!world.isClient()) {
            frame.setItem(stack.copyWithCount(1));
            world.playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_ADD_ITEM, SoundCategory.BLOCKS, 1.0F, 1.0F);
        }
        return ItemActionResult.success(world.isClient());
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!player.getAbilities().creativeMode) {
            return ActionResult.PASS;
        }
        if (!(world.getBlockEntity(pos) instanceof WCItemFrameBlockEntity frame) || frame.getItem().isEmpty()) {
            return ActionResult.PASS;
        }
        if (!world.isClient()) {
            if (player.isSneaking()) {
                frame.setItem(ItemStack.EMPTY);
                world.playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_REMOVE_ITEM, SoundCategory.BLOCKS, 1.0F, 1.0F);
            } else {
                frame.setRotation(frame.getRotation() + 1);
                world.playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_ROTATE_ITEM, SoundCategory.BLOCKS, 1.0F, 1.0F);
            }
        }
        return ActionResult.success(world.isClient());
    }

    // Breaking the block drops the item inside (unless the breaker is in creative).
    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && world.getBlockEntity(pos) instanceof WCItemFrameBlockEntity frame) {
            ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), frame.getItem());
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (player.getAbilities().creativeMode && world.getBlockEntity(pos) instanceof WCItemFrameBlockEntity frame) {
            frame.clearSilently();
        }
        return super.onBreak(world, pos, state, player);
    }
}
