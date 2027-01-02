package com.westerosblocks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.entity.RopeEntity;
import com.westerosblocks.item.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * Draws a rope or chain as two crossed ribbons along a curve between its ends. The looser the
 * rope, the deeper the curve hangs. A box marks the rope's middle, the place to click, when
 * the player aims at it or holds the rope item in creative mode.
 */
public class RopeRenderer extends EntityRenderer<RopeEntity, RopeRenderer.State> {
    /** What one rope needs to be drawn. The ends are counted from the rope's own position. */
    public static class State extends EntityRenderState {
        Vec3 start = Vec3.ZERO;
        Vec3 end = Vec3.ZERO;
        float sag;
        boolean chain;
        /** Light at evenly spaced places along the rope, first at its start. */
        int[] light = {0, 0};
        /** 0 for no box, otherwise its colour. */
        int box;
    }

    private static final Identifier ROPE = WesterosBlocks.id("textures/entity/straight_rope.png");
    private static final Identifier CHAIN = WesterosBlocks.id("textures/entity/chain.png");
    private static final float HALF_WIDTH = 0.06F;
    private static final int SEGMENTS = 40;
    /** The strip of the picture the ribbon shows: three pixels of 32, in the middle. */
    private static final float U_LEFT = 0.5F - 1.5F / 32.0F;
    private static final float U_RIGHT = 0.5F + 1.5F / 32.0F;
    private static final int AIMED_AT = 0xFFFFFFFF;
    private static final int FINDER = 0xFF33E6FF;

    public RopeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    /** A rope reaches far from its own position, so it is drawn even when that is out of view. */
    @Override
    protected boolean affectedByCulling(RopeEntity rope) {
        return false;
    }

