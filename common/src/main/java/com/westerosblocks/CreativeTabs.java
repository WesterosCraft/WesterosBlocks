package com.westerosblocks;

import com.westerosblocks.block.ModBlocks;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.Definitions;
import com.westerosblocks.platform.Platform;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The mod's creative tabs. A definition names its tab with {@code creativeTab}; inside a tab
 * blocks keep definition order. The test tab exists only in a development run.
 */
public final class CreativeTabs {
    public static final String TEST_TAB = "westeros_test_tab";

    private record Tab(String id, String title, String icon) {
    }

    private static final List<Tab> TABS = List.of(
            new Tab("westeros_cobblestone_tab", "Cobblestone", "cobblestone"),
            new Tab("westeros_fieldstone_tab", "Fieldstone", "light_grey_brick"),
            new Tab("westeros_smooth_ashlar_tab", "Smooth Ashlar", "grey_light_stone"),
            new Tab("westeros_quarter_ashlar_tab", "Quarter Ashlar", "small_smooth_stone_brick"),
            new Tab("westeros_medium_ashlar_tab", "Medium Ashlar", "grey_granite"),
            new Tab("westeros_half_ashlar_tab", "Half Ashlar", "stone_brick"),
            new Tab("westeros_polished_stone_tab", "Polished Stone", "grey_granite_polished"),
            new Tab("westeros_brick_tab", "Brick", "small_orange_bricks"),
            new Tab("westeros_marble_plaster_tab", "Marble and Plaster", "marble_pillar"),
            new Tab("westeros_timber_frame_tab", "Timber Frame", "timber_oak_reach_brick_crosshatch"),
            new Tab("westeros_roofing_tab", "Roofing", "orange_slate"),
            new Tab("westeros_wood_planks_tab", "Wood and Planks", "oak_vertical_planks"),
            new Tab("westeros_panelling_carvings_tab", "Panelling and Carvings", "dragon_carving"),
            new Tab("westeros_metal_tab", "Metal", "oxidized_bronze_block"),
            new Tab("westeros_windows_glass_tab", "Windows and Glass", "coloured_sept_window"),
            new Tab("westeros_furniture_tab", "Furniture", "table_oak"),
            new Tab("westeros_decor_tab", "Decor", "dead_hare"),
            new Tab("westeros_lighting_tab", "Lighting", "red_lantern2"),
            new Tab("westeros_tool_blocks_tab", "Tool Blocks", "piston_extension"),
            new Tab("westeros_food_blocks_tab", "Food Blocks", "squash"),
            new Tab("westeros_cloth_fibers_tab", "Cloth and Fibers", "fancy_blue_carpet"),
            new Tab("westeros_banners_tab", "Banners", "westeroscraft_banner"),
            new Tab("westeros_terrain_sets_tab", "Terrain Sets", "terrainset_eastern_islands"),
            new Tab("westeros_grass_dirt_tab", "Grass and Dirt", "classic_grass_block"),
            new Tab("westeros_sand_gravel_tab", "Sand and Gravel", "sand_skeleton"),
            new Tab("westeros_logs_tab", "Logs", "weirwood_face_4"),
            new Tab("westeros_foliage_tab", "Foliage", "weirwood_leaves"),
            new Tab("westeros_grasses_shrubs_tab", "Grasses and Shrubs", "thick_grass"),
            new Tab("westeros_flowers_tab", "Flowers", "blue_bells"),
            new Tab("westeros_crops_herbs_tab", "Crops and Herbs", "crop_wheat"),
            new Tab("westeros_water_air_tab", "Water and Air", "falling_water_block_one"),
            new Tab("westeros_misc_tab", "Miscellaneous", "piled_bones"),
            new Tab("westeros_utility_tab", "Utility", "approval_utility_block"),
            new Tab("westeros_do_not_use_tab", "Do Not Use", "note_utility_block"),
            new Tab(TEST_TAB, "Test", "test_block"));

    private CreativeTabs() {
    }

    /** Registers every tab. Call after the blocks are queued for registration. */
    public static void register(Definitions definitions) {
        Map<String, List<Supplier<Block>>> byTab = new LinkedHashMap<>();
        TABS.forEach(tab -> byTab.put(tab.id(), new ArrayList<>()));
        List<String> problems = new ArrayList<>();
        for (BlockDefinition def : definitions.all()) {
            List<Supplier<Block>> blocks = byTab.get(def.creativeTab());
            if (blocks == null) {
                problems.add("Block '" + def.name() + "' names unknown creativeTab '" + def.creativeTab() + "'");
            } else if (ModBlocks.all().containsKey(def.name())) {
                blocks.add(ModBlocks.all().get(def.name()));
            }
        }
        if (!problems.isEmpty()) {
            throw new IllegalStateException("WesterosBlocks could not fill its creative tabs:\n  "
                    + String.join("\n  ", problems));
        }
        for (Tab tab : TABS) {
            if (tab.id().equals(TEST_TAB) && !Platform.INSTANCE.isDevelopment()) {
                continue;
            }
            List<Supplier<Block>> blocks = byTab.get(tab.id());
            Platform.INSTANCE.registerCreativeTab(tab.id(), Component.literal(tab.title()),
                    () -> icon(tab, blocks),
                    () -> blocks.stream().map(block -> block.get().asItem()).toList());
        }
    }

    /** The tab's named icon, or its first block while the icon's block type is not written yet. */
    private static ItemStack icon(Tab tab, List<Supplier<Block>> blocks) {
        Item item = BuiltInRegistries.ITEM.getOptional(WesterosBlocks.id(tab.icon())).orElse(null);
        if (item == null) {
            item = blocks.isEmpty() ? Items.STONE : blocks.getFirst().get().asItem();
        }
        return new ItemStack(item);
    }
}
