package com.westerosblocks.test;

import com.westerosblocks.entity.ModEntities;
import com.westerosblocks.entity.custom.RopeEntity;
import com.westerosblocks.item.ModItems;
import com.westerosblocks.utils.ModProperties;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

/** Ropes, and hanging plants placed on them. */
public class RopeGameTest implements FabricGameTest {
    private static final Vec3d MIDDLE = new Vec3d(0.5, 0.5, 0.5);

    private static RopeEntity spawn(TestContext ctx, BlockPos start, BlockPos end, Vec3d offset, int tension) {
        RopeEntity rope = new RopeEntity(ctx.getWorld(), ctx.getAbsolutePos(start), offset, ctx.getAbsolutePos(end), offset);
        rope.setTensionLevel(tension);
        ctx.getWorld().spawnEntity(rope);
        return rope;
    }

    private static BlockState place(TestContext ctx, Block block, BlockPos pos) {
        PlayerEntity player = ctx.createMockPlayer(GameMode.CREATIVE);
        BlockPos at = ctx.getAbsolutePos(pos);
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(at), Direction.UP, at, false);
        return block.getPlacementState(new ItemPlacementContext(player, Hand.MAIN_HAND, new ItemStack(block), hit));
    }

    /** The clickable box is on the curve, for every tension. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void boxFollowsTheSag(TestContext ctx) {
        RopeEntity rope = spawn(ctx, new BlockPos(0, 7, 2), new BlockPos(6, 7, 2), MIDDLE, 6);
        double top = ctx.getAbsolutePos(new BlockPos(0, 7, 2)).getY() + 0.5;
        double[] sag = {5.5, 4, 3, 2, 1, 0.5, 0};
        for (int level = 0; level < sag.length; level++) {
            rope.setTensionLevel(level);
            ctx.assertTrue(Math.abs(rope.getBoundingBox().getCenter().y - (top - sag[level])) < 1e-4,
                    "tension " + level + ": box at " + rope.getBoundingBox());
        }
        ctx.complete();
    }

    /** A rope saved in one place and loaded in another moves as a whole; loaded in place it stays. */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 60)
    public void pastedRopeStaysWherePasted(TestContext ctx) {
        RopeEntity rope = spawn(ctx, new BlockPos(0, 5, 1), new BlockPos(5, 6, 1), new Vec3d(0.25, 1, 0.75), 3);
        Entity moved = copy(ctx, rope, true);
        moved.setPosition(rope.getPos().add(1, -2, 4));
        Entity same = copy(ctx, rope, true);
        // saved by an older version, which kept the middle of the straight line as position
        Entity old = copy(ctx, rope, false);
        old.setPosition(rope.getPos().add(0, 2, 0));
        ctx.waitAndRun(25, () -> {
            check(ctx, moved, rope, new Vec3d(1, -2, 4));
            check(ctx, same, rope, Vec3d.ZERO);
            check(ctx, old, rope, Vec3d.ZERO);
            ctx.complete();
        });
    }

    private static Entity copy(TestContext ctx, RopeEntity rope, boolean newFormat) {
        NbtCompound nbt = new NbtCompound();
        rope.saveSelfNbt(nbt);
        nbt.remove("UUID");
        if (!newFormat) for (String key : new String[]{"SavedX", "SavedY", "SavedZ"}) nbt.remove(key);
        Entity copy = EntityType.getEntityFromNbt(nbt, ctx.getWorld()).orElseThrow();
        ctx.getWorld().spawnEntity(copy);
        return copy;
    }

    private static void check(TestContext ctx, Entity copy, RopeEntity rope, Vec3d moved) {
        RopeEntity c = (RopeEntity) copy;
        ctx.assertTrue(c.isAlive() && c.getStartWorldPoint().distanceTo(rope.getStartWorldPoint().add(moved)) < 1e-4
                && c.getEndWorldPoint().distanceTo(rope.getEndWorldPoint().add(moved)) < 1e-4
                && c.getPos().distanceTo(rope.getPos().add(moved)) < 1e-3, "expected shift " + moved + ", got "
                + c.getStartWorldPoint().subtract(rope.getStartWorldPoint()) + " at " + c.getPos());
    }

    /** Sneak-clicking an end finds the nearest rope there, also when the rope is long. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void tensionOfALongRope(TestContext ctx) {
        BlockPos end = new BlockPos(1, 2, 1);
        ctx.setBlockState(end, Blocks.STONE);
        RopeEntity longRope = spawn(ctx, end, end.add(0, 60, 1), MIDDLE, 6);
        RopeEntity beside = spawn(ctx, end.up(), end.add(3, 1, 0), MIDDLE, 6);
        PlayerEntity player = ctx.createMockPlayer(GameMode.CREATIVE);
        player.setSneaking(true);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModItems.ROPE));
        BlockPos at = ctx.getAbsolutePos(end);
        ModItems.ROPE.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(at), Direction.NORTH, at, false)));
        ctx.assertTrue(longRope.getTensionLevel() == 0 && beside.getTensionLevel() == 6,
                "long " + longRope.getTensionLevel() + ", beside " + beside.getTensionLevel());
        longRope.discard();
        beside.discard();
        ctx.complete();
    }

    /** Hanging plants take the height of the rope, and hang from the top without one. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void plantsHangFromTheRope(TestContext ctx) {
        int plants = 0;
        for (Block block : Registries.BLOCK) {
            if (!block.getDefaultState().contains(ModProperties.LAYER)) continue;
            plants++;
            ctx.assertTrue(block.getDefaultState().get(ModProperties.LAYER) == 0, block + " default");
            ctx.assertTrue(place(ctx, block, new BlockPos(3, 3, 3)).get(ModProperties.LAYER) == 0, block + " without rope");
        }
        ctx.assertTrue(plants == 20, "expected 20 hanging plants, saw " + plants);

        Block dill = Registries.BLOCK.get(com.westerosblocks.WesterosBlocks.id("hanging_dill"));
        for (int layer = 0; layer <= 7; layer++) {
            Vec3d offset = new Vec3d(0.5, 1 - layer / 8.0, 0.5);
            RopeEntity rope = spawn(ctx, new BlockPos(0, 3, 3), new BlockPos(6, 3, 3), offset, 6);
            ctx.assertTrue(place(ctx, dill, new BlockPos(3, 3, 3)).get(ModProperties.LAYER) == layer, "tight rope, layer " + layer);
            ctx.assertTrue(place(ctx, dill, new BlockPos(3, 3, 5)).get(ModProperties.LAYER) == 0, "beside the rope");
            rope.discard();
        }
        // 1 block of sag: the middle of the rope is one block lower, and the block above it is free
        RopeEntity rope = spawn(ctx, new BlockPos(0, 4, 3), new BlockPos(6, 4, 3), MIDDLE, 4);
        ctx.assertTrue(place(ctx, dill, new BlockPos(3, 3, 3)).get(ModProperties.LAYER) == 4, "saggy rope");
        ctx.assertTrue(place(ctx, dill, new BlockPos(3, 4, 3)).get(ModProperties.LAYER) == 0, "above a saggy rope");
        rope.discard();
        ctx.complete();
    }
}
