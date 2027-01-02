package com.westerosblocks.entity.client;

import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.entity.custom.RopeEntity;
import com.westerosblocks.item.ModItems;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Matrix4f;

public class RopeRenderer extends EntityRenderer<RopeEntity> {

    private static final Identifier ROPE_TEXTURE = Identifier.of(WesterosBlocks.MOD_ID, "textures/entity/straight_rope.png");
    private static final Identifier CHAIN_TEXTURE = Identifier.of(WesterosBlocks.MOD_ID, "textures/entity/chain.png");
    private static final float HALF_WIDTH = 0.06F;
    private static final int SEGMENTS = 40;
    private static final float TEXTURE_REPEAT_PER_BLOCK = 1.0F;

    public RopeRenderer(EntityRendererFactory.Context context) {
        super(context);
    }

    @Override
    public void render(RopeEntity rope, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light) {
        Vec3d startWorld = rope.getStartWorldPoint();
        Vec3d endWorld = rope.getEndWorldPoint();
        // The matrix stands at the position between two ticks, not at getPos()
        Vec3d entityPos = new Vec3d(
                MathHelper.lerp(tickDelta, rope.lastRenderX, rope.getX()),
                MathHelper.lerp(tickDelta, rope.lastRenderY, rope.getY()),
                MathHelper.lerp(tickDelta, rope.lastRenderZ, rope.getZ()));
        Vec3d startLocal = startWorld.subtract(entityPos);
        Vec3d endLocal = endWorld.subtract(entityPos);
        Vec3d delta = endLocal.subtract(startLocal);
        double length = delta.length();
        double ax = Math.abs(delta.x);
        double ay = Math.abs(delta.y);
        double az = Math.abs(delta.z);
        float dirUvOffset = (ax + az) > ay ? 1.00F : 0.0F;
        if (length < 1e-6) {
            return;
        }
        Vec3d direction = delta.normalize();
        Vec3d arbitraryUp = Math.abs(direction.y) > 0.95
                ? new Vec3d(1, 0, 0)
                : new Vec3d(0, 1, 0);

        Vec3d right = direction.crossProduct(arbitraryUp).normalize();
        Vec3d up = right.crossProduct(direction).normalize();

        Identifier texture = getTexture(rope);
        RenderLayer layer = RenderLayer.getEntityCutoutNoCull(texture);
        VertexConsumer buffer = vertexConsumers.getBuffer(layer);

        matrices.push();
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f modelMatrix = entry.getPositionMatrix();

        int[] lightSamples = sampleLight(rope, length, light);
        // A rope without sag is straight, so it only needs a piece per light sample
        int segments = rope.getSag() == 0 ? lightSamples.length - 1 : SEGMENTS;
        Vec3d prevPoint = startLocal;
        int prevLight = lightSamples[0];
        float vCoord = dirUvOffset;

        for (int i = 1; i <= segments; i++) {
            float t = (float) i / segments;
            Vec3d currPoint = rope.getPointAt(t).subtract(entityPos);
            int currLight = lightAt(lightSamples, t);
            float segmentLength = (float) currPoint.subtract(prevPoint).length();
            float vNext = vCoord + segmentLength * TEXTURE_REPEAT_PER_BLOCK;
            drawTiledRibbon(buffer, modelMatrix, entry, prevPoint, currPoint, right, HALF_WIDTH, vCoord, vNext, prevLight, currLight);

            float crossPlaneOffset = rope.getVariant() == 1 ? 0.50F : 0.0F;
            drawTiledRibbon(buffer, modelMatrix, entry, prevPoint, currPoint, up, HALF_WIDTH, vCoord + crossPlaneOffset, vNext + crossPlaneOffset, prevLight, currLight);

            prevPoint = currPoint;
            prevLight = currLight;
            vCoord = vNext;
        }
        boolean lookingAt = isLookingAtThisRope(rope);
        if (lookingAt || shouldHighlightAllRopes()) {
            VertexConsumer lineVc = vertexConsumers.getBuffer(RenderLayer.getLines());
            Box localBox = rope.getBoundingBox().offset(-entityPos.x, -entityPos.y, -entityPos.z);
            if (lookingAt) {
                WorldRenderer.drawBox(matrices, lineVc, localBox, 1f, 1f, 1f, 1f);      // white when aimed
            } else {
                WorldRenderer.drawBox(matrices, lineVc, localBox, 0.2f, 0.9f, 1f, 1f);  // cyan finder
            }
        }
        matrices.pop();
        super.render(rope, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    /**
     * Light along the rope, one value per sample, evenly spaced. Points inside a solid block, such
     * as the wall a rope is tied to, are dark, so they take the light of the nearest open sample.
     */
    private static int[] sampleLight(RopeEntity rope, double length, int fallback) {
        World world = rope.getWorld();
        int[] light = new int[MathHelper.clamp(MathHelper.ceil(length / 2.0) + 1, 3, 17)];
        int last = -1;
        for (int i = 0; i < light.length; i++) {
            BlockPos pos = BlockPos.ofFloored(rope.getPointAt((double) i / (light.length - 1)));
            if (world.getBlockState(pos).isOpaqueFullCube(world, pos)) continue;
            light[i] = WorldRenderer.getLightmapCoordinates(world, pos);
            for (int j = last + 1; j < i; j++) {
                light[j] = last < 0 || i - j <= j - last ? light[i] : light[last];
            }
            last = i;
        }
        for (int j = last + 1; j < light.length; j++) {
            light[j] = last < 0 ? fallback : light[last];
        }
        return light;
    }

    private static int lightAt(int[] samples, float t) {
        float at = t * (samples.length - 1);
        int i = Math.min((int) at, samples.length - 2);
        return lerpLight(at - i, samples[i], samples[i + 1]);
    }

    private static int lerpLight(float delta, int a, int b) {
        if (a == b) return a;
        int block = (int) MathHelper.lerp(delta, a & 0xFFFF, b & 0xFFFF);
        int sky = (int) MathHelper.lerp(delta, a >> 16 & 0xFFFF, b >> 16 & 0xFFFF);
        return sky << 16 | block;
    }

    private static void drawTiledRibbon(VertexConsumer buffer, Matrix4f mat, MatrixStack.Entry entry,
                                        Vec3d p0, Vec3d p1, Vec3d normalAxis, float halfWidth,
                                        float v0, float v1, int light0, int light1) {
        int tile0 = (int) Math.floor(v0);
        int tile1 = (int) Math.floor(v1);
        float frac0 = MathHelper.fractionalPart(v0);
        float frac1 = MathHelper.fractionalPart(v1);

        if (tile0 == tile1) {
            drawSingleQuad(buffer, mat, entry, p0, p1, normalAxis, halfWidth, frac0, frac1, light0, light1);
        } else {
            float boundaryV = tile0 + 1.0f;
            float alpha = (boundaryV - v0) / (v1 - v0);
            alpha = MathHelper.clamp(alpha, 0.0f, 1.0f);
            Vec3d mid = p0.add(p1.subtract(p0).multiply(alpha));
            int lightMid = lerpLight(alpha, light0, light1);
            drawSingleQuad(buffer, mat, entry, p0, mid, normalAxis, halfWidth, frac0, 1.0f, light0, lightMid);
            drawTiledRibbon(buffer, mat, entry, mid, p1, normalAxis, halfWidth, boundaryV, v1, lightMid, light1);
        }
    }

    private static void drawSingleQuad(VertexConsumer vc, Matrix4f mat, MatrixStack.Entry entry,
                                       Vec3d p0, Vec3d p1, Vec3d axis, float halfWidth,
                                       float v0, float v1, int light0, int light1) {
        Vec3d offset = axis.multiply(halfWidth);
        Vec3d a0 = p0.add(offset);
        Vec3d b0 = p0.subtract(offset);
        Vec3d a1 = p1.add(offset);
        Vec3d b1 = p1.subtract(offset);
        float uSpan = 3.0f / 32.0f;
        float uCenter = 0.5f;
        float uLeft = MathHelper.clamp(uCenter - uSpan * 0.5f, 0.0f, 1.0f);
        float uRight = MathHelper.clamp(uCenter + uSpan * 0.5f, 0.0f, 1.0f);
        Vec3d normalVec = axis.normalize();
        float nx = (float) normalVec.x;
        float ny = (float) normalVec.y;
        float nz = (float) normalVec.z;

        vc.vertex(mat, (float) a0.x, (float) a0.y, (float) a0.z)
                .color(255, 255, 255, 255)
                .texture(uLeft, v0)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(light0)
                .normal(nx, ny, nz);
        vc.vertex(mat, (float) b0.x, (float) b0.y, (float) b0.z)
                .color(255, 255, 255, 255)
                .texture(uRight, v0)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(light0)
                .normal(nx, ny, nz);
        vc.vertex(mat, (float) b1.x, (float) b1.y, (float) b1.z)
                .color(255, 255, 255, 255)
                .texture(uRight, v1)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(light1)
                .normal(nx, ny, nz);
        vc.vertex(mat, (float) a1.x, (float) a1.y, (float) a1.z)
                .color(255, 255, 255, 255)
                .texture(uLeft, v1)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(light1)
                .normal(nx, ny, nz);
    }

    @Override
    public Identifier getTexture(RopeEntity entity) {
        return entity.getVariant() == 1 ? CHAIN_TEXTURE : ROPE_TEXTURE;
    }

    private boolean shouldHighlightAllRopes() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || !client.player.isCreative()) return false;
        return client.player.getMainHandStack().isOf(ModItems.ROPE)
                || client.player.getOffHandStack().isOf(ModItems.ROPE);
    }

    private boolean isLookingAtThisRope(RopeEntity entity) {
        MinecraftClient client = MinecraftClient.getInstance();
        HitResult hr = client.crosshairTarget;
        if (!(hr instanceof EntityHitResult ehr)) return false;
        return ehr.getEntity() == entity;
    }
}
