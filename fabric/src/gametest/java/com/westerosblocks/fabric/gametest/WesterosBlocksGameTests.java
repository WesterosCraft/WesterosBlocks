package com.westerosblocks.fabric.gametest;

import com.westerosblocks.gametest.BlockTests;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** Hands each test in {@link BlockTests} to Fabric's game test system. `gradlew build` runs them. */
public final class WesterosBlocksGameTests {
    @GameTest(maxTicks = 200)
    public void everyBlockCanBePlaced(GameTestHelper helper) {
        BlockTests.ALL.get("every_block_can_be_placed").accept(helper);
    }

    @GameTest(maxTicks = 200)
    public void turningFourTimesChangesNothing(GameTestHelper helper) {
        BlockTests.ALL.get("turning_four_times_changes_nothing").accept(helper);
    }

    @GameTest(maxTicks = 200)
    public void mirroringTwiceChangesNothing(GameTestHelper helper) {
        BlockTests.ALL.get("mirroring_twice_changes_nothing").accept(helper);
    }

    @GameTest(maxTicks = 200)
    public void fencesConnect(GameTestHelper helper) {
        BlockTests.ALL.get("fences_connect").accept(helper);
    }

    @GameTest(maxTicks = 200)
    public void bigDoorPlacesOpensAndBreaksAsOne(GameTestHelper helper) {
        BlockTests.ALL.get("big_door_places_opens_and_breaks_as_one").accept(helper);
    }

    @GameTest(maxTicks = 200)
    public void chairSeatsAPlayer(GameTestHelper helper) {
        BlockTests.ALL.get("chair_seats_a_player").accept(helper);
    }

    @GameTest(maxTicks = 200)
    public void benchSlidesWhenSneaking(GameTestHelper helper) {
        BlockTests.ALL.get("bench_slides_when_sneaking").accept(helper);
    }

    @GameTest(maxTicks = 200)
    public void itemFrameKeepsAndTurnsAnItem(GameTestHelper helper) {
        BlockTests.ALL.get("item_frame_keeps_and_turns_an_item").accept(helper);
    }

    @GameTest(maxTicks = 200)
    public void ropeItemStringsARope(GameTestHelper helper) {
        BlockTests.ALL.get("rope_item_strings_a_rope").accept(helper);
    }

    @GameTest(maxTicks = 200)
    public void hangingPlantHangsFromARope(GameTestHelper helper) {
        BlockTests.ALL.get("hanging_plant_hangs_from_a_rope").accept(helper);
    }

    @GameTest(maxTicks = 200)
    public void ropeFollowsAMoveAndATurn(GameTestHelper helper) {
        BlockTests.ALL.get("rope_follows_a_move_and_a_turn").accept(helper);
    }
}
