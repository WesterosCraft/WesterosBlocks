package com.westerosblocks.block;

import net.minecraft.block.MapColor;
import net.minecraft.sound.BlockSoundGroup;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Lookup tables that turn the names used in definitions/WesterosBlocks.json into
 * Minecraft constants: {@code soundGroup} names to {@link BlockSoundGroup}s, and
 * {@code mapColor} names (or a sound group fallback) to {@link MapColor}s.
 */
final class BlockMaterialTables {

    private BlockMaterialTables() {}

    private static final Map<String, BlockSoundGroup> SOUND_GROUP_MAP = createSoundGroupMap();

    private static Map<String, BlockSoundGroup> createSoundGroupMap() {
        Map<String, BlockSoundGroup> map = new HashMap<>();
        map.put("powder", BlockSoundGroup.SAND);
        map.put("wood", BlockSoundGroup.WOOD);
        map.put("gravel", BlockSoundGroup.GRAVEL);
        map.put("grass", BlockSoundGroup.GRASS);
        map.put("stone", BlockSoundGroup.STONE);
        map.put("metal", BlockSoundGroup.METAL);
        map.put("glass", BlockSoundGroup.GLASS);
        map.put("cloth", BlockSoundGroup.WOOL);
        map.put("sand", BlockSoundGroup.SAND);
        map.put("snow", BlockSoundGroup.SNOW);
        map.put("ladder", BlockSoundGroup.LADDER);
        map.put("anvil", BlockSoundGroup.ANVIL);
        map.put("plant", BlockSoundGroup.CROP);
        map.put("wool", BlockSoundGroup.WOOL);
        map.put("slime", BlockSoundGroup.SLIME);
        map.put("bamboo", BlockSoundGroup.BAMBOO);
        map.put("lantern", BlockSoundGroup.LANTERN);
        map.put("nether_bricks", BlockSoundGroup.NETHER_BRICKS);
        map.put("netherite", BlockSoundGroup.NETHERITE);
        return Map.copyOf(map);
    }

    /** Sound group for a definition's {@code soundGroup} name; STONE when missing or unknown. */
    static BlockSoundGroup soundGroup(String soundGroup) {
        if (soundGroup == null || soundGroup.isEmpty()) {
            return BlockSoundGroup.STONE;
        }
        return SOUND_GROUP_MAP.getOrDefault(soundGroup.toLowerCase(Locale.ROOT), BlockSoundGroup.STONE);
    }

    private static final Map<String, MapColor> SOUND_GROUP_TO_MAP_COLOR = createSoundGroupMapColorMap();

    private static Map<String, MapColor> createSoundGroupMapColorMap() {
        Map<String, MapColor> map = new HashMap<>();
        map.put("wood", MapColor.OAK_TAN);
        map.put("bamboo", MapColor.OAK_TAN);
        map.put("ladder", MapColor.OAK_TAN);
        map.put("stone", MapColor.STONE_GRAY);
        map.put("anvil", MapColor.STONE_GRAY);
        map.put("gravel", MapColor.STONE_GRAY);
        map.put("nether_bricks", MapColor.DARK_RED);
        map.put("netherite", MapColor.BLACK);
        map.put("metal", MapColor.IRON_GRAY);
        map.put("lantern", MapColor.IRON_GRAY);
        map.put("sand", MapColor.PALE_YELLOW);
        map.put("powder", MapColor.PALE_YELLOW);
        map.put("snow", MapColor.WHITE);
        map.put("grass", MapColor.DIRT_BROWN);
        map.put("plant", MapColor.DARK_GREEN);
        map.put("cloth", MapColor.WHITE_GRAY);
        map.put("wool", MapColor.WHITE_GRAY);
        map.put("glass", MapColor.CLEAR);
        map.put("slime", MapColor.PALE_GREEN);
        return Map.copyOf(map);
    }

    /**
     * Lookup table from MapColor name (our public JSON API) to the actual constant.
     * <p>Direct field references — not reflection — because Loom remaps Yarn names
     * (e.g. {@code MapColor.OAK_TAN}) to intermediary names (e.g. {@code field_16005})
     * during build. Reflection by raw string fails on the production-remapped jar
     * (server side), even though it works in dev. See: server boot logs reporting
     * "Unknown mapColor 'OAK_TAN'" while dev/runDatagen reports none.
     */
    private static final Map<String, MapColor> NAMED_MAP_COLORS = createNamedMapColors();

