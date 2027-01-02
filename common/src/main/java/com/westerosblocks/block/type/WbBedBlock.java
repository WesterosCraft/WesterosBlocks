package com.westerosblocks.block.type;

import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block type {@code bed}: the vanilla bed, two blocks long, drawn from ordinary models. It
 * has no block entity; vanilla only uses one to draw its own beds.
 */
public class WbBedBlock extends BedBlock {
    private final BlockDefinition definition;

    public WbBedBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        super(DyeColor.RED, properties);
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return null;
    }
}
