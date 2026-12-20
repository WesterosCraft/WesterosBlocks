package com.westerosblocks.datagen.providers;

import com.google.common.hash.Hashing;
import com.westerosblocks.WesterosBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.data.DataProvider;
import net.minecraft.data.DataWriter;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.EmptyBlockView;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Writes {@code reports/westerosblocks/block_settings.txt}: what every registered block does in
 * the game (hardness, resistance, light, map color, sound, opacity, collision and outline shapes,
 * tool, drops), so a change to any of them shows in the diff even when the definitions file
 * didn't change. It is committed with the rest of the datagen output and is not packed into the
 * jar.
 *
 * <p>Each block gets one line with the block-wide values and every per-state value that is the
 * same in all its states. States are then grouped by the values that do differ: one indented line
 * per group with its state count, those values, and a short hash of which states are in it.
 * Listing every state would make the file hundreds of megabytes.
 */
public class ModBlockSettingsReportProvider implements DataProvider {
    public static final String REPORT_PATH = "reports/" + WesterosBlocks.MOD_ID + "/block_settings.txt";
    private static final int FORMAT = 1;
    private static final BlockPos POS = BlockPos.ORIGIN;
    private static final BlockView WORLD = EmptyBlockView.INSTANCE;

    /** Per-state values, in the order they are written. */
    private static final Map<String, Function<BlockState, Object>> STATE_FIELDS = new LinkedHashMap<>();

    static {
        STATE_FIELDS.put("light", BlockState::getLuminance);
        STATE_FIELDS.put("hardness", s -> s.getHardness(WORLD, POS));
        STATE_FIELDS.put("toolRequired", BlockState::isToolRequired);
        STATE_FIELDS.put("opaque", BlockState::isOpaque);
        STATE_FIELDS.put("opacity", s -> s.getOpacity(WORLD, POS));
        STATE_FIELDS.put("mapColor", s -> s.getMapColor(WORLD, POS).id);
        STATE_FIELDS.put("sound", s -> sound(s.getSoundGroup()));
        STATE_FIELDS.put("piston", BlockState::getPistonBehavior);
        STATE_FIELDS.put("replaceable", BlockState::isReplaceable);
        STATE_FIELDS.put("randomTicks", BlockState::hasRandomTicks);
        STATE_FIELDS.put("solid", BlockState::isSolid);
        STATE_FIELDS.put("blocksMovement", BlockState::blocksMovement);
        STATE_FIELDS.put("collision", s -> boxes(s.getCollisionShape(WORLD, POS)));
        // Written as "same" when it matches the collision shape, which it usually does.
        STATE_FIELDS.put("outline", s -> {
            String outline = boxes(s.getOutlineShape(WORLD, POS));
            return outline.equals(boxes(s.getCollisionShape(WORLD, POS))) ? "same" : outline;
        });
    }

    private final Path output;

    public ModBlockSettingsReportProvider(FabricDataOutput output,
                                          CompletableFuture<RegistryWrapper.WrapperLookup> registryLookup) {
        this.output = output.getPath().resolve(REPORT_PATH);
    }

    @Override
    public CompletableFuture<?> run(DataWriter writer) {
        return CompletableFuture.runAsync(() -> {
            byte[] bytes = buildReport().getBytes(StandardCharsets.UTF_8);
            try {
                writer.write(output, bytes, Hashing.sha1().hashBytes(bytes));
            } catch (IOException e) {
                throw new RuntimeException("Could not write " + REPORT_PATH, e);
            }
        });
    }

    static String buildReport() {
        // The game builds each state's shape cache (solid, opacity, blocksMovement) when data
        // packs load; datagen never does, so build it here or those values read as defaults.
        Blocks.refreshShapeCache();
        List<Identifier> ids = new ArrayList<>();
        for (Identifier id : Registries.BLOCK.getIds()) {
            if (id.getNamespace().equals(WesterosBlocks.MOD_ID)) {
                ids.add(id);
            }
        }
        ids.sort(Identifier::compareTo);

        StringBuilder sb = new StringBuilder();
        sb.append("# WesterosBlocks block settings report, format ").append(FORMAT)
            .append(". Written by runDatagen; do not edit.\n");
        for (Identifier id : ids) {
            appendBlock(sb, id, Registries.BLOCK.get(id));
        }
        return sb.toString();
    }

