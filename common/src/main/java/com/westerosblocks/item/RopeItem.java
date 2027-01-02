package com.westerosblocks.item;

import com.westerosblocks.entity.RopeEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Consumer;

/**
 * Strings a rope between two points: use it on one block, then on another. The first point is
 * kept on the item until the second is chosen; sneaking and using the item on the air forgets
 * it. Sneaking and using it on a block a rope hangs from changes how tight that rope is.
 */
public class RopeItem extends Item {
    private static final String START = "RopeStartPos";
    private static final String START_WORLD = "RopeWorld";
    private static final String START_X = "RopeSOx";
    private static final String START_Y = "RopeSOy";
    private static final String START_Z = "RopeSOz";

    public RopeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = context.getItemInHand();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();

        if (player != null && player.isShiftKeyDown()) {
            RopeEntity rope = ropeAt(level, pos, context.getClickLocation());
            if (rope != null) {
                rope.cycleTension();
            }
            return tell(player, rope != null,
                    rope != null ? "Rope tension: " + rope.tensionName() : "No rope found on this anchor.");
        }

        Vec3 offset = onSurface(level, pos, context.getClickLocation(), context.getClickedFace())
                .subtract(Vec3.atLowerCornerOf(pos));
        CompoundTag data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        String world = level.dimension().identifier().toString();
        // A first point from another world is replaced by this one
        boolean hasStart = data.contains(START)
                && (!data.contains(START_WORLD) || data.getStringOr(START_WORLD, "").equals(world));
        if (!hasStart) {
            data.putString(START_WORLD, world);
            data.putLong(START, pos.asLong());
            data.putFloat(START_X, (float) offset.x);
            data.putFloat(START_Y, (float) offset.y);
            data.putFloat(START_Z, (float) offset.z);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
            return tell(player, true, "Point 1 set!  Select Point 2!");
        }

        BlockPos start = BlockPos.of(data.getLongOr(START, 0L));
        Vec3 startOffset = new Vec3(data.getFloatOr(START_X, 0.5F), data.getFloatOr(START_Y, 0.5F),
                data.getFloatOr(START_Z, 0.5F));
        if (start.equals(pos) && startOffset.distanceToSqr(offset) < 1e-6) {
            return tell(player, false, "Pick a different second point.");
        }
        level.addFreshEntity(new RopeEntity(level, start, startOffset, pos, offset));
        forgetStart(stack);
        return tell(player, true, "Rope connected!");
    }

    /** Sneaking and using the item on the air forgets the first point. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()
                || !stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains(START)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            forgetStart(stack);
            player.sendOverlayMessage(Component.literal("Point 1 cleared."));
        }
        return InteractionResult.SUCCESS;
    }

    private static void forgetStart(ItemStack stack) {
        CompoundTag data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        for (String key : new String[] {START, START_WORLD, START_X, START_Y, START_Z}) {
            data.remove(key);
        }
        if (data.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        }
    }

    private static InteractionResult tell(Player player, boolean worked, String message) {
        if (player != null) {
            player.sendOverlayMessage(Component.literal(message));
        }
        return worked ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.literal("Right-click rope, or sneak + right-click its end: change tension")
                .withStyle(ChatFormatting.GRAY));
        lines.accept(Component.literal("Empty hand on rope: cycle between rope and chain")
                .withStyle(ChatFormatting.GRAY));
        lines.accept(Component.literal("Sneak + right-click rope, or hit it: remove").withStyle(ChatFormatting.GRAY));
        lines.accept(Component.literal("Sneak + right-click air: cancel point 1").withStyle(ChatFormatting.GRAY));
    }

    /**
     * The point on the block's outline nearest to where the player clicked. A click that lands
     * inside one of the outline's boxes is moved out to the face that was clicked.
     */
    private static Vec3 onSurface(Level level, BlockPos pos, Vec3 click, Direction face) {
        VoxelShape shape = level.getBlockState(pos).getShape(level, pos);
        Vec3 corner = Vec3.atLowerCornerOf(pos);
        Vec3 local = click.subtract(corner);
        Vec3 best = null;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (AABB box : shape.toAabbs()) {
            double x = Mth.clamp(local.x, box.minX, box.maxX);
            double y = Mth.clamp(local.y, box.minY, box.maxY);
            double z = Mth.clamp(local.z, box.minZ, box.maxZ);
            boolean inside = local.x > box.minX && local.x < box.maxX && local.y > box.minY && local.y < box.maxY
                    && local.z > box.minZ && local.z < box.maxZ;
            if (inside) {
                switch (face) {
                    case EAST -> x = box.maxX;
                    case WEST -> x = box.minX;
                    case UP -> y = box.maxY;
                    case DOWN -> y = box.minY;
                    case SOUTH -> z = box.maxZ;
                    case NORTH -> z = box.minZ;
                }
            }
            Vec3 point = new Vec3(x, y, z);
            double distance = point.distanceToSqr(local);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = point;
            }
        }
        return best != null ? corner.add(best) : Vec3.atCenterOf(pos);
    }

    /** The rope with an end nearest to {@code click}, among ropes that end at or beside {@code anchor}. */
    private static RopeEntity ropeAt(Level level, BlockPos anchor, Vec3 click) {
        RopeEntity nearest = null;
        double best = Double.POSITIVE_INFINITY;
        for (RopeEntity rope : level.getEntitiesOfClass(RopeEntity.class,
                new AABB(anchor).inflate(RopeEntity.SEARCH_RANGE))) {
            if (!rope.start().closerThan(anchor, 1.5) && !rope.end().closerThan(anchor, 1.5)) {
                continue;
            }
            double distance = Math.min(rope.startPoint().distanceToSqr(click), rope.endPoint().distanceToSqr(click));
            if (distance < best) {
                best = distance;
                nearest = rope;
            }
        }
        return nearest;
    }
}
