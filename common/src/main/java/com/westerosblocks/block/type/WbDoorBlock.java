package com.westerosblocks.block.type;

import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Block type {@code door}: the game's door. {@code locked} doors do not open by hand, and
 * {@code allowUnsupported} doors can stand on anything, even air.
 */
public class WbDoorBlock extends DoorBlock {
    private final BlockDefinition definition;
    private final boolean locked;
    private final boolean allowUnsupported;

    public WbDoorBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.locked = definition.options().locked();
        this.allowUnsupported = definition.options().allowUnsupported();
        super(BlockSetType.OAK, properties);
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        return locked ? InteractionResult.PASS : super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (allowUnsupported && state.getValue(HALF) == DoubleBlockHalf.LOWER) {
            return true;
        }
        return super.canSurvive(state, level, pos);
    }
}
