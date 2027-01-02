package com.westerosblocks.block.type;

import com.westerosblocks.block.BlockSettings;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Block type {@code web}: like a plant, but it slows whoever walks into it the way a
 * cobweb does (unless {@code noInWeb}), does not break at once, and its outline is the
 * whole block, or as tall as its {@code layers}.
 */
public class WbWebBlock extends WbPlantBlock {
    private final boolean slows;

    public WbWebBlock(BlockDefinition definition, Properties properties) {
        super(definition, properties);
        this.slows = !definition.options().noInWeb();
    }

    public static void settings(BlockDefinition definition, Properties properties) {
        properties.noCollision();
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
