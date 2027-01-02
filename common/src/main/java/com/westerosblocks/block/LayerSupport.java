package com.westerosblocks.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * For blocks with {@code layerSensitive}: they carry the game's {@code layers} property
 * (1 to 8) and sit lower by one eighth of a block for each layer under 8, so that a plant
 * placed on snow, a bottom slab or a thin layer rests on it instead of floating.
 */
public final class LayerSupport {
    private LayerSupport() {
    }

    /** Implemented by layer blocks that things sink into a little, as they do into snow. */
    public interface SoftLayer {
        boolean isSoftLayer();
    }

    /** Makes the block's model and shapes follow its {@code layers} value. */
    public static void applyOffset(BlockBehaviour.Properties properties) {
        properties.offsetFunction = (state, pos) -> offset(state);
        properties.dynamicShape();
    }

    public static Vec3 offset(BlockState state) {
        if (!state.hasProperty(BlockStateProperties.LAYERS)) {
            return Vec3.ZERO;
        }
        int layers = state.getValue(BlockStateProperties.LAYERS);
        return layers >= 8 ? Vec3.ZERO : new Vec3(0, (layers - 8) / 8.0, 0);
    }

    public static VoxelShape offsetShape(VoxelShape shape, BlockState state) {
        double dy = offset(state).y;
        return dy == 0 ? shape : shape.move(0, dy, 0);
    }

    /**
     * The {@code layers} value for a block placed at {@code pos}, from what is under it.
     *
     * @param sinkIntoSoft layers to go down into snow or a soft layer block
     */
    public static int layersFromBelow(BlockGetter level, BlockPos pos, int sinkIntoSoft) {
        BlockState below = level.getBlockState(pos.below());
        int layers = 8;
        if (below.hasProperty(BlockStateProperties.LAYERS)) {
            layers = below.getValue(BlockStateProperties.LAYERS);
            boolean soft = below.getBlock() instanceof SnowLayerBlock
                    || (below.getBlock() instanceof SoftLayer layer && layer.isSoftLayer());
            if (soft) {
                layers -= sinkIntoSoft;
            }
        } else if (below.getBlock() instanceof SlabBlock && below.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.BOTTOM) {
            layers = 4;
        }
        return Math.clamp(layers, 1, 8);
    }
}
