package com.westerosblocks.block.type;

import com.westerosblocks.block.entity.WbItemFrameBlockEntity;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * Block type {@code item-frame}: an unseen frame on a block face that shows one item. Only a
 * player in creative mode can fill, turn or empty it: use with an item to fill it, use again
 * to turn the item, sneak and use to empty it.
 */
public class WbItemFrameBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Map.of(
            Direction.NORTH, Block.box(2, 2, 15, 14, 14, 16),
            Direction.SOUTH, Block.box(2, 2, 0, 14, 14, 1),
            Direction.WEST, Block.box(15, 2, 2, 16, 14, 14),
            Direction.EAST, Block.box(0, 2, 2, 1, 14, 14),
            Direction.UP, Block.box(2, 0, 2, 14, 1, 14),
            Direction.DOWN, Block.box(2, 15, 2, 14, 16, 14)));

    private final BlockDefinition definition;

    public WbItemFrameBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    public static void settings(BlockDefinition definition, Properties properties) {
        properties.noCollision().noOcclusion().pushReaction(PushReaction.DESTROY);
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WbItemFrameBlockEntity(definition, pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.getAbilities().instabuild) {
            return InteractionResult.PASS;
        }
        if (!(level.getBlockEntity(pos) instanceof WbItemFrameBlockEntity frame) || !frame.item().isEmpty()
                || stack.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()) {
            frame.setItem(stack.copyWithCount(1));
            play(level, pos, SoundEvents.ITEM_FRAME_ADD_ITEM);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!player.getAbilities().instabuild
                || !(level.getBlockEntity(pos) instanceof WbItemFrameBlockEntity frame) || frame.item().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (player.isShiftKeyDown()) {
                frame.setItem(ItemStack.EMPTY);
                play(level, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM);
            } else {
                frame.setRotation(frame.rotation() + 1);
                play(level, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (player.getAbilities().instabuild && level.getBlockEntity(pos) instanceof WbItemFrameBlockEntity frame) {
            frame.clearSilently();
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    private static void play(Level level, BlockPos pos, SoundEvent sound) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
    }
}
