package com.westerosblocks.block.type;

import com.westerosblocks.block.CreativeToggle;
import com.westerosblocks.block.WbProperties;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.entity.RopeEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.OptionalDouble;

/**
 * Block type {@code web}: like a plant, but it slows whoever walks into it the way a
 * cobweb does (unless {@code noInWeb}), does not break at once, and its outline is the
 * whole block, or as tall as its {@code layers}.
 *
 * <p>With {@code hangingLayer} it is a hanging plant and carries {@code layer}: 0 hangs from
 * the top of the block and each step is 2 pixels lower, so it can hang from a rope that
 * passes through the block. Placed where a rope passes, it takes the rope's height. A player
 * in creative mode with an empty hand clicks it to lower it a step, or sneaks to raise it.
 */
public class WbWebBlock extends WbPlantBlock {
    public static final IntegerProperty LAYER = WbProperties.LAYER;

    private final boolean slows;
    private final boolean hanging;

    public WbWebBlock(BlockDefinition definition, Properties properties) {
        this.slows = !definition.options().noInWeb();
        this.hanging = definition.options().hangingLayer();
        super(definition, properties);
        if (hanging) {
            registerDefaultState(defaultBlockState().setValue(LAYER, 0));
        }
    }

    public static void settings(BlockDefinition definition, Properties properties) {
        properties.noCollision();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        if (hanging) {
            builder.add(LAYER);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (hanging && state != null) {
            OptionalDouble rope = RopeEntity.heightInBlock(context.getLevel(), context.getClickedPos());
            if (rope.isPresent()) {
                int steps = (int) Math.round((1.0 - rope.getAsDouble()) * 8.0);
                state = state.setValue(LAYER, Mth.clamp(steps, 0, 7));
            }
        }
        return state;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        InteractionResult toggled = super.useWithoutItem(state, level, pos, player, hit);
        if (toggled != InteractionResult.PASS || !hanging || !CreativeToggle.allowed(player)) {
            return toggled;
        }
        int step = player.isShiftKeyDown() ? 7 : 1;
        return CreativeToggle.apply(state.setValue(LAYER, (state.getValue(LAYER) + step) % 8), level, pos, player);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
                                InsideBlockEffectApplier effects, boolean intersects) {
        if (!slows) {
            return;
        }
        boolean weaving = entity instanceof LivingEntity living && living.hasEffect(MobEffects.WEAVING);
        entity.makeStuckInBlock(state, weaving ? new Vec3(0.5, 0.25, 0.5) : new Vec3(0.25, 0.05, 0.25));
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type == PathComputationType.WATER && state.getFluidState().is(Fluids.WATER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return layerSensitive ? WbLayerBlock.SHAPES[state.getValue(LAYERS)] : Shapes.block();
    }
}
