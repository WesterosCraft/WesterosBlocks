package com.westerosblocks.data;

import westeroscraft.blockstateconverter.BlockStateConverter;
import westeroscraft.blockstateconverter.BlockStateConverter.State;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Rules that convert block states saved by older WesterosBlocks versions. Append only.
 * The block lists are fixed: they are the blocks that existed in the old form, not "every chair".
 */
public final class BlockStateRules {
    public static final List<String> CHAIRS = ids("chair_oak chair_spruce");
    public static final List<String> TABLES = ids("table_oak table_birch table_jungle table_northern table_spruce");
    public static final List<String> BENCHES = ids("oak_bench birch_bench jungle_bench northern_bench spruce_bench");
    public static final List<String> CUBOID_NE = ids("bones broken_sword cheval_de_frise city_profession_ale_merchant city_profession_apothecary city_profession_armorer city_profession_baker city_profession_barber city_profession_blacksmith city_profession_bookbinder city_profession_butcher city_profession_carpenter city_profession_cartwright city_profession_chandler city_profession_cobbler city_profession_cooper city_profession_fishmongerer city_profession_flea_bottom_potshop city_profession_fletcher city_profession_furrier city_profession_inn city_profession_jeweller city_profession_mason city_profession_mercer city_profession_net_maker city_profession_potter city_profession_ropemaker city_profession_scribe city_profession_spicer city_profession_stables city_profession_tailor city_profession_tanner city_profession_tavern city_profession_weaponsmith city_profession_wine_merchant clothesline coins firewood_directional_slab frying_pan horse_shoes sword_rack westerosi_coins");

    private static final String[] SIDES = {"north", "east", "south", "west"};

    public static final BlockStateConverter CONVERTER = create();

    private static BlockStateConverter create() {
        List<String> tablesAndBenches = new ArrayList<>(TABLES);
        tablesAndBenches.addAll(BENCHES);
        return BlockStateConverter.builder()
            .rule("Chairs: 8 rotation steps become 16; the new form always saves waterlogged")
                .blocks(CHAIRS).whenMissing("waterlogged")
                .multiply("rotation", 2).set("waterlogged", "false").add()
            .rule("Tables and benches: connection becomes one true/false per side")
                .blocks(tablesAndBenches).whenHas("connection")
                .step(BlockStateRules::connectionToSides).add()
            .rule("cuboid-ne: facing east/north becomes axis x/z")
                .blocks(CUBOID_NE).whenHas("facing")
                .mapValue("facing", Map.of("east", "x", "north", "z")).renameProperty("facing", "axis").add()
            .build();
    }

    /** "right" joined the block on the facing's counter-clockwise side, "left" the clockwise side. */
    private static State connectionToSides(State s) {
        String connection = s.get("connection");
        int facing = List.of(SIDES).indexOf(s.get("facing"));
        if (facing < 0 || !List.of("single", "left", "right", "middle").contains(connection)) throw new IllegalArgumentException("unexpected facing or connection");
        State out = s.without("connection");
        for (String side : SIDES) out = out.with(side, "false");
        if (connection.equals("right") || connection.equals("middle")) out = out.with(SIDES[(facing + 3) % 4], "true");
        if (connection.equals("left") || connection.equals("middle")) out = out.with(SIDES[(facing + 1) % 4], "true");
        return out;
    }

    private static List<String> ids(String names) {
        List<String> out = new ArrayList<>();
        for (String n : names.split(" ")) out.add("westerosblocks:" + n);
        return out;
    }
}
