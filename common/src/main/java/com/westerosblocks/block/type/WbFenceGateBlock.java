package com.westerosblocks.block.type;

import com.westerosblocks.block.CreativeToggle;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Block type {@code fencegate}: the game's fence gate. With {@code locked} only a builder
 * in creative mode with an empty hand can open or close it.
 */
public class WbFenceGateBlock extends FenceGateBlock {
    private final BlockDefinition definition;
    private final boolean locked;

    public WbFenceGateBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.locked = definition.options().locked();
        super(WoodType.OAK, properties);
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (locked && !CreativeToggle.allowed(player)) {
            return InteractionResult.PASS;
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }
}
