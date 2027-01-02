package com.westerosblocks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.westerosblocks.block.entity.WbItemFrameBlockEntity;
import com.westerosblocks.block.type.WbItemFrameBlock;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

/** Draws the item an {@code item-frame} block holds, flat against the face the frame is on. */
public class ItemFrameRenderer implements BlockEntityRenderer<WbItemFrameBlockEntity, ItemFrameRenderer.State> {
    /** What one frame needs to be drawn. */
    public static class State extends BlockEntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        Direction facing = Direction.NORTH;
        int rotation;
    }

    private final ItemModelResolver items;

    public ItemFrameRenderer(BlockEntityRendererProvider.Context context) {
        items = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(WbItemFrameBlockEntity frame, State state, float partialTick, Vec3 camera,
                                   ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderState.extractBase(frame, state, breaking);
        state.facing = frame.getBlockState().getValue(WbItemFrameBlock.FACING);
        state.rotation = frame.rotation();
        items.updateForTopItem(state.item, frame.item(), ItemDisplayContext.FIXED, frame.getLevel(), null,
                (int) frame.getBlockPos().asLong());
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.item.isEmpty()) {
            return;
        }
        Direction facing = state.facing;
        float pitch = facing == Direction.UP ? -90.0F : facing == Direction.DOWN ? 90.0F : 0.0F;
        float yaw = facing.getAxis().isHorizontal() ? facing.toYRot() : 0.0F;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        pose.translate(0.0F, 0.0F, 0.5F);
        pose.mulPose(Axis.ZP.rotationDegrees(state.rotation * 45.0F));
        pose.scale(0.5F, 0.5F, 0.5F);
        state.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
