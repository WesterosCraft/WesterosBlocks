package com.westerosblocks.block.type;

import com.westerosblocks.block.CreativeToggle;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Block types {@code cuboid-16way} and {@code cuboid-8way}: a cuboid block turned in steps
 * the way a sign on a post is. Both carry the game's {@code rotation} property (0 to 15);
 * the 8-way kind uses only the even values. Placed, it is turned to the player's view.
 * With {@code toggleOnUse}, a block without states turns one step on a creative click.
 * The shape follows the nearest quarter turn.
 */
public class WbCuboidTurnBlock extends WbCuboidBlock {
    public static final IntegerProperty ROTATION = BlockStateProperties.ROTATION_16;

    /** How many {@code rotation} values one step covers: 1 for 16-way, 2 for 8-way. */
    private final int stride;
    private final boolean toggleOnUse;

    private WbCuboidTurnBlock(BlockDefinition definition, Properties properties, int stride) {
        this.stride = stride;
        this.toggleOnUse = definition.options().toggleOnUse();
        super(definition, properties);
        registerDefaultState(defaultBlockState().setValue(ROTATION, 0));
    }

    public static WbCuboidTurnBlock sixteenWay(BlockDefinition definition, Properties properties) {
        return new WbCuboidTurnBlock(definition, properties, 1);
    }

    public static WbCuboidTurnBlock eightWay(BlockDefinition definition, Properties properties) {
        return new WbCuboidTurnBlock(definition, properties, 2);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ROTATION);
    }

    @Override
    protected int snowSinkLayers() {
        return 1;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        int steps = 16 / stride;
        int step = Mth.floor((double) (context.getRotation() * steps / 360.0F) + 0.5D) & (steps - 1);
        return super.getStateForPlacement(context).setValue(ROTATION, step * stride);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!toggleOnUse) {
            return InteractionResult.PASS;
        }
        InteractionResult toggled = super.useWithoutItem(state, level, pos, player, hit);
        if (toggled != InteractionResult.PASS || !CreativeToggle.allowed(player)) {
            return toggled;
        }
        int next = (state.getValue(ROTATION) + stride) & 15;
        return CreativeToggle.apply(state.setValue(ROTATION, next), level, pos, player);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(ROTATION, rotation.rotate(state.getValue(ROTATION), 16));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(ROTATION, mirror.mirror(state.getValue(ROTATION), 16));
    }

    @Override
    protected Direction shapeFacing(BlockState state) {
        Direction facing = Direction.EAST;
        for (int i = 0; i < state.getValue(ROTATION) / 4; i++) {
            facing = facing.getClockWise();
        }
        return facing;
    }
}
