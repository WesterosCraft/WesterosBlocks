package com.westerosblocks.block.blockentity.client;

import com.westerosblocks.block.blockentity.custom.WCItemFrameBlockEntity;
import com.westerosblocks.block.custom.WCItemFrameBlock;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;

/** Draws the item the way vanilla draws an item in an invisible item frame. */
public class WCItemFrameBlockEntityRenderer implements BlockEntityRenderer<WCItemFrameBlockEntity> {
    private final ItemRenderer itemRenderer;

    public WCItemFrameBlockEntityRenderer(BlockEntityRendererFactory.Context ctx) {
        this.itemRenderer = ctx.getItemRenderer();
    }

    @Override
    public void render(WCItemFrameBlockEntity frame, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light, int overlay) {
        ItemStack item = frame.getItem();
        if (item.isEmpty()) {
            return;
        }
        Direction facing = frame.getCachedState().get(WCItemFrameBlock.FACING);
        float pitch = facing == Direction.UP ? -90.0F : facing == Direction.DOWN ? 90.0F : 0.0F;
        float yaw = facing.getAxis().isHorizontal() ? facing.asRotation() : 0.0F;

        matrices.push();
        matrices.translate(0.5F, 0.5F, 0.5F);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitch));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - yaw));
        matrices.translate(0.0F, 0.0F, 0.5F);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(frame.getRotation() * 45.0F));
        matrices.scale(0.5F, 0.5F, 0.5F);
        itemRenderer.renderItem(item, ModelTransformationMode.FIXED, light, OverlayTexture.DEFAULT_UV,
                matrices, vertexConsumers, frame.getWorld(), (int) frame.getPos().asLong());
        matrices.pop();
    }
}
