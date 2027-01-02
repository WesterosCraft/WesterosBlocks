package com.westerosblocks.block.entity;

import com.westerosblocks.block.ModBlockEntities;
import com.westerosblocks.block.type.WbBigDoorBlock;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The swing of a {@code bigdoor}: which way its two leaves are moving and since when. Only the
 * door's bottom centre block has one. Saved as {@code SwingDir} and {@code SwingStartTick},
 * the names existing worlds use.
 */
public class WbBigDoorBlockEntity extends BlockEntity {
    /** How long the leaves take to open or close, in ticks. */
    public static final int SWING_TICKS = 40;
    /** How far an open leaf is turned, in degrees. */
    public static final float OPEN_DEGREES = 90.0F;

    /** Saved by name: do not rename. */
    public enum Swing {
        NONE, OPENING, CLOSING
    }

    private Swing swing = Swing.NONE;
    private long swingStart;

    public WbBigDoorBlockEntity(BlockDefinition definition, BlockPos pos, BlockState state) {
        super(ModBlockEntities.type(definition), pos, state);
    }

    /** Starts the leaves moving from where they are now, even in the middle of a swing. */
    public void startSwing(Player player, boolean opening) {
        if (level == null || level.isClientSide()) {
            return;
        }
        float degrees = switch (swing) {
            case OPENING -> progress(0.0F) * OPEN_DEGREES;
            case CLOSING -> (1.0F - progress(0.0F)) * OPEN_DEGREES;
            case NONE -> opening ? 0.0F : OPEN_DEGREES;
        };
        float eased = Mth.clamp(opening ? degrees / OPEN_DEGREES : 1.0F - degrees / OPEN_DEGREES, 0.0F, 1.0F);
        swing = opening ? Swing.OPENING : Swing.CLOSING;
        swingStart = level.getGameTime() - (long) (Mth.sqrt(eased) * SWING_TICKS);
        level.playSound(null, worldPosition, opening ? SoundEvents.WOODEN_DOOR_OPEN : SoundEvents.WOODEN_DOOR_CLOSE,
                SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.1F + 0.9F);
        level.gameEvent(player, opening ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, worldPosition);
        changed();
    }

    /** Ends a swing once its time is up. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, WbBigDoorBlockEntity door) {
        if (door.swing != Swing.NONE && level.getGameTime() - door.swingStart >= SWING_TICKS) {
            door.swing = Swing.NONE;
            door.changed();
        }
    }

    /** How far the leaves are turned right now, in radians: 0 is closed. */
    public float angle(float partialTick) {
        float degrees = switch (swing) {
            case OPENING -> progress(partialTick) * OPEN_DEGREES;
            case CLOSING -> (1.0F - progress(partialTick)) * OPEN_DEGREES;
            case NONE -> getBlockState().getValue(WbBigDoorBlock.OPEN) ? OPEN_DEGREES : 0.0F;
        };
        return degrees * Mth.DEG_TO_RAD;
    }

    /** How much of the swing is done, from 0 to 1, starting slowly. */
    private float progress(float partialTick) {
        if (level == null) {
            return 0.0F;
        }
        float part = Mth.clamp((level.getGameTime() - swingStart + partialTick) / SWING_TICKS, 0.0F, 1.0F);
        return part * part;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("SwingDir", swing.name());
        output.putLong("SwingStartTick", swingStart);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        try {
            swing = Swing.valueOf(input.getStringOr("SwingDir", "NONE"));
        } catch (IllegalArgumentException unknown) {
            swing = Swing.NONE;
        }
        swingStart = input.getLongOr("SwingStartTick", 0L);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }
}
