package com.westerosblocks.report;

import com.westerosblocks.WesterosBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Function;

/**
 * Writes what the game itself reports for every block of the mod: hardness, light, map
 * colour, sound, shapes and more, one line per block, with states grouped by what differs.
 * The layout is that of WesterosBlocks 1.21.1's {@code block_settings.txt}, so the two can
 * be compared line by line; only the {@code class=} names differ.
 */
public final class SettingsReport {
    private SettingsReport() {
    }

    private static final BlockPos POS = BlockPos.ZERO;
    private static final BlockGetter LEVEL = EmptyBlockGetter.INSTANCE;
    private static final Map<String, Function<BlockState, Object>> STATE_FIELDS = new LinkedHashMap<>();

    static {
        STATE_FIELDS.put("light", BlockState::getLightEmission);
        STATE_FIELDS.put("hardness", s -> s.getDestroySpeed(LEVEL, POS));
        STATE_FIELDS.put("toolRequired", BlockState::requiresCorrectToolForDrops);
        STATE_FIELDS.put("opaque", BlockState::canOcclude);
        STATE_FIELDS.put("opacity", BlockState::getLightDampening);
        STATE_FIELDS.put("mapColor", s -> s.getMapColor(LEVEL, POS).id);
        STATE_FIELDS.put("sound", s -> sound(s.getSoundType()));
        STATE_FIELDS.put("piston", BlockState::getPistonPushReaction);
        STATE_FIELDS.put("replaceable", BlockState::canBeReplaced);
        STATE_FIELDS.put("randomTicks", BlockState::isRandomlyTicking);
        STATE_FIELDS.put("solid", BlockState::isSolid);
        STATE_FIELDS.put("blocksMovement", BlockState::blocksMotion);
        STATE_FIELDS.put("collision", s -> boxes(s.getCollisionShape(LEVEL, POS)));
        STATE_FIELDS.put("outline", s -> {
            String outline = boxes(s.getShape(LEVEL, POS));
            return outline.equals(boxes(s.getCollisionShape(LEVEL, POS))) ? "same" : outline;
        });
    }

    public static String build() {
        List<Identifier> ids = new ArrayList<>();
        for (Identifier id : BuiltInRegistries.BLOCK.keySet()) {
            if (id.getNamespace().equals(WesterosBlocks.MOD_ID)) {
                ids.add(id);
            }
        }
        ids.sort(null);
        StringBuilder sb = new StringBuilder("# WesterosBlocks block settings report, format 1.\n");
        for (Identifier id : ids) {
            append(sb, id, BuiltInRegistries.BLOCK.getValue(id));
        }
        return sb.toString();
    }

    private static void append(StringBuilder sb, Identifier id, Block block) {
        List<BlockState> states = block.getStateDefinition().getPossibleStates();
        List<Map<String, String>> values = new ArrayList<>(states.size());
        for (BlockState state : states) {
            Map<String, String> row = new LinkedHashMap<>();
            STATE_FIELDS.forEach((name, getter) -> row.put(name, query(() -> getter.apply(state))));
            values.add(row);
        }
        List<String> varying = new ArrayList<>();
        StringBuilder constant = new StringBuilder();
        for (String name : STATE_FIELDS.keySet()) {
            String first = values.getFirst().get(name);
            if (values.stream().allMatch(row -> row.get(name).equals(first))) {
                constant.append(' ').append(name).append('=').append(first);
            } else {
                varying.add(name);
            }
        }
        sb.append(id.getPath())
                .append(" class=").append(block.getClass().getSimpleName())
                .append(" states=").append(states.size())
                .append(" resistance=").append(block.getExplosionResistance())
                .append(" slipperiness=").append(block.getFriction())
                .append(" velocity=").append(block.getSpeedFactor())
                .append(" jump=").append(block.getJumpFactor())
                .append(" loot=").append(query(() -> block.getLootTable().map(key -> key.identifier().toString())
                        .orElse("minecraft:empty")))
                .append(" item=").append(query(() -> BuiltInRegistries.ITEM.getKey(block.asItem())))
                .append(constant)
                .append('\n');
        if (varying.isEmpty()) {
            return;
        }
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (int i = 0; i < states.size(); i++) {
            StringBuilder key = new StringBuilder();
            for (String name : varying) {
                key.append(' ').append(name).append('=').append(values.get(i).get(name));
            }
            groups.computeIfAbsent(key.toString(), k -> new ArrayList<>()).add(properties(states.get(i)));
        }
        groups.forEach((key, members) -> sb.append("  [").append(members.size()).append(" states #")
                .append(hash(String.join(";", members))).append(']').append(key).append('\n'));
    }

    private static String boxes(VoxelShape shape) {
        StringBuilder sb = new StringBuilder("[");
        for (AABB box : shape.toAabbs()) {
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

    private static String properties(BlockState state) {
        String text = state.toString();
        int start = text.indexOf('[');
        return start < 0 ? "" : text.substring(start + 1, text.length() - 1);
    }

    /** {@code stone} for a sound type whose five sounds are the game's {@code block.stone.*}. */
    private static String sound(SoundType type) {
        String[] suffixes = {"break", "step", "place", "hit", "fall"};
        String[] ids = {
                type.getBreakSound().location().toString(), type.getStepSound().location().toString(),
                type.getPlaceSound().location().toString(), type.getHitSound().location().toString(),
                type.getFallSound().location().toString()};
        String prefix = "minecraft:block.";
        String name = null;
        if (ids[0].startsWith(prefix) && ids[0].endsWith(".break")) {
            name = ids[0].substring(prefix.length(), ids[0].length() - ".break".length());
            for (int i = 1; i < ids.length; i++) {
                if (!ids[i].equals(prefix + name + "." + suffixes[i])) {
                    name = null;
                    break;
                }
            }
        }
        String text = name != null ? name : String.join(",", ids);
        if (type.getVolume() != 1.0F || type.getPitch() != 1.0F) {
            text += "/" + type.getVolume() + "/" + type.getPitch();
        }
        return text;
    }

    private static String hash(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest).substring(0, 8);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String query(Callable<Object> getter) {
        try {
            return String.valueOf(getter.call());
        } catch (Throwable t) {
            return "ERROR:" + t.getClass().getSimpleName();
        }
    }
}
