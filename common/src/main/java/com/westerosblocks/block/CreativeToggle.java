package com.westerosblocks.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** Lets a builder in creative mode click a block with an empty hand to step through its states. */
public final class CreativeToggle {
    /** The wooden door sound, as a level event. */
    private static final int SOUND_EVENT = 1006;

    private CreativeToggle() {
    }

    public static boolean allowed(Player player) {
        return player.isCreative() && player.getMainHandItem().isEmpty();
    }

    public static InteractionResult cycle(BlockState state, Level level, BlockPos pos, Player player,
                                          Property<?> property) {
        if (property == null || !state.hasProperty(property) || !allowed(player)) {
            return InteractionResult.PASS;
        }
        return apply(state.cycle(property), level, pos, player);
    }

    /** Puts {@code state} in the world with the toggle sound. Check {@link #allowed} first. */
    public static InteractionResult apply(BlockState state, Level level, BlockPos pos, Player player) {
        level.setBlock(pos, state, Block.UPDATE_ALL);
        level.levelEvent(player, SOUND_EVENT, pos, 0);
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }
}
