package com.westerosblocks.block.type;

import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.phys.BlockHitResult;

/** Block type {@code trapdoor}: the game's trapdoor. {@code locked} ones do not open by hand. */
public class WbTrapDoorBlock extends TrapDoorBlock {
    private final BlockDefinition definition;
    private final boolean locked;

    public WbTrapDoorBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.locked = definition.options().locked();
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
}
