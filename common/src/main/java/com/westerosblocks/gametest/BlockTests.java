package com.westerosblocks.gametest;

import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.block.ModBlocks;
import com.westerosblocks.block.entity.WbItemFrameBlockEntity;
import com.westerosblocks.block.type.WbBenchBlock;
import com.westerosblocks.block.type.WbBigDoorBlock;
import com.westerosblocks.block.type.WbWebBlock;
import com.westerosblocks.entity.ModEntities;
import com.westerosblocks.entity.RopeEntity;
import com.westerosblocks.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Tests that run inside a real server, in an empty space of eight blocks each way. Each loader
 * registers every entry of {@link #ALL} with its own game test system.
 */
public final class BlockTests {
    private BlockTests() {
    }

    /** Every test by name, in the order they are listed here. */
    public static final Map<String, Consumer<GameTestHelper>> ALL = new LinkedHashMap<>();

    static {
        ALL.put("every_block_can_be_placed", BlockTests::everyBlockCanBePlaced);
        ALL.put("turning_four_times_changes_nothing", BlockTests::turningFourTimesChangesNothing);
        ALL.put("mirroring_twice_changes_nothing", BlockTests::mirroringTwiceChangesNothing);
        ALL.put("fences_connect", BlockTests::fencesConnect);
        ALL.put("big_door_places_opens_and_breaks_as_one", BlockTests::bigDoor);
        ALL.put("chair_seats_a_player", BlockTests::chairSeatsPlayer);
        ALL.put("bench_slides_when_sneaking", BlockTests::benchSlides);
        ALL.put("item_frame_keeps_and_turns_an_item", BlockTests::itemFrame);
        ALL.put("rope_item_strings_a_rope", BlockTests::ropeItem);
        ALL.put("hanging_plant_hangs_from_a_rope", BlockTests::hangingPlant);
        ALL.put("rope_follows_a_move_and_a_turn", BlockTests::ropeFollows);
    }

    /** The helper's player has the game mode but not its abilities, which placing on NeoForge reads. */
    private static Player creativePlayer(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        GameType.CREATIVE.updatePlayerAbilities(player.getAbilities());
        return player;
    }

    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(WesterosBlocks.id(name));
    }

    /** Puts each block's default state in the world and reads it back, which also makes its block entity. */
    private static void everyBlockCanBePlaced(GameTestHelper helper) {
        BlockPos pos = new BlockPos(3, 3, 3);
        for (Supplier<Block> block : ModBlocks.all().values()) {
            BlockState state = block.get().defaultBlockState();
            helper.getLevel().setBlock(helper.absolutePos(pos), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            helper.assertBlockState(pos, state);
        }
        helper.getLevel().setBlock(helper.absolutePos(pos), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        helper.succeed();
    }

    private static void turningFourTimesChangesNothing(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Supplier<Block> block : ModBlocks.all().values()) {
            for (BlockState state : block.get().getStateDefinition().getPossibleStates()) {
                BlockState turned = state;
                for (int i = 0; i < 4; i++) {
                    turned = turned.rotate(Rotation.CLOCKWISE_90);
                }
                if (turned != state || state.rotate(Rotation.CLOCKWISE_180) != state.rotate(Rotation.CLOCKWISE_90)
                        .rotate(Rotation.CLOCKWISE_90)) {
                    wrong.add(state.toString());
                    break;
                }
            }
        }
        helper.assertTrue(wrong.isEmpty(), wrong.size() + " blocks do not come back after four turns: " + first(wrong));
        helper.succeed();
    }

    private static void mirroringTwiceChangesNothing(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Supplier<Block> block : ModBlocks.all().values()) {
            for (BlockState state : block.get().getStateDefinition().getPossibleStates()) {
                if (state.mirror(Mirror.FRONT_BACK).mirror(Mirror.FRONT_BACK) != state
                        || state.mirror(Mirror.LEFT_RIGHT).mirror(Mirror.LEFT_RIGHT) != state) {
                    wrong.add(state.toString());
                    break;
                }
            }
        }
        helper.assertTrue(wrong.isEmpty(), wrong.size() + " blocks do not come back after two flips: " + first(wrong));
        helper.succeed();
    }

    private static String first(List<String> names) {
        return String.join("; ", names.subList(0, Math.min(names.size(), 12)));
    }

    private static void fencesConnect(GameTestHelper helper) {
        helper.setBlock(1, 1, 1, block("arbor_brick_fence"));
        helper.setBlock(2, 1, 1, block("arbor_brick_fence"));
        helper.assertBlockProperty(new BlockPos(1, 1, 1), BlockStateProperties.EAST, true);
        helper.assertBlockProperty(new BlockPos(2, 1, 1), BlockStateProperties.WEST, true);
        helper.succeed();
    }

    private static void bigDoor(GameTestHelper helper) {
        Block door = block("big_door");
        Player player = creativePlayer(helper);
        helper.setBlock(new BlockPos(3, 0, 3), Blocks.STONE);
        // NeoForge places the item the player holds, so the door has to be in the hand.
        ItemStack doorItem = new ItemStack(door);
        player.setItemInHand(InteractionHand.MAIN_HAND, doorItem);
        helper.placeAt(player, doorItem, new BlockPos(3, 0, 3), Direction.UP);
        int parts = 0;
        BlockPos anyPart = null;
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 7, 7, 7)) {
            if (helper.getBlockState(pos).is(door)) {
                parts++;
                anyPart = pos.immutable();
            }
        }
        helper.assertTrue(parts == 9, "A placed big door is " + parts + " blocks, expected 9");
        helper.useBlock(anyPart, player);
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 7, 7, 7)) {
            BlockState state = helper.getBlockState(pos);
            helper.assertTrue(!state.is(door) || state.getValue(WbBigDoorBlock.OPEN), "A part stayed closed");
        }
        helper.destroyBlock(anyPart);
        helper.runAfterDelay(2, () -> {
            for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 7, 7, 7)) {
                helper.assertTrue(!helper.getBlockState(pos).is(door), "A part was left after the door broke");
            }
            helper.succeed();
        });
    }

    private static void chairSeatsPlayer(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, block("chair_oak"));
        helper.useBlock(pos, helper.makeMockPlayer(GameType.SURVIVAL));
        helper.assertEntitiesPresent(ModEntities.SEAT.get(), 1);
        helper.succeed();
    }

    private static void benchSlides(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, block("oak_bench"));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        helper.useBlock(pos, player);
        helper.assertBlockProperty(pos, WbBenchBlock.OFFSET, WbBenchBlock.Offset.RIGHT);
        helper.succeed();
    }

    private static void itemFrame(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, block("invisible_item_frame"));
        Player player = creativePlayer(helper);
        ItemStack diamond = new ItemStack(Items.DIAMOND);
        player.setItemInHand(InteractionHand.MAIN_HAND, diamond);
        // The helper's own "use" is an empty-handed click, so the click with an item is made here.
        BlockPos at = helper.absolutePos(pos);
        helper.getLevel().getBlockState(at).useItemOn(diamond, helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.SOUTH, at, false));
        WbItemFrameBlockEntity frame = helper.getBlockEntity(pos, WbItemFrameBlockEntity.class);
        helper.assertTrue(frame.item().is(Items.DIAMOND), "The frame did not take the item");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(pos, player);
        helper.assertTrue(frame.rotation() == 1, "The item did not turn");
        helper.succeed();
    }

    private static void ropeItem(GameTestHelper helper) {
        helper.setBlock(1, 1, 1, Blocks.STONE);
        helper.setBlock(5, 1, 1, Blocks.STONE);
        Player player = creativePlayer(helper);
        ItemStack rope = new ItemStack(ModItems.ROPE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, rope);
        helper.placeAt(player, rope, new BlockPos(1, 1, 1), Direction.UP);
        helper.placeAt(player, rope, new BlockPos(5, 1, 1), Direction.UP);
        helper.assertEntitiesPresent(ModEntities.ROPE.get(), 1);
        helper.succeed();
    }

    /** A rope runs level through the middle of the blocks from x 1 to 5, half way up. */
    private static RopeEntity levelRope(GameTestHelper helper) {
        Vec3 middle = new Vec3(0.5, 0.5, 0.5);
        RopeEntity rope = new RopeEntity(helper.getLevel(), helper.absolutePos(new BlockPos(1, 2, 3)), middle,
                helper.absolutePos(new BlockPos(5, 2, 3)), middle);
        helper.getLevel().addFreshEntity(rope);
        return rope;
    }

    private static void hangingPlant(GameTestHelper helper) {
        Block plant = block("garlic_strand");
        BlockPos pos = new BlockPos(3, 2, 3);
        helper.assertTrue(plant.defaultBlockState().getValue(WbWebBlock.LAYER) == 0, "A plant starts lowered");
        levelRope(helper);

        BlockPos aimed = RopeEntity.aimedBlock(helper.getLevel(), Vec3.atCenterOf(helper.absolutePos(new BlockPos(3, 2, 0))),
                new Vec3(0, 0, 1), 5.0);
        helper.assertTrue(helper.absolutePos(pos).equals(aimed), "Aiming at the rope found " + aimed);

        // Sneaking places it like any block, here under a stone; the rope passes half way up
        helper.setBlock(pos.above(), Blocks.STONE);
        Player player = creativePlayer(helper);
        ItemStack stack = new ItemStack(plant);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setShiftKeyDown(true);
        helper.placeAt(player, stack, pos.above(), Direction.DOWN);
        helper.assertBlockState(pos, plant.defaultBlockState().setValue(WbWebBlock.LAYER, 4));

        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(pos, player);
        helper.assertBlockState(pos, plant.defaultBlockState().setValue(WbWebBlock.LAYER, 5));
        player.setShiftKeyDown(true);
        helper.useBlock(pos, player);
        helper.useBlock(pos, player);
        helper.assertBlockState(pos, plant.defaultBlockState().setValue(WbWebBlock.LAYER, 3));
        helper.succeed();
    }

    /** Saves a rope, loads the copy somewhere else or turned, as an editor's paste does, and ticks it. */
    private static void ropeFollows(GameTestHelper helper) {
        RopeEntity rope = levelRope(helper);
        rope.tick();
        TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        rope.saveWithoutId(saved);
        Vec3 at = rope.position();

        CompoundTag moved = saved.buildResult().copy();
        moved.put("Pos", doubles(at.x + 10, at.y + 3, at.z - 7));
        RopeEntity copy = loaded(helper, moved);
        helper.assertTrue(copy.start().equals(rope.start().offset(10, 3, -7))
                && copy.end().equals(rope.end().offset(10, 3, -7)), "A moved rope kept its old ends: " + copy.start());

        CompoundTag turned = saved.buildResult().copy();
        ListTag rotation = new ListTag();
        rotation.add(FloatTag.valueOf(rope.getYRot() + 90));
        rotation.add(FloatTag.valueOf(rope.getXRot()));
        turned.put("Rotation", rotation);
        copy = loaded(helper, turned);
        // A quarter turn takes (x, z) to (-z, x): the rope ran along x and now runs along z
        Vec3 was = rope.startPoint().subtract(at);
        Vec3 is = copy.startPoint().subtract(at);
        helper.assertTrue(is.distanceTo(new Vec3(-was.z, was.y, was.x)) < 0.01, "A turned rope starts at " + is);

        CompoundTag old = saved.buildResult().copy();
        old.remove("SavedX");
        old.put("Pos", doubles(at.x + 10, at.y, at.z));
        copy = loaded(helper, old);
        helper.assertTrue(copy.start().equals(rope.start()), "A rope saved without its place was moved");
        helper.succeed();
    }

    private static RopeEntity loaded(GameTestHelper helper, CompoundTag tag) {
        RopeEntity rope = new RopeEntity(ModEntities.ROPE.get(), helper.getLevel());
        rope.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
        rope.tick();
        return rope;
    }

    private static ListTag doubles(double x, double y, double z) {
        ListTag list = new ListTag();
        list.add(DoubleTag.valueOf(x));
        list.add(DoubleTag.valueOf(y));
        list.add(DoubleTag.valueOf(z));
        return list;
    }
}
