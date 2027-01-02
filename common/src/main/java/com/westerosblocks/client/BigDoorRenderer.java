package com.westerosblocks.client;

import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.block.entity.WbBigDoorBlockEntity;
import com.westerosblocks.block.type.WbBigDoorBlock;
import mod.azure.azurelib.animation.AzAnimatorConfig;
import mod.azure.azurelib.animation.controller.AzAnimationControllerContainer;
import mod.azure.azurelib.animation.impl.AzBlockAnimator;
import mod.azure.azurelib.model.AzBakedModel;
import mod.azure.azurelib.model.AzBone;
import mod.azure.azurelib.render.block.AzBlockEntityRenderer;
import mod.azure.azurelib.render.block.AzBlockEntityRendererConfig;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * Draws a {@code bigdoor} from its bottom centre block with AzureLib: the model
 * {@code geo/block/bigdoor.geo.json}, painted with the block's first texture, its two leaves
 * turned as far as the block entity says.
 */
public class BigDoorRenderer extends AzBlockEntityRenderer<WbBigDoorBlockEntity> {
    private static final Identifier MODEL = WesterosBlocks.id("geo/block/bigdoor.geo.json");
    private static final Identifier FALLBACK_TEXTURE = WesterosBlocks.id("textures/block/doors/bigdoor_test.png");
    private static final Identifier ANIMATIONS = WesterosBlocks.id("animations/block/bigdoor.animation.json");

    public BigDoorRenderer(BlockEntityRendererProvider.Context context) {
        super(AzBlockEntityRendererConfig.<WbBigDoorBlockEntity>builder(door -> MODEL, BigDoorRenderer::texture)
                .setAnimatorProvider(Animator::new)
                .build());
    }

    private static Identifier texture(WbBigDoorBlockEntity door) {
        if (door.getBlockState().getBlock() instanceof WbBigDoorBlock block) {
            List<String> textures = block.definition().textures();
            if (textures != null && !textures.isEmpty()) {
                return WesterosBlocks.id("textures/block/" + textures.getFirst() + ".png");
            }
        }
        return FALLBACK_TEXTURE;
    }

    /** Turns the bones {@code left_door} and {@code right_door}; the door has no keyframe animation. */
    private static class Animator extends AzBlockAnimator<WbBigDoorBlockEntity> {
        Animator() {
            super(AzAnimatorConfig.defaultConfig());
        }

        @Override
        public void registerControllers(AzAnimationControllerContainer<WbBigDoorBlockEntity> container) {
        }

        @Override
        public Identifier getAnimationLocation(WbBigDoorBlockEntity door) {
            return ANIMATIONS;
        }

        @Override
        public void setCustomAnimations(WbBigDoorBlockEntity door, float partialTick) {
            AzBakedModel model = context().boneCache().getBakedModel();
            if (model == null) {
                return;
            }
            float angle = door.angle(partialTick);
            AzBone left = model.getBoneOrNull("left_door");
            if (left != null) {
                left.setRotY(-angle);
            }
            AzBone right = model.getBoneOrNull("right_door");
            if (right != null) {
                right.setRotY(angle);
            }
        }
    }
}
