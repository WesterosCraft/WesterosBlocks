package com.westerosblocks.block.entity;

import com.westerosblocks.block.ModBlockEntities;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What an {@code item-frame} block holds: one item and how far it is turned, in eighths.
 * Saved as {@code Item} and {@code ItemRotation}, the names existing worlds use.
 */
public class WbItemFrameBlockEntity extends BlockEntity {
    private ItemStack item = ItemStack.EMPTY;
    private int rotation;

    public WbItemFrameBlockEntity(BlockDefinition definition, BlockPos pos, BlockState state) {
        super(ModBlockEntities.type(definition), pos, state);
    }

    public ItemStack item() {
        return item;
    }

    public int rotation() {
        return rotation;
    }

    /** Puts an item in the frame, upright. */
    public void setItem(ItemStack stack) {
        item = stack;
        rotation = 0;
        changed();
    }

    public void setRotation(int eighths) {
        rotation = eighths & 7;
        changed();
    }

    /** Empties the frame without telling anyone, so that breaking it drops nothing. */
    public void clearSilently() {
        item = ItemStack.EMPTY;
    }

    private void changed() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !item.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), item);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!item.isEmpty()) {
            output.store("Item", ItemStack.CODEC, item);
        }
        output.putByte("ItemRotation", (byte) rotation);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        item = input.read("Item", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        rotation = input.getByteOr("ItemRotation", (byte) 0) & 7;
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
