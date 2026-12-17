package com.westerosblocks.block.custom;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.SnowBlock;
import net.minecraft.block.enums.SlabType;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/**
 * Layer support for blocks that keep one model for every height (cuboids, flowerbeds), turned on
 * per block with {@code options.layerSensitive}. The block gets the vanilla {@code layers}
 * property; 8, the default, means "no offset", so blocks saved before the property existed load
 * as 8 and look unchanged. Lower values draw the model and shapes lower by a model offset, so
 * the block sits on the layer block below it.
 *
 * <p>Plants ({@link WCPlantBlock}) do the same with one model per height instead.
 */
public final class LayerSupport {
    private LayerSupport() {}

    /**
     * Gives {@code settings} the layer model offset. Vanilla refuses an offset on a block with a
     * cached collision shape, so this also turns on dynamic bounds. The block must offset its own
     * outline and collision shapes with {@link #offsetShape}.
     */
    public static AbstractBlock.Settings applyOffset(AbstractBlock.Settings settings) {
        settings.offsetter = (state, world, pos) -> offset(state);
        return settings.dynamicBounds();
    }

    public static Vec3d offset(BlockState state) {
        if (!state.contains(Properties.LAYERS)) {
            return Vec3d.ZERO;
        }
        int layers = state.get(Properties.LAYERS);
        return layers >= 8 ? Vec3d.ZERO : new Vec3d(0, (layers - 8) / 8.0, 0);
    }

    public static VoxelShape offsetShape(VoxelShape shape, BlockState state) {
        double dy = offset(state).y;
        return dy == 0 ? shape : shape.offset(0, dy, 0);
    }

    /**
     * The {@code layers} value for a block placed at {@code pos}: the height of a layer block
     * below, 4 on a bottom slab, else 8. On snow and soft layer blocks it sinks {@code sinkIntoSoft}
     * layers into them (layer-sensitive plants sink 2), but never below 1.
     */
    public static int layersFromBelow(BlockView world, BlockPos pos, int sinkIntoSoft) {
        BlockState below = world.getBlockState(pos.down());
        int layers = 8;
        if (below.contains(Properties.LAYERS)) {
            layers = below.get(Properties.LAYERS);
            Block blk = below.getBlock();
            if (sinkIntoSoft > 0 && (blk instanceof SnowBlock || (blk instanceof WCLayerBlock layer && layer.softLayer))) {
                layers -= sinkIntoSoft;
            }
        } else if (below.getBlock() instanceof SlabBlock && below.get(Properties.SLAB_TYPE) == SlabType.BOTTOM) {
            layers = 4;
        }
        return Math.max(1, Math.min(8, layers));
    }
}
