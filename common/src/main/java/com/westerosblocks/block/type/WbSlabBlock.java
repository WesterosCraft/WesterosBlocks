package com.westerosblocks.block.type;

import com.westerosblocks.block.Traits;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** Block type {@code slab}: the game's slab, with optional {@code connectstate} and {@code state}. */
public class WbSlabBlock extends SlabBlock {
    private final BlockDefinition definition;
    private final Traits traits;

    public WbSlabBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.traits = Traits.of(definition).connectstate().state().build();
        super(properties);
        registerDefaultState(traits.defaults(defaultBlockState()));
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        traits.addTo(builder);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        return traits.use(state, level, pos, player);
    }
}
