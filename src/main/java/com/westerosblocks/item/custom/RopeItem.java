package com.westerosblocks.item.custom;

import com.westerosblocks.entity.custom.RopeEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;

import java.util.List;

public class RopeItem extends Item {

    private static final String NBT_START_POS = "RopeStartPos";
    private static final String NBT_START_WORLD = "RopeWorld";
    private static final String NBT_START_OFFSET_X = "RopeSOx";
    private static final String NBT_START_OFFSET_Y = "RopeSOy";
    private static final String NBT_START_OFFSET_Z = "RopeSOz";

    public RopeItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        ItemStack stack = context.getStack();
        NbtCompound nbt = stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT).copyNbt();
        BlockPos clickedPos = context.getBlockPos();
        PlayerEntity player = context.getPlayer();
        Direction side = context.getSide();
        Vec3d hitPos = context.getHitPos();
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        mutable.set(clickedPos);
        Vec3d attachWorld = projectToOutline(world, mutable, world.getBlockState(mutable), hitPos, side);
        Vec3d attachOffset = attachWorld.subtract(Vec3d.of(mutable));
        if (player != null && player.isSneaking()) {
            RopeEntity rope = findRopeConnectedTo(world, clickedPos, hitPos);
            if (rope != null) {
                rope.cycleTensionLevel();
                player.sendMessage(Text.literal("Rope tension: " + rope.getTensionName()), true);
                return ActionResult.SUCCESS;
            } else {
                player.sendMessage(Text.literal("No rope found on this anchor."), true);
                return ActionResult.FAIL;
            }
        }
        String worldId = world.getRegistryKey().getValue().toString();
        // A start point from another world, or whose block is gone, is replaced by this one
        boolean startUsable = nbt.contains(NBT_START_POS)
                && (!nbt.contains(NBT_START_WORLD) || nbt.getString(NBT_START_WORLD).equals(worldId))
                && (RopeEntity.isUnsupportedAllowed()
                    || !world.getBlockState(BlockPos.fromLong(nbt.getLong(NBT_START_POS))).isAir());
        if (!startUsable) {
            nbt.putString(NBT_START_WORLD, worldId);
            nbt.putLong(NBT_START_POS, mutable.asLong());
            nbt.putFloat(NBT_START_OFFSET_X, (float) attachOffset.x);
            nbt.putFloat(NBT_START_OFFSET_Y, (float) attachOffset.y);
            nbt.putFloat(NBT_START_OFFSET_Z, (float) attachOffset.z);
            stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));

            if (player != null) {
                player.sendMessage(Text.literal("Point 1 set!  Select Point 2!"), true);
            }
            return ActionResult.SUCCESS;
        }
        BlockPos startPos = BlockPos.fromLong(nbt.getLong(NBT_START_POS));
        Vec3d startOffset = new Vec3d(
                nbt.getFloat(NBT_START_OFFSET_X),
                nbt.getFloat(NBT_START_OFFSET_Y),
                nbt.getFloat(NBT_START_OFFSET_Z)
        );
        if (startPos.equals(mutable) && startOffset.squaredDistanceTo(attachOffset) < 1e-6) {
            if (player != null) {
                player.sendMessage(Text.literal("Pick a different second point."), true);
            }
            return ActionResult.FAIL;
        }
        RopeEntity rope = new RopeEntity(world, startPos, startOffset, mutable.toImmutable(), attachOffset);
        world.spawnEntity(rope);
        clearStart(stack);

        if (player != null) {
            player.sendMessage(Text.literal("Rope connected!"), true);
        }
        return ActionResult.SUCCESS;
    }

    /** Sneak and right-click the air to forget the first point. */
    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        NbtComponent data = stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT);
        if (!player.isSneaking() || !data.contains(NBT_START_POS)) {
            return TypedActionResult.pass(stack);
        }
        if (!world.isClient) {
            clearStart(stack);
            player.sendMessage(Text.literal("Point 1 cleared."), true);
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.literal("Right-click rope, or sneak + right-click its end: change tension").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Empty hand on rope: cycle between rope and chain").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Sneak + right-click rope, or hit it: remove").formatted(Formatting.GRAY));
        tooltip.add(Text.literal("Sneak + right-click air: cancel point 1").formatted(Formatting.GRAY));
    }

    private static Vec3d projectToOutline(World world, BlockPos pos, net.minecraft.block.BlockState state,
                                          Vec3d hitWorld, Direction side) {
        VoxelShape shape = state.getOutlineShape(world, pos);
        if (shape.isEmpty()) {
            return Vec3d.ofCenter(pos);
        }
        Vec3d localHit = hitWorld.subtract(Vec3d.of(pos));
        double bestDist = Double.POSITIVE_INFINITY;
        Vec3d bestPoint = null;
        for (Box box : shape.getBoundingBoxes()) {
            double cx = MathHelper.clamp(localHit.x, box.minX, box.maxX);
            double cy = MathHelper.clamp(localHit.y, box.minY, box.maxY);
            double cz = MathHelper.clamp(localHit.z, box.minZ, box.maxZ);
            boolean inside = localHit.x > box.minX && localHit.x < box.maxX &&
                    localHit.y > box.minY && localHit.y < box.maxY &&
                    localHit.z > box.minZ && localHit.z < box.maxZ;
            if (inside) {
                if (side != null) {
                    switch (side) {
                        case EAST -> cx = box.maxX;
                        case WEST -> cx = box.minX;
                        case UP -> cy = box.maxY;
                        case DOWN -> cy = box.minY;
                        case SOUTH -> cz = box.maxZ;
                        case NORTH -> cz = box.minZ;
                    }
                } else {
                    double dxMin = Math.abs(localHit.x - box.minX);
                    double dxMax = Math.abs(box.maxX - localHit.x);
                    double dyMin = Math.abs(localHit.y - box.minY);
                    double dyMax = Math.abs(box.maxY - localHit.y);
                    double dzMin = Math.abs(localHit.z - box.minZ);
                    double dzMax = Math.abs(box.maxZ - localHit.z);
                    double min = dxMin;
                    cx = box.minX;
                    if (dxMax < min) {
                        min = dxMax;
                        cx = box.maxX;
                    }
                    if (dyMin < min) {
                        min = dyMin;
                        cy = box.minY;
                    }
                    if (dyMax < min) {
                        min = dyMax;
                        cy = box.maxY;
                    }
                    if (dzMin < min) {
                        min = dzMin;
                        cz = box.minZ;
                    }
                    if (dzMax < min) {
                        cz = box.maxZ;
                    }
                }
            }
            Vec3d candidate = new Vec3d(cx, cy, cz);
            double dist = candidate.squaredDistanceTo(localHit);
            if (dist < bestDist) {
                bestDist = dist;
                bestPoint = candidate;
            }
        }
        return bestPoint != null
                ? Vec3d.of(pos).add(bestPoint)
                : Vec3d.ofCenter(pos);
    }

    /** The rope with an end nearest to {@code hit}, among ropes that end at or beside {@code anchor}. */
    private static RopeEntity findRopeConnectedTo(World world, BlockPos anchor, Vec3d hit) {
        RopeEntity nearest = null;
        double best = Double.POSITIVE_INFINITY;
        for (RopeEntity rope : world.getEntitiesByClass(RopeEntity.class,
                new Box(anchor).expand(RopeEntity.SEARCH_RANGE), e -> true)) {
            if (!rope.getStart().isWithinDistance(anchor, 1.5) && !rope.getEnd().isWithinDistance(anchor, 1.5)) {
                continue;
            }
            double distance = Math.min(rope.getStartWorldPoint().squaredDistanceTo(hit),
                    rope.getEndWorldPoint().squaredDistanceTo(hit));
            if (distance < best) {
                best = distance;
                nearest = rope;
            }
        }
        return nearest;
    }

    private static void clearStart(ItemStack stack) {
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, nbt -> {
            for (String key : List.of(NBT_START_POS, NBT_START_WORLD, NBT_START_OFFSET_X, NBT_START_OFFSET_Y,
                    NBT_START_OFFSET_Z)) {
                nbt.remove(key);
            }
        });
    }
}
