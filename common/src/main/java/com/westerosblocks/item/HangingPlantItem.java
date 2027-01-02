package com.westerosblocks.item;

import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.entity.RopeEntity;
import com.westerosblocks.platform.Platform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The item of a hanging plant. Aimed at a rope, it is placed in the empty block the rope runs
 * through there, so it needs no other block to click. In every other case, and when sneaking,
 * it is placed like any block.
 */
public class HangingPlantItem extends WbBlockItem {
    public HangingPlantItem(Block block, BlockDefinition definition, Item.Properties properties) {
        super(block, definition, properties);
    }

    /** A block was clicked; the rope counts when it is in front of that block. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null) {
            InteractionResult onRope = hangOnRope(context.getLevel(), player, context.getHand(),
                    context.getClickLocation());
            if (onRope != InteractionResult.PASS) {
                return onRope;
            }
        }
        return super.useOn(context);
    }

    /** No block was clicked: the air, or a rope's own click box. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return hangOnRope(level, player, hand, player.pick(player.blockInteractionRange(), 1.0F, false).getLocation());
    }

    /** PASS when no rope with an empty block is aimed at, closer than {@code limit}. */
    private InteractionResult hangOnRope(Level level, Player player, InteractionHand hand, Vec3 limit) {
        if (player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        Vec3 eye = player.getEyePosition();
        BlockPos pos = RopeEntity.aimedBlock(level, eye, player.getViewVector(1.0F), eye.distanceTo(limit));
        if (pos == null || !level.getBlockState(pos).isAir()) {
            return InteractionResult.PASS;
        }
        // The same checks a click on a block gets, so protected places stay protected
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.DOWN, pos, false);
        if (!player.mayBuild() || !level.mayInteract(player, pos)) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide() && !Platform.INSTANCE.mayUseBlock(player, level, hand, hit)) {
            return InteractionResult.FAIL;
        }
        ItemStack stack = player.getItemInHand(hand);
        int count = stack.getCount();
        InteractionResult placed = place(new BlockPlaceContext(player, hand, stack, hit));
        if (player.isCreative()) {
            stack.setCount(count);
        }
        return placed;
    }
}
