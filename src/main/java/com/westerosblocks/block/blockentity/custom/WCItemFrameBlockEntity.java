package com.westerosblocks.block.blockentity.custom;

import com.westerosblocks.block.blockentity.ModBlockEntities;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

/** Holds the item shown by a {@link com.westerosblocks.block.custom.WCItemFrameBlock} and its turn (0-7, 45 degrees each). */
public class WCItemFrameBlockEntity extends BlockEntity {
    private ItemStack item = ItemStack.EMPTY;
    private int rotation = 0;

    public WCItemFrameBlockEntity(BlockPos pos, BlockState state, String blockName) {
        super(ModBlockEntities.getBlockEntityType(blockName), pos, state);
    }

    public ItemStack getItem() {
        return item;
    }

    public int getRotation() {
        return rotation;
    }

    public void setItem(ItemStack stack) {
        this.item = stack;
        this.rotation = 0;
        changed();
    }

    public void setRotation(int rotation) {
        this.rotation = rotation & 7;
        changed();
    }

    /** Empties the frame without dropping anything (creative break). */
    public void clearSilently() {
        this.item = ItemStack.EMPTY;
    }

    private void changed() {
        markDirty();
        if (world != null) {
            world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_ALL);
        }
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.writeNbt(nbt, registries);
        if (!item.isEmpty()) {
            nbt.put("Item", item.encode(registries));
        }
        nbt.putByte("ItemRotation", (byte) rotation);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt, registries);
        item = nbt.contains("Item") ? ItemStack.fromNbtOrEmpty(registries, nbt.getCompound("Item")) : ItemStack.EMPTY;
        rotation = nbt.getByte("ItemRotation") & 7;
    }

    @Override
    public @Nullable Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        return createNbt(registries);
    }
}
