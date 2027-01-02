package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.definition.BlockDefinition;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block types {@code table} and {@code bench}: furniture that joins into a row with its
 * neighbours to the left and right. A piece is single, a left end, a right end or a middle,
 * read from which of its four sides are joined. A bench also slides left or right
 * ({@code offset}), giving three models for each kind of piece.
 */
public final class RowGenerator implements BlockGenerator {
    private static final List<String> SIDES = List.of("south", "west", "north", "east");
    private static final Map<String, Integer> TURNS = Map.of("north", 180, "south", 0, "west", 90, "east", 270);
    private static final Map<String, String> TABLE = new LinkedHashMap<>();
    private static final Map<String, String> BENCH = new LinkedHashMap<>();

    static {
        TABLE.put("single", "1x1");
        TABLE.put("left", "left");
        TABLE.put("right", "right");
        TABLE.put("middle", "middle");
        BENCH.put("single", "1x1");
        BENCH.put("left", "edge");
        BENCH.put("right", "right");
        BENCH.put("middle", "middle");
    }

    private final boolean bench;

    private RowGenerator(boolean bench) {
        this.bench = bench;
    }

    public static RowGenerator table() {
        return new RowGenerator(false);
    }

    public static RowGenerator bench() {
        return new RowGenerator(true);
    }

    @Override
    public void generate(BlockDefinition block, Assets assets) {
        String texture = block.textures() != null && !block.textures().isEmpty()
                ? block.textures().getFirst() : "missingno";
        Map<String, String> map = new LinkedHashMap<>();
        map.put(bench ? "bench" : "table", Assets.textureId(texture));
        map.put("particle", Assets.textureId(texture));
        List<String> offsets = bench ? List.of("middle", "left", "right") : List.of("");
        (bench ? BENCH : TABLE).forEach((piece, parent) -> {
            for (String offset : offsets) {
                if (bench) {
                    assets.model(Assets.modelId(block, piece + "_" + offset), Assets.NAMESPACE + ":block/bench/wood_bench_"
                            + parent + (offset.equals("middle") ? "" : "_offset_" + offset), map);
                } else {
                    assets.model(Assets.modelId(block, piece), Assets.NAMESPACE + ":block/table/wood_table_" + parent, map);
                }
            }
        });

        Map<String, List<Variant>> variants = new LinkedHashMap<>();
        for (int facing = 0; facing < 4; facing++) {
            for (int joined = 0; joined < 16; joined++) {
                boolean left = (joined >> ((facing + 3) % 4) & 1) == 1;
                boolean right = (joined >> ((facing + 1) % 4) & 1) == 1;
                String piece = left && right ? "middle" : left ? "right" : right ? "left" : "single";
                String name = SIDES.get(facing);
                for (String offset : offsets) {
                    String key = "east=" + on(joined, 3) + ",facing=" + name + ",north=" + on(joined, 2)
                            + (bench ? ",offset=" + offset : "")
                            + ",south=" + on(joined, 0) + ",west=" + on(joined, 1);
                    variants.put(key, List.of(Variant.of(Assets.modelId(block, bench ? piece + "_" + offset : piece))
                            .turnedY(TURNS.get(name))));
                }
            }
        }
        assets.blockstate(block, variants);
        assets.blockItem(block, Assets.modelId(block, bench ? "single_middle" : "single"));
    }

    private static boolean on(int joined, int side) {
        return (joined >> side & 1) == 1;
    }
}
