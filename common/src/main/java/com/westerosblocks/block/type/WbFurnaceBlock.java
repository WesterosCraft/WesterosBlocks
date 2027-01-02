package com.westerosblocks.block.type;

import com.westerosblocks.block.entity.WbFurnaceBlockEntity;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block type {@code furnace}: looks and opens like the game's furnace. An {@code alwaysOn}
 * one always glows, smokes and crackles; the others do when {@code lit}.
 *
 * <p>As in the 1.21.1 mod it does not smelt: the game only runs a furnace whose block
 * entity is the game's own furnace type, and these have their own.
 */
public class WbFurnaceBlock extends FurnaceBlock {
    private final BlockDefinition definition;
    private final boolean alwaysOn;

    public WbFurnaceBlock(BlockDefinition definition, Properties properties) {
        this.definition = definition;
        this.alwaysOn = definition.options().alwaysOn();
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    public static void settings(BlockDefinition definition, Properties properties) {
        int light = definition.luminance();
        if (light > 0) {
            boolean alwaysOn = definition.options().alwaysOn();
            properties.lightLevel(state -> alwaysOn || state.getValue(LIT) ? light : 0);
        }
    }

    public BlockDefinition definition() {
        return definition;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WbFurnaceBlockEntity(definition, pos, state);
    }

    @Override
    protected void openContainer(Level level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof MenuProvider menu) {
            player.openMenu(menu);
            player.awardStat(Stats.INTERACT_WITH_FURNACE);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!alwaysOn && !state.getValue(LIT)) {
            return;
        }
        double x = pos.getX() + 0.5;
        double y = pos.getY();
        double z = pos.getZ() + 0.5;
        if (random.nextDouble() < 0.1) {
            level.playLocalSound(x, y, z, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0F, 1.0F, false);
        }
        Direction facing = state.getValue(FACING);
        Direction.Axis axis = facing.getAxis();
        double along = random.nextDouble() * 0.6 - 0.3;
        double dx = axis == Direction.Axis.X ? facing.getStepX() * 0.52 : along;
        double dy = random.nextDouble() * 6.0 / 16.0;
        double dz = axis == Direction.Axis.Z ? facing.getStepZ() * 0.52 : along;
        level.addParticle(ParticleTypes.SMOKE, x + dx, y + dy, z + dz, 0.0, 0.0, 0.0);
        level.addParticle(ParticleTypes.FLAME, x + dx, y + dy, z + dz, 0.0, 0.0, 0.0);
    }
}
