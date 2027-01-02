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

    /** Editors turn the position, yaw and pitch of what they paste; the ends must turn with them. */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 60)
    public void turnedAndFlippedRopes(TestContext ctx) {
        RopeEntity rope = spawn(ctx, new BlockPos(1, 5, 2), new BlockPos(6, 6, 3), new Vec3d(0.25, 1, 0.75), 3);
        Vec3d pivot = Vec3d.ofCenter(ctx.getAbsolutePos(new BlockPos(3, 4, 3)));
        int[][] turns = {{0, -1, 1, 0, 1}, {-1, 0, 0, -1, 1}, {0, 1, -1, 0, 1}, {-1, 0, 0, 1, 1}, {1, 0, 0, -1, 1}, {1, 0, 0, 1, -1}};
        ctx.waitAndRun(2, () -> {
            java.util.List<Runnable> checks = new java.util.ArrayList<>();
            for (int[] m : turns) {
                java.util.function.UnaryOperator<Vec3d> turn = v -> new Vec3d(m[0] * v.x + m[1] * v.z, m[4] * v.y, m[2] * v.x + m[3] * v.z);
                RopeEntity copy = (RopeEntity) copy(ctx, rope, true);
                Vec3d pos = turn.apply(rope.getPos().subtract(pivot)).add(pivot);
                Vec3d dir = turn.apply(rope.getRotationVector());
                copy.refreshPositionAndAngles(pos.x, pos.y, pos.z, (float) Math.toDegrees(Math.atan2(-dir.x, dir.z)), (float) Math.toDegrees(-Math.asin(dir.y)));
                checks.add(() -> {
                    String name = java.util.Arrays.toString(m);
                    Vec3d start = turn.apply(rope.getStartWorldPoint().subtract(pivot)).add(pivot);
                    Vec3d end = turn.apply(rope.getEndWorldPoint().subtract(pivot)).add(pivot);
                    BlockPos block = BlockPos.ofFloored(turn.apply(Vec3d.ofCenter(rope.getStart()).subtract(pivot)).add(pivot));
                    ctx.assertTrue(copy.getStartWorldPoint().distanceTo(start) < 1e-3 && copy.getEndWorldPoint().distanceTo(end) < 1e-3,
                            name + ": " + copy.getStartWorldPoint() + " to " + copy.getEndWorldPoint() + ", want " + start + " to " + end);
                    ctx.assertTrue(copy.getStart().equals(block), name + ": tied to " + copy.getStart() + ", want " + block);
                });
            }
            ctx.waitAndRun(25, () -> {
                checks.forEach(Runnable::run);
                ctx.complete();
            });
        });
    }

    /** Aiming at a rope hangs the plant there; blocks that are in the way are never replaced. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void clickingARopeHangsAPlant(TestContext ctx) {
        ItemStack dill = new ItemStack(Registries.BLOCK.get(com.westerosblocks.WesterosBlocks.id("hanging_dill")));
        RopeEntity rope = spawn(ctx, new BlockPos(0, 3, 4), new BlockPos(6, 3, 4), MIDDLE, 6);
        PlayerEntity player = ctx.createMockPlayer(GameMode.CREATIVE);
        player.setStackInHand(Hand.MAIN_HAND, dill);
        Vec3d feet = Vec3d.ofBottomCenter(ctx.getAbsolutePos(new BlockPos(2, 2, 1)));
        player.refreshPositionAndAngles(feet.x, feet.y, feet.z, 0, 0);
        BlockPos spot = new BlockPos(2, 3, 4);

        aim(ctx, player, spot, 1.5);
        dill.use(ctx.getWorld(), player, Hand.MAIN_HAND);
        ctx.expectBlock(Blocks.AIR, spot);
        ctx.expectBlock(Blocks.AIR, spot.up());

        aim(ctx, player, spot, 0.5);
        for (Block inTheWay : new Block[]{Blocks.STONE, Blocks.SHORT_GRASS, Blocks.WATER}) {
            ctx.setBlockState(spot, inTheWay);
            dill.use(ctx.getWorld(), player, Hand.MAIN_HAND);
            ctx.expectBlock(inTheWay, spot);
        }
        ctx.setBlockState(spot, Blocks.AIR);
        player.setSneaking(true);
        dill.use(ctx.getWorld(), player, Hand.MAIN_HAND);
        ctx.expectBlock(Blocks.AIR, spot);
        player.setSneaking(false);

        // A wall right behind the rope is what the game reports as clicked
        ctx.setBlockState(spot.south(), Blocks.STONE);
        BlockPos wall = ctx.getAbsolutePos(spot.south());
        dill.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, new BlockHitResult(Vec3d.ofCenter(wall).add(0, 0, -0.5), Direction.NORTH, wall, false)));
        BlockState hung = ctx.getBlockState(spot);
        ctx.assertTrue(hung.contains(ModProperties.LAYER) && hung.get(ModProperties.LAYER) == 4, "hung " + hung);

        // With a plant there already, a second click changes nothing
        dill.use(ctx.getWorld(), player, Hand.MAIN_HAND);
        ctx.assertTrue(ctx.getBlockState(spot) == hung && rope.isAlive(), "second click changed the rope or plant");

        // Away from the rope, a click on a block places as always
        BlockPos floor = new BlockPos(5, 1, 1);
        ctx.setBlockState(floor, Blocks.STONE);
        player.setPitch(80);
        BlockPos at = ctx.getAbsolutePos(floor);
        dill.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, new BlockHitResult(Vec3d.ofCenter(at).add(0, 0.5, 0), Direction.UP, at, false)));
        ctx.assertTrue(ctx.getBlockState(floor.up()).contains(ModProperties.LAYER) && ctx.getBlockState(floor.up()).get(ModProperties.LAYER) == 0, "normal placing");
        rope.discard();
        ctx.complete();
    }

    private static void aim(TestContext ctx, PlayerEntity player, BlockPos at, double height) {
        Vec3d d = Vec3d.ofBottomCenter(ctx.getAbsolutePos(at)).add(0, height, 0).subtract(player.getEyePos());
        player.setYaw((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        player.setPitch((float) Math.toDegrees(-Math.atan2(d.y, d.horizontalLength())));
    }
}
