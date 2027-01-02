package com.westerosblocks.item.custom;

import com.westerosblocks.entity.custom.RopeEntity;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * A hanging plant. Aimed at a rope, it is placed in the empty block the rope runs through there, so
 * it needs no other block to click. In every other case, and when sneaking, it is placed like any
 * block.
 */
public class HangingPlantItem extends WCBlockItem {

    public HangingPlantItem(Block block, Item.Settings settings) {
        super(block, settings);
    }

    /** A block was clicked; the rope counts when it is in front of that block. */
    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        if (player != null) {
            ActionResult onRope = hangOnRope(context.getWorld(), player, context.getHand(), context.getHitPos());
            if (onRope != ActionResult.PASS) return onRope;
        }
        return super.useOnBlock(context);
    }

    /** No block was clicked: the air, or a rope's own click box. */
    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        Vec3d limit = player.raycast(player.getBlockInteractionRange(), 1.0F, false).getPos();
        return new TypedActionResult<>(hangOnRope(world, player, hand, limit), stack);
    }

    /** PASS when no rope with an empty block is aimed at, closer than {@code limit}. */
    private ActionResult hangOnRope(World world, PlayerEntity player, Hand hand, Vec3d limit) {
        if (player.isSneaking()) return ActionResult.PASS;
        Vec3d eye = player.getEyePos();
        BlockPos pos = RopeEntity.findAimedBlock(world, eye, player.getRotationVec(1.0F), eye.distanceTo(limit));
        if (pos == null || !world.getBlockState(pos).isAir()) return ActionResult.PASS;

        // The same checks a click on a block gets, so protected places stay protected
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(pos), Direction.DOWN, pos, false);
        if (!player.getAbilities().allowModifyWorld || !world.canPlayerModifyAt(player, pos)) return ActionResult.FAIL;
        if (!world.isClient && UseBlockCallback.EVENT.invoker().interact(player, world, hand, hit) != ActionResult.PASS) {
            return ActionResult.FAIL;
        }
        ItemStack stack = player.getStackInHand(hand);
        int count = stack.getCount();
        ActionResult placed = this.place(new ItemPlacementContext(player, hand, stack, hit));
        if (player.isCreative()) stack.setCount(count);
        return placed;
    }
}