    private static void appendBlock(StringBuilder sb, Identifier id, Block block) {
        List<BlockState> states = block.getStateManager().getStates();

        // Every per-state value, per state.
        List<Map<String, String>> values = new ArrayList<>(states.size());
        for (BlockState state : states) {
            Map<String, String> row = new LinkedHashMap<>();
            STATE_FIELDS.forEach((name, getter) -> row.put(name, query(() -> getter.apply(state))));
            values.add(row);
        }

        // Fields with one value in every state go on the block line.
        List<String> varying = new ArrayList<>();
        StringBuilder constant = new StringBuilder();
        for (String name : STATE_FIELDS.keySet()) {
            String first = values.get(0).get(name);
            boolean same = values.stream().allMatch(row -> row.get(name).equals(first));
            if (same) {
                constant.append(' ').append(name).append('=').append(first);
            } else {
                varying.add(name);
            }
        }

        sb.append(id.getPath())
            .append(" class=").append(block.getClass().getSimpleName())
            .append(" states=").append(states.size())
            .append(" resistance=").append(block.getBlastResistance())
            .append(" slipperiness=").append(block.getSlipperiness())
            .append(" velocity=").append(block.getVelocityMultiplier())
            .append(" jump=").append(block.getJumpVelocityMultiplier())
            .append(" loot=").append(query(() -> block.getLootTableKey().getValue()))
            .append(" item=").append(query(() -> Registries.ITEM.getId(block.asItem())))
            .append(constant)
            .append('\n');

        if (varying.isEmpty()) {
            return;
        }

        // States grouped by their varying values, in first-seen order.
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (int i = 0; i < states.size(); i++) {
            StringBuilder key = new StringBuilder();
            for (String name : varying) {
                key.append(' ').append(name).append('=').append(values.get(i).get(name));
            }
            groups.computeIfAbsent(key.toString(), k -> new ArrayList<>()).add(stateProperties(states.get(i)));
        }
        groups.forEach((key, members) -> {
            String hash = Hashing.sha256().hashString(String.join(";", members), StandardCharsets.UTF_8)
                .toString().substring(0, 8);
            sb.append("  [").append(members.size()).append(" states #").append(hash).append(']')
                .append(key).append('\n');
        });
    }

    /** A shape as its boxes, each written {@code x1,y1,z1..x2,y2,z2}. */
    private static String boxes(VoxelShape shape) {
        StringBuilder sb = new StringBuilder("[");
        for (Box box : shape.getBoundingBoxes()) {
            if (sb.length() > 1) {
                sb.append(' ');
            }
            sb.append(num(box.minX)).append(',').append(num(box.minY)).append(',').append(num(box.minZ))
                .append("..").append(num(box.maxX)).append(',').append(num(box.maxY)).append(',').append(num(box.maxZ));
        }
        return sb.append(']').toString();
    }

    private static String num(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
    }

    private static String stateProperties(BlockState state) {
        String text = state.toString();
        int start = text.indexOf('[');
        return start < 0 ? "" : text.substring(start + 1, text.length() - 1);
    }

    /**
     * A sound group as {@code wood} when its five sounds are {@code minecraft:block.wood.break},
     * {@code .step}, {@code .place}, {@code .hit} and {@code .fall}, otherwise all five ids; the
     * volume and pitch follow only when they aren't 1.0.
     */
    private static String sound(BlockSoundGroup group) {
        String[] suffixes = {"break", "step", "place", "hit", "fall"};
        String[] ids = {
            group.getBreakSound().getId().toString(), group.getStepSound().getId().toString(),
            group.getPlaceSound().getId().toString(), group.getHitSound().getId().toString(),
            group.getFallSound().getId().toString()
        };
        String name = null;
        String prefix = "minecraft:block.";
        if (ids[0].startsWith(prefix) && ids[0].endsWith("." + suffixes[0])) {
            name = ids[0].substring(prefix.length(), ids[0].length() - suffixes[0].length() - 1);
            for (int i = 1; i < ids.length; i++) {
                if (!ids[i].equals(prefix + name + "." + suffixes[i])) {
                    name = null;
                    break;
                }
            }
        }
        String text = name != null ? name : String.join(",", ids);
        if (group.getVolume() != 1.0F || group.getPitch() != 1.0F) {
            text += "/" + group.getVolume() + "/" + group.getPitch();
        }
        return text;
    }

    private static String query(Callable<Object> getter) {
        try {
            return String.valueOf(getter.call());
        } catch (Throwable t) {
            return "ERROR:" + t.getClass().getSimpleName();
        }
    }

    @Override
    public String getName() {
        return "Block Settings Report";
    }
}
