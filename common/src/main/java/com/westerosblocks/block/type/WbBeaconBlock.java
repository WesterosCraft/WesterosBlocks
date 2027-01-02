package com.westerosblocks.block.type;

import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Block type {@code beacon}: the braziers. A cuboid block whose shape is the ash bed only,
 * whatever boxes the definition draws.
 */
public class WbBeaconBlock extends WbCuboidBlock {
    /** The lower edge is a float in the 1.21.1 mod; kept so the shape is the same to the last digit. */
    private static final VoxelShape ASH_BED = Shapes.box(0.125, 0.00625F, 0.1875, 0.875, 0.1875, 0.875);

    public WbBeaconBlock(BlockDefinition definition, Properties properties) {
        super(definition, properties);
    }

    @Override
    protected VoxelShape shapeFor(BlockState state) {
        return stateIndex(state) == 0 ? ASH_BED : super.shapeFor(state);
    }
}
