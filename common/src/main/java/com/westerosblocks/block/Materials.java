package com.westerosblocks.block;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

import java.util.Locale;
import java.util.Map;

/**
 * Turns the {@code soundGroup} and {@code mapColor} names used in the definitions into the
 * game's sounds and map colours. Map colour names are the ones the definitions have always
 * used; each is tied here to the game's numeric colour id, which never changes.
 */
final class Materials {
    private Materials() {
    }

    private static final Map<String, SoundType> SOUNDS = Map.ofEntries(
            Map.entry("powder", SoundType.SAND),
            Map.entry("wood", SoundType.WOOD),
            Map.entry("gravel", SoundType.GRAVEL),
            Map.entry("grass", SoundType.GRASS),
            Map.entry("stone", SoundType.STONE),
            Map.entry("metal", SoundType.METAL),
            Map.entry("glass", SoundType.GLASS),
            Map.entry("cloth", SoundType.WOOL),
            Map.entry("sand", SoundType.SAND),
            Map.entry("snow", SoundType.SNOW),
            Map.entry("ladder", SoundType.LADDER),
            Map.entry("anvil", SoundType.ANVIL),
            Map.entry("plant", SoundType.CROP),
            Map.entry("wool", SoundType.WOOL),
            Map.entry("slime", SoundType.SLIME_BLOCK),
            Map.entry("bamboo", SoundType.BAMBOO),
            Map.entry("lantern", SoundType.LANTERN),
            Map.entry("nether_bricks", SoundType.NETHER_BRICKS),
            Map.entry("netherite", SoundType.NETHERITE_BLOCK));

    /** The map colour a block gets from its sound group when it names no colour of its own. */
    private static final Map<String, Integer> COLOR_BY_SOUND = Map.ofEntries(
            Map.entry("wood", 13), Map.entry("bamboo", 13), Map.entry("ladder", 13),
            Map.entry("stone", 11), Map.entry("anvil", 11), Map.entry("gravel", 11),
            Map.entry("nether_bricks", 35), Map.entry("netherite", 29),
            Map.entry("metal", 6), Map.entry("lantern", 6),
            Map.entry("sand", 2), Map.entry("powder", 2),
            Map.entry("snow", 8), Map.entry("grass", 10), Map.entry("plant", 7),
            Map.entry("cloth", 3), Map.entry("wool", 3),
            Map.entry("glass", 0), Map.entry("slime", 1));

    private static final String[] COLOR_NAMES = {
            "CLEAR", "PALE_GREEN", "PALE_YELLOW", "WHITE_GRAY", "BRIGHT_RED", "PALE_PURPLE", "IRON_GRAY",
            "DARK_GREEN", "WHITE", "LIGHT_BLUE_GRAY", "DIRT_BROWN", "STONE_GRAY", "WATER_BLUE", "OAK_TAN",
            "OFF_WHITE", "ORANGE", "MAGENTA", "LIGHT_BLUE", "YELLOW", "LIME", "PINK", "GRAY", "LIGHT_GRAY",
            "CYAN", "PURPLE", "BLUE", "BROWN", "GREEN", "RED", "BLACK", "GOLD", "DIAMOND_BLUE", "LAPIS_BLUE",
            "EMERALD_GREEN", "SPRUCE_BROWN", "DARK_RED", "TERRACOTTA_WHITE", "TERRACOTTA_ORANGE",
            "TERRACOTTA_MAGENTA", "TERRACOTTA_LIGHT_BLUE", "TERRACOTTA_YELLOW", "TERRACOTTA_LIME",
            "TERRACOTTA_PINK", "TERRACOTTA_GRAY", "TERRACOTTA_LIGHT_GRAY", "TERRACOTTA_CYAN",
            "TERRACOTTA_PURPLE", "TERRACOTTA_BLUE", "TERRACOTTA_BROWN", "TERRACOTTA_GREEN", "TERRACOTTA_RED",
            "TERRACOTTA_BLACK", "DULL_RED", "DULL_PINK", "DARK_CRIMSON", "TEAL", "DARK_AQUA",
            "DARK_DULL_PINK", "BRIGHT_TEAL", "DEEPSLATE_GRAY", "RAW_IRON_PINK", "LICHEN_GREEN"};

    static SoundType sound(String soundGroup) {
        if (soundGroup == null) {
            return SoundType.STONE;
        }
        return SOUNDS.getOrDefault(soundGroup.toLowerCase(Locale.ROOT), SoundType.STONE);
    }

    /** The map colour for a definition, or {@code null} to leave the game's default. */
    static MapColor mapColor(String name, String soundGroup) {
        if (name != null && !name.isEmpty()) {
            String upper = name.toUpperCase(Locale.ROOT);
            for (int id = 0; id < COLOR_NAMES.length; id++) {
                if (COLOR_NAMES[id].equals(upper)) {
                    return MapColor.byId(id);
                }
            }
        }
        if (soundGroup != null) {
            Integer id = COLOR_BY_SOUND.get(soundGroup.toLowerCase(Locale.ROOT));
            return id != null ? MapColor.byId(id) : null;
        }
        return null;
    }
}
