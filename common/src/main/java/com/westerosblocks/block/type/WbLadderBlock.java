package com.westerosblocks.block.type;

import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Block type {@code ladder}: a vanilla ladder that nothing can be attached to. With
 * {@code allowUnsupported} it stays without a wall behind it. Whether it can be climbed is
 * decided by the {@code climbable} tag.
 */
public class WbLadderBlock extends LadderBlock {
    private final BlockDefinition definition;
    private final boolean allowUnsupported;

    public WbLadderBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.allowUnsupported = definition.options().allowUnsupported();
        super(properties);
    }

    public static void settings(BlockDefinition definition, Properties properties) {
        properties.noOcclusion();
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return allowUnsupported || super.canSurvive(state, level, pos);
    }
}