    private static Map<String, MapColor> createNamedMapColors() {
        Map<String, MapColor> m = new HashMap<>();
        m.put("CLEAR", MapColor.CLEAR);
        m.put("PALE_GREEN", MapColor.PALE_GREEN);
        m.put("PALE_YELLOW", MapColor.PALE_YELLOW);
        m.put("WHITE_GRAY", MapColor.WHITE_GRAY);
        m.put("BRIGHT_RED", MapColor.BRIGHT_RED);
        m.put("PALE_PURPLE", MapColor.PALE_PURPLE);
        m.put("IRON_GRAY", MapColor.IRON_GRAY);
        m.put("DARK_GREEN", MapColor.DARK_GREEN);
        m.put("WHITE", MapColor.WHITE);
        m.put("LIGHT_BLUE_GRAY", MapColor.LIGHT_BLUE_GRAY);
        m.put("DIRT_BROWN", MapColor.DIRT_BROWN);
        m.put("STONE_GRAY", MapColor.STONE_GRAY);
        m.put("WATER_BLUE", MapColor.WATER_BLUE);
        m.put("OAK_TAN", MapColor.OAK_TAN);
        m.put("OFF_WHITE", MapColor.OFF_WHITE);
        m.put("ORANGE", MapColor.ORANGE);
        m.put("MAGENTA", MapColor.MAGENTA);
        m.put("LIGHT_BLUE", MapColor.LIGHT_BLUE);
        m.put("YELLOW", MapColor.YELLOW);
        m.put("LIME", MapColor.LIME);
        m.put("PINK", MapColor.PINK);
        m.put("GRAY", MapColor.GRAY);
        m.put("LIGHT_GRAY", MapColor.LIGHT_GRAY);
        m.put("CYAN", MapColor.CYAN);
        m.put("PURPLE", MapColor.PURPLE);
        m.put("BLUE", MapColor.BLUE);
        m.put("BROWN", MapColor.BROWN);
        m.put("GREEN", MapColor.GREEN);
        m.put("RED", MapColor.RED);
        m.put("BLACK", MapColor.BLACK);
        m.put("GOLD", MapColor.GOLD);
        m.put("DIAMOND_BLUE", MapColor.DIAMOND_BLUE);
        m.put("LAPIS_BLUE", MapColor.LAPIS_BLUE);
        m.put("EMERALD_GREEN", MapColor.EMERALD_GREEN);
        m.put("SPRUCE_BROWN", MapColor.SPRUCE_BROWN);
        m.put("DARK_RED", MapColor.DARK_RED);
        m.put("TERRACOTTA_WHITE", MapColor.TERRACOTTA_WHITE);
        m.put("TERRACOTTA_ORANGE", MapColor.TERRACOTTA_ORANGE);
        m.put("TERRACOTTA_MAGENTA", MapColor.TERRACOTTA_MAGENTA);
        m.put("TERRACOTTA_LIGHT_BLUE", MapColor.TERRACOTTA_LIGHT_BLUE);
        m.put("TERRACOTTA_YELLOW", MapColor.TERRACOTTA_YELLOW);
        m.put("TERRACOTTA_LIME", MapColor.TERRACOTTA_LIME);
        m.put("TERRACOTTA_PINK", MapColor.TERRACOTTA_PINK);
        m.put("TERRACOTTA_GRAY", MapColor.TERRACOTTA_GRAY);
        m.put("TERRACOTTA_LIGHT_GRAY", MapColor.TERRACOTTA_LIGHT_GRAY);
        m.put("TERRACOTTA_CYAN", MapColor.TERRACOTTA_CYAN);
        m.put("TERRACOTTA_PURPLE", MapColor.TERRACOTTA_PURPLE);
        m.put("TERRACOTTA_BLUE", MapColor.TERRACOTTA_BLUE);
        m.put("TERRACOTTA_BROWN", MapColor.TERRACOTTA_BROWN);
        m.put("TERRACOTTA_GREEN", MapColor.TERRACOTTA_GREEN);
        m.put("TERRACOTTA_RED", MapColor.TERRACOTTA_RED);
        m.put("TERRACOTTA_BLACK", MapColor.TERRACOTTA_BLACK);
        m.put("DULL_RED", MapColor.DULL_RED);
        m.put("DULL_PINK", MapColor.DULL_PINK);
        m.put("DARK_CRIMSON", MapColor.DARK_CRIMSON);
        m.put("TEAL", MapColor.TEAL);
        m.put("DARK_AQUA", MapColor.DARK_AQUA);
        m.put("DARK_DULL_PINK", MapColor.DARK_DULL_PINK);
        m.put("BRIGHT_TEAL", MapColor.BRIGHT_TEAL);
        m.put("DEEPSLATE_GRAY", MapColor.DEEPSLATE_GRAY);
        m.put("RAW_IRON_PINK", MapColor.RAW_IRON_PINK);
        m.put("LICHEN_GREEN", MapColor.LICHEN_GREEN);
        return Map.copyOf(m);
    }

    /**
     * Resolves a {@link MapColor} from a string name matching a constant on
     * {@link MapColor} (e.g. "STONE_GRAY"). Case-insensitive. Returns null on miss.
     */
    static MapColor resolveNamedMapColor(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        return NAMED_MAP_COLORS.get(name.toUpperCase(Locale.ROOT));
    }

    /** Map color derived from a {@code soundGroup} name, or null when there is none. */
    static MapColor mapColorForSoundGroup(String soundGroup) {
        return SOUND_GROUP_TO_MAP_COLOR.get(soundGroup.toLowerCase(Locale.ROOT));
    }
}
