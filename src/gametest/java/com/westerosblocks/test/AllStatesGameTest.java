package com.westerosblocks.test;

import com.google.gson.Gson;
import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.utils.ModProperties;
import com.westerosblocks.block.custom.WCCuboidNSEWBlock;
import com.westerosblocks.data.WorldIdManifest;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.state.property.Properties;
import net.minecraft.state.property.Property;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import westeroscraft.blockstateconverter.minecraft.ConverterHooks;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Full-registry checks of block state loading, run inside a real server. */
public class AllStatesGameTest implements FabricGameTest {

    private static String text(BlockState state) {
        TreeMap<String, String> props = new TreeMap<>();
        for (Map.Entry<Property<?>, Comparable<?>> e : state.getEntries().entrySet()) props.put(e.getKey().getName(), name(e.getKey(), e.getValue()));
        String id = Registries.BLOCK.getId(state.getBlock()).toString();
        if (props.isEmpty()) return id;
        StringBuilder sb = new StringBuilder(id).append('[');
        props.forEach((k, v) -> sb.append(k).append('=').append(v).append(','));
        sb.setCharAt(sb.length() - 1, ']');
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private static <T extends Comparable<T>> String name(Property<T> p, Comparable<?> v) { return p.name((T) v); }

    private static NbtCompound saved(String stateText) {
        NbtCompound tag = new NbtCompound();
        int open = stateText.indexOf('[');
        tag.putString("Name", open < 0 ? stateText : stateText.substring(0, open));
        if (open >= 0) {
            NbtCompound props = new NbtCompound();
            for (String kv : stateText.substring(open + 1, stateText.length() - 1).split(",")) props.putString(kv.substring(0, kv.indexOf('=')), kv.substring(kv.indexOf('=') + 1));
            tag.put("Properties", props);
        }
        return tag;
    }

    private static List<String> fail = new ArrayList<>();
    private static void bad(String msg) { if (fail.size() < 40) fail.add(msg); }

    /** 1. Every state of every registered block (vanilla and every mod): save it, load it, get the same state back. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void everyRegisteredStateSurvivesSaveAndLoad(TestContext ctx) {
        fail.clear();
        var lookup = ctx.getWorld().createCommandRegistryWrapper(RegistryKeys.BLOCK);
        int blocks = 0, states = 0, ours = 0;
        ConverterHooks.beginCount();
        for (Block block : Registries.BLOCK) {
            blocks++;
            if (Registries.BLOCK.getId(block).getNamespace().equals(WesterosBlocks.MOD_ID)) ours++;
            for (BlockState state : block.getStateManager().getStates()) {
                states++;
                NbtElement viaCodec = BlockState.CODEC.encodeStart(NbtOps.INSTANCE, state).getOrThrow();
                BlockState back = BlockState.CODEC.parse(NbtOps.INSTANCE, viaCodec).getOrThrow();
                if (back != state) bad("codec: " + text(state) + " came back as " + text(back));
                BlockState back2 = NbtHelper.toBlockState(lookup, NbtHelper.fromBlockState(state));
                if (back2 != state) bad("nbt: " + text(state) + " came back as " + text(back2));
            }
        }
        int converted = ConverterHooks.count();
        if (converted != 0) bad(converted + " current states were treated as old forms");
        WesterosBlocks.LOGGER.info("MIGTEST registry blocks={} westerosblocks={} states={} wronglyConverted={} failures={}", blocks, ours, states, converted, fail.size());
        fail.forEach(f -> WesterosBlocks.LOGGER.error("MIGTEST FAIL {}", f));
        ctx.assertTrue(fail.isEmpty(), fail.size() + " failures, first: " + (fail.isEmpty() ? "" : fail.get(0)));
        ctx.complete();
    }

    /**
     * 2. Every state every block could have been saved with before this change loads as expected.
     * Uses its own frozen copy of the 2.8.0 baseline, so it keeps testing the old forms after
     * definitions/known_blocks.json is refreshed at a release.
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void everyOldStateLoadsAsExpected(TestContext ctx) throws Exception {
        fail.clear();
        var lookup = ctx.getWorld().createCommandRegistryWrapper(RegistryKeys.BLOCK);
        Map<String, String> expected = new TreeMap<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(AllStatesGameTest.class.getResourceAsStream("/migration-test/expected.tsv"), StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) expected.put(line.split("\t")[0], line.split("\t")[1]);
        }
        WorldIdManifest baseline;
        try (var in = new InputStreamReader(AllStatesGameTest.class.getResourceAsStream("/migration-test/known_blocks-2.8.0.json"), StandardCharsets.UTF_8)) {
            baseline = new Gson().fromJson(in, WorldIdManifest.class);
        }
        int blocks = 0, unchanged = 0, changed = 0;
        for (Map.Entry<String, WorldIdManifest.BlockEntry> b : baseline.blocks.entrySet()) {
            blocks++;
            List<String> states = new ArrayList<>(List.of(""));
            for (Map.Entry<String, List<String>> p : new TreeMap<>(b.getValue().properties).entrySet()) {
                List<String> next = new ArrayList<>();
                for (String s : states) for (String v : p.getValue()) next.add((s.isEmpty() ? "" : s + ",") + p.getKey() + "=" + v);
                states = next;
            }
            for (String s : states) {
                String old = WesterosBlocks.MOD_ID + ":" + b.getKey() + (s.isEmpty() ? "" : "[" + s + "]");
                String want = expected.getOrDefault(old, old);
                if (want.equals(old)) unchanged++; else changed++;
                // Hanging plants got a layer property; placed ones must load as layer 0, which looks as before
                if (Registries.BLOCK.get(WesterosBlocks.id(b.getKey())).getDefaultState().contains(ModProperties.LAYER)) want = old.replace("[", "[layer=0,");
                String viaCodec = text(BlockState.CODEC.parse(NbtOps.INSTANCE, saved(old)).getOrThrow());
                if (!viaCodec.equals(want)) bad("codec: " + old + " loaded as " + viaCodec + ", want " + want);
                String viaNbt = text(NbtHelper.toBlockState(lookup, saved(old)));
                if (!viaNbt.equals(want)) bad("nbt: " + old + " loaded as " + viaNbt + ", want " + want);
            }
        }
        if (changed != expected.size()) bad("expected " + expected.size() + " converted states, saw " + changed);
        WesterosBlocks.LOGGER.info("MIGTEST baseline blocks={} loadedUnchanged={} converted={} failures={}", blocks, unchanged, changed, fail.size());
        fail.forEach(f -> WesterosBlocks.LOGGER.error("MIGTEST FAIL {}", f));
        ctx.assertTrue(fail.isEmpty(), fail.size() + " failures, first: " + (fail.isEmpty() ? "" : fail.get(0)));
        ctx.complete();
    }

    /** 3. Every distinct state saved anywhere on the map (-DmapStates=<file>) loads as saved, or as expected for the planned blocks. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void everyStateOnTheMapLoadsAsExpected(TestContext ctx) throws Exception {
        String file = System.getProperty("mapStates", "");
        if (file.isEmpty()) { ctx.complete(); return; }
        fail.clear();
        var lookup = ctx.getWorld().createCommandRegistryWrapper(RegistryKeys.BLOCK);
        Map<String, String> expected = new TreeMap<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(AllStatesGameTest.class.getResourceAsStream("/migration-test/expected.tsv"), StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) expected.put(line.split("\t")[0], line.split("\t")[1]);
        }
        int exact = 0, defaulted = 0, converted = 0, total = 0, otherMods = 0;
        for (String old : java.nio.file.Files.readAllLines(java.nio.file.Path.of(file))) {
            total++;
            NbtCompound tag = saved(old);
            // A block from a mod that is not in this test server (one WesterosPaths marker on the map).
            if (!Registries.BLOCK.containsId(net.minecraft.util.Identifier.of(tag.getString("Name")))) { otherMods++; continue; }
            BlockState a = BlockState.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
            BlockState b = NbtHelper.toBlockState(lookup, saved(old));
            if (a != b) bad("codec and nbt disagree on " + old + ": " + text(a) + " / " + text(b));
            String got = text(a);
            String want = expected.get(old);
            if (want != null) { converted++; if (!got.equals(want)) bad(old + " loaded as " + got + ", want " + want); continue; }
            if (got.equals(old)) { exact++; continue; }
            // Saved without a property that exists now: every saved value must be kept, the rest must be the block's default.
            if (!got.startsWith(old.contains("[") ? old.substring(0, old.indexOf('[') + 1) : old + "[")) { bad(old + " loaded as " + got); continue; }
            Map<String, String> savedProps = new TreeMap<>(), gotProps = new TreeMap<>(), defaults = new TreeMap<>();
            if (old.contains("[")) for (String kv : old.substring(old.indexOf('[') + 1, old.length() - 1).split(",")) savedProps.put(kv.substring(0, kv.indexOf('=')), kv.substring(kv.indexOf('=') + 1));
            for (String kv : got.substring(got.indexOf('[') + 1, got.length() - 1).split(",")) gotProps.put(kv.substring(0, kv.indexOf('=')), kv.substring(kv.indexOf('=') + 1));
            String def = text(a.getBlock().getDefaultState());
            if (def.contains("[")) for (String kv : def.substring(def.indexOf('[') + 1, def.length() - 1).split(",")) defaults.put(kv.substring(0, kv.indexOf('=')), kv.substring(kv.indexOf('=') + 1));
            boolean ok = gotProps.keySet().containsAll(savedProps.keySet());
            for (var e : gotProps.entrySet()) ok &= e.getValue().equals(savedProps.getOrDefault(e.getKey(), defaults.get(e.getKey())));
            if (ok) defaulted++; else bad(old + " loaded as " + got);
        }
        WesterosBlocks.LOGGER.info("MIGTEST map states={} loadedExactly={} loadedWithDefaultForNewProperty={} converted={} blockFromModNotInstalledHere={} failures={}", total, exact, defaulted, converted, otherMods, fail.size());
        fail.forEach(f -> WesterosBlocks.LOGGER.error("MIGTEST FAIL {}", f));
        ctx.assertTrue(fail.isEmpty() && converted == 801, fail.size() + " failures, converted " + converted);
        ctx.complete();
    }

    /** 4. Blocks with options.trapdoor are placed, opened and closed like trapdoors. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void trapdoorLikeBlocksWorkLikeTrapdoors(TestContext ctx) {
        BlockPos pos = ctx.getAbsolutePos(BlockPos.ORIGIN);
        PlayerEntity player = ctx.createMockPlayer(GameMode.CREATIVE);
        int blocks = 0;
        for (Block block : Registries.BLOCK) {
            if (!(block instanceof WCCuboidNSEWBlock shutter) || !shutter.getDefinition().isTrapdoorLike()) continue;
            blocks++;
            ctx.assertTrue(half(shutter, player, pos, Direction.UP, 0) == BlockHalf.BOTTOM, block + " on a floor");
            ctx.assertTrue(half(shutter, player, pos, Direction.DOWN, 1) == BlockHalf.TOP, block + " under a block");
            ctx.assertTrue(half(shutter, player, pos, Direction.NORTH, 0.25) == BlockHalf.BOTTOM, block + " low on a side");
            ctx.assertTrue(half(shutter, player, pos, Direction.NORTH, 0.75) == BlockHalf.TOP, block + " high on a side");
            BlockState bottom = shutter.getDefaultState(), top = bottom.with(Properties.BLOCK_HALF, BlockHalf.TOP);
            ctx.assertTrue(bottom.getOutlineShape(ctx.getWorld(), pos).getMax(Direction.Axis.Y) == 0.1875, block + " bottom shape");
            ctx.assertTrue(top.getCollisionShape(ctx.getWorld(), pos).getMin(Direction.Axis.Y) == 0.8125, block + " top shape");
            // Open, the panel must be where the vanilla oak trapdoor's is, for every facing and half.
            for (Direction facing : Direction.Type.HORIZONTAL) for (BlockHalf h : BlockHalf.values()) for (boolean open : new boolean[]{false, true}) {
                BlockState ours = bottom.with(Properties.HORIZONTAL_FACING, facing).with(Properties.BLOCK_HALF, h).with(Properties.OPEN, open);
                BlockState oak = Blocks.OAK_TRAPDOOR.getDefaultState().with(Properties.HORIZONTAL_FACING, facing).with(Properties.BLOCK_HALF, h).with(Properties.OPEN, open);
                ctx.assertTrue(ours.getOutlineShape(ctx.getWorld(), pos).getBoundingBox().equals(oak.getOutlineShape(ctx.getWorld(), pos).getBoundingBox()), "shape of " + ours);
            }
            // Using it opens it, using it again closes it, and nothing else changes. Redstone leaves it alone.
            ctx.setBlockState(BlockPos.ORIGIN, bottom);
            BlockHitResult click = new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos, false);
            ctx.getBlockState(BlockPos.ORIGIN).onUse(ctx.getWorld(), player, click);
            ctx.assertTrue(ctx.getBlockState(BlockPos.ORIGIN) == bottom.with(Properties.OPEN, true), block + " did not open");
            ctx.getBlockState(BlockPos.ORIGIN).onUse(ctx.getWorld(), player, click);
            ctx.assertTrue(ctx.getBlockState(BlockPos.ORIGIN) == bottom, block + " did not close");
            ctx.setBlockState(BlockPos.ORIGIN.east(), Blocks.REDSTONE_BLOCK);
            ctx.assertTrue(ctx.getBlockState(BlockPos.ORIGIN) == bottom, block + " moved by redstone");
            ctx.setBlockState(BlockPos.ORIGIN.east(), Blocks.AIR);
        }
        ctx.assertTrue(blocks == 16, "expected 16 blocks with options.trapdoor, saw " + blocks);
        ctx.complete();
    }

    private static BlockHalf half(Block block, PlayerEntity player, BlockPos pos, Direction side, double hitY) {
        // The clicked block is next to pos, so the new block goes at pos.
        BlockHitResult hit = new BlockHitResult(new Vec3d(pos.getX() + 0.5, pos.getY() + hitY, pos.getZ() + 0.5), side, pos.offset(side.getOpposite()), false);
        ItemPlacementContext placement = new ItemPlacementContext(player, Hand.MAIN_HAND, new ItemStack(block), hit) {
            @Override public BlockPos getBlockPos() { return pos; }
        };
        return block.getPlacementState(placement).get(Properties.BLOCK_HALF);
    }
}