    @Override
    public void extractRenderState(RopeEntity rope, State state, float partialTick) {
        super.extractRenderState(rope, state, partialTick);
        Vec3 position = new Vec3(state.x, state.y, state.z);
        state.start = rope.startPoint().subtract(position);
        state.end = rope.endPoint().subtract(position);
        state.sag = (float) rope.sag();
        state.chain = rope.variant() == 1;
        state.light = lightAlong(rope, state.lightCoords);

        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (client.hitResult instanceof EntityHitResult hit && hit.getEntity() == rope) {
            state.box = AIMED_AT;
        } else if (player != null && player.isCreative() && (player.getMainHandItem().is(ModItems.ROPE.get())
                || player.getOffhandItem().is(ModItems.ROPE.get()))) {
            state.box = FINDER;
        } else {
            state.box = 0;
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        Vec3 along = state.end.subtract(state.start);
        if (along.lengthSqr() < 1e-12) {
            return;
        }
        Vec3 direction = along.normalize();
        Vec3 side = direction.cross(Math.abs(direction.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(direction).normalize();
        float sag = state.sag;
        int[] light = state.light;
        // A rope without sag is straight, so it only needs a piece per light sample
        int segments = sag == 0 ? light.length - 1 : SEGMENTS;
        // A rope that runs more level than upright starts one picture further along.
        float firstV = Math.abs(along.x) + Math.abs(along.z) > Math.abs(along.y) ? 1.0F : 0.0F;
        float crossShift = state.chain ? 0.5F : 0.0F;

        // The game lights the back of a two-sided face from the other side, which made the rope dark
        // from below. So each stretch is drawn once for each side, with faces seen from behind left out.
        collector.submitCustomGeometry(pose, RenderTypes.entityCutoutCull(state.chain ? CHAIN : ROPE), (at, buffer) -> {
            Vec3 previous = point(state, 0.0F, sag);
            int previousLight = light[0];
            float v = firstV;
            for (int i = 1; i <= segments; i++) {
                float part = (float) i / segments;
                Vec3 next = point(state, part, sag);
                int nextLight = lightAt(light, part);
                float nextV = v + (float) next.distanceTo(previous);
                ribbon(buffer, at, previous, next, side, v, nextV, previousLight, nextLight);
                ribbon(buffer, at, previous, next, up, v + crossShift, nextV + crossShift, previousLight, nextLight);
                previous = next;
                previousLight = nextLight;
                v = nextV;
            }
        });

        if (state.box != 0) {
            // The rope stands at the middle of its curve, where its click box is
            Vec3 middle = Vec3.ZERO;
            collector.submitCustomGeometry(pose, RenderTypes.lines(), (at, buffer) -> {
                PoseStack stack = new PoseStack();
                stack.last().set(at);
                ShapeRenderer.renderShape(stack, buffer,
                        Shapes.box(-0.25, -0.25, -0.25, 0.25, 0.25, 0.25), middle.x, middle.y, middle.z,
                        state.box, 2.0F);
            });
        }
        super.submit(state, pose, collector, camera);
    }

    /** A point on the curve, from its start at 0 to its end at 1. */
    private static Vec3 point(State state, float part, float sag) {
        return state.start.lerp(state.end, part).add(0, -Math.sin(part * Math.PI) * sag, 0);
    }

    /**
     * Light along the rope, one value per sample, evenly spaced. Places inside a solid block,
     * such as the wall a rope is tied to, are dark, so they take the light of the nearest open one.
     */
    private static int[] lightAlong(RopeEntity rope, int fallback) {
        Level level = rope.level();
        double length = rope.startPoint().distanceTo(rope.endPoint());
        int[] light = new int[Mth.clamp(Mth.ceil(length / 2.0) + 1, 3, 17)];
        int last = -1;
        for (int i = 0; i < light.length; i++) {
            BlockPos pos = BlockPos.containing(rope.pointAt((double) i / (light.length - 1)));
            if (level.getBlockState(pos).isSolidRender()) {
                continue;
            }
            light[i] = LevelRenderer.getLightCoords(level, pos);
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

    private static int lightAt(int[] samples, float part) {
        float at = part * (samples.length - 1);
        int i = Math.min((int) at, samples.length - 2);
        return mixLight(at - i, samples[i], samples[i + 1]);
    }

    /** Light between {@code a} and {@code b}; block light and sky light are mixed apart. */
    private static int mixLight(float part, int a, int b) {
        if (a == b) {
            return a;
        }
        int block = (int) Mth.lerp(part, a & 0xFFFF, b & 0xFFFF);
        int sky = (int) Mth.lerp(part, a >> 16 & 0xFFFF, b >> 16 & 0xFFFF);
        return sky << 16 | block;
    }

    /**
     * One flat stretch of ribbon from {@code from} to {@code to}, {@code across} wide. The
     * picture repeats once a block, so a stretch that runs past the picture's end is cut there.
     */
    private static void ribbon(VertexConsumer buffer, PoseStack.Pose at, Vec3 from, Vec3 to, Vec3 across,
                               float v, float nextV, int light, int nextLight) {
        int tile = Mth.floor(v);
        while (Mth.floor(nextV) != tile) {
            float edge = tile + 1.0F;
            float share = Mth.clamp((edge - v) / (nextV - v), 0.0F, 1.0F);
            Vec3 cut = from.lerp(to, share);
            int cutLight = mixLight(share, light, nextLight);
            quad(buffer, at, from, cut, across, v - tile, 1.0F, light, cutLight);
            from = cut;
            light = cutLight;
            v = edge;
            tile++;
        }
        quad(buffer, at, from, to, across, v - tile, nextV - tile, light, nextLight);
    }

    private static void quad(VertexConsumer buffer, PoseStack.Pose at, Vec3 from, Vec3 to, Vec3 across,
                             float v, float nextV, int light, int nextLight) {
        Vec3 half = across.scale(HALF_WIDTH);
        vertex(buffer, at, from.add(half), U_LEFT, v, across, light);
        vertex(buffer, at, from.subtract(half), U_RIGHT, v, across, light);
        vertex(buffer, at, to.subtract(half), U_RIGHT, nextV, across, nextLight);
        vertex(buffer, at, to.add(half), U_LEFT, nextV, across, nextLight);
        // The same stretch seen from its other side, lit the same way
        vertex(buffer, at, to.add(half), U_LEFT, nextV, across, nextLight);
        vertex(buffer, at, to.subtract(half), U_RIGHT, nextV, across, nextLight);
        vertex(buffer, at, from.subtract(half), U_RIGHT, v, across, light);
        vertex(buffer, at, from.add(half), U_LEFT, v, across, light);
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose at, Vec3 where, float u, float v, Vec3 normal,
                               int light) {
        buffer.addVertex(at, (float) where.x, (float) where.y, (float) where.z)
                .setColor(0xFFFFFFFF)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(at, (float) normal.x, (float) normal.y, (float) normal.z);
    }
}
