package com.westerosblocks.datagen;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.Companions;
import com.westerosblocks.definition.Definitions;
import com.westerosblocks.definition.HarvestLevel;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Writes the block tags: the vanilla tags a block type belongs to, the mining tool tags from
 * {@code harvestLevel}, and the mod's own tags from {@code customTags} and block_tags.json.
 * Entries keep definition order. Test blocks are in no tag.
 */
public final class TagGenerator {
    public static final String TEST_TAB = "westeros_test_tab";

    /** Tag id to its entries: a block id, or a JSON object for an optional entry. */
    private final Map<String, JsonArray> tags = new LinkedHashMap<>();

    private record ExtraTags(List<Entry> blockTags) {
        record Entry(String customTag, List<String> blockNames) {
        }
    }

    /**
     * @param types only blocks of these types are tagged; a tag naming a block that is not
     *              registered would fail to load
     */
    public static void generate(Definitions definitions, Set<String> types, Output output) {
        TagGenerator generator = new TagGenerator();
        generator.addExtraTags();
        for (BlockDefinition block : definitions.all()) {
            if (!TEST_TAB.equals(block.creativeTab()) && types.contains(block.type())) {
                generator.add(block);
            }
        }
        generator.tags.forEach((tag, values) -> {
            JsonObject json = new JsonObject();
            json.add("values", values);
            int colon = tag.indexOf(':');
            output.put("data/" + tag.substring(0, colon) + "/tags/block/" + tag.substring(colon + 1) + ".json", json);
        });
    }

    /** block_tags.json names vanilla and other blocks; they are optional so a missing one is skipped. */
    private void addExtraTags() {
        try (Reader reader = new InputStreamReader(
                TagGenerator.class.getResourceAsStream("/definitions/block_tags.json"), StandardCharsets.UTF_8)) {
            ExtraTags extra = new Gson().fromJson(reader, ExtraTags.class);
            for (ExtraTags.Entry entry : extra.blockTags()) {
                JsonArray values = tags.computeIfAbsent(Assets.NAMESPACE + ":" + entry.customTag(), t -> new JsonArray());
                for (String id : entry.blockNames()) {
                    JsonObject optional = new JsonObject();
                    optional.addProperty("id", id.contains(":") ? id : "minecraft:" + id);
                    optional.addProperty("required", false);
                    values.add(optional);
                }
            }
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private void add(BlockDefinition block) {
        String name = block.name();
        String companion = Companions.of(block.type(), name);
        switch (block.type()) {
            case "door", "halfdoor" -> tag("minecraft:doors", name);
            case "log" -> tag("minecraft:logs", name);
            case "plant" -> tag("minecraft:flowers", name);
            case "flowerpot" -> tag("minecraft:flower_pots", name);
            case "slab" -> tag("minecraft:slabs", name);
            case "fire" -> tag("minecraft:fire", name);
            case "ladder", "oriented_ladder" -> {
                if (!block.options().noClimb()) tag("minecraft:climbable", name);
            }
            case "fence" -> {
                tag("minecraft:fences", name);
                if ("wood".equalsIgnoreCase(block.soundGroup())) tag("minecraft:wooden_fences", name);
            }
            case "fencegate" -> tag("minecraft:fence_gates", name);
            case "trapdoor" -> tag("minecraft:trapdoors", name);
            case "leaves" -> tag("minecraft:leaves", name);
            case "bed" -> tag("minecraft:beds", name);
            case "crop" -> tag("minecraft:crops", name);
            case "torch" -> {
                tag("minecraft:wall_post_override", name);
                tag("minecraft:wall_post_override", companion);
            }
            case "fan" -> {
                tag("minecraft:corals", name);
                tag("minecraft:wall_corals", companion);
            }
            case "rail" -> tag("minecraft:rails", name);
            case "wall" -> tag("minecraft:walls", name);
            case "stair" -> tag("minecraft:stairs", name);
            case "sand" -> tag("minecraft:sand", name);
            case "bigdoor" -> tag(Assets.NAMESPACE + ":big_door", name);
            default -> {
            }
        }
        for (HarvestLevel level : block.harvestLevel()) {
            String tool = toolTag(level.tool());
            if (tool != null) {
                tag(tool, name);
                if (companion != null) tag(tool, companion);
            }
        }
        if (block.options().hasClimb()) {
            tag("minecraft:climbable", name);
        }
        for (String custom : block.customTags()) {
            tag(Assets.NAMESPACE + ":" + custom, name);
        }
    }

    private static String toolTag(String tool) {
        if (tool == null) return null;
        return switch (tool) {
            case "pickaxe" -> "minecraft:mineable/pickaxe";
            case "axe" -> "minecraft:mineable/axe";
            case "shovel" -> "minecraft:mineable/shovel";
            case "hoe" -> "minecraft:mineable/hoe";
            case "sword" -> "minecraft:sword_efficient";
            default -> null;
        };
    }

    private void tag(String tag, String blockName) {
        JsonArray values = tags.computeIfAbsent(tag, t -> new JsonArray());
        String id = Assets.NAMESPACE + ":" + blockName;
        for (int i = 0; i < values.size(); i++) {
            if (values.get(i).isJsonPrimitive() && values.get(i).getAsString().equals(id)) {
                return;
            }
        }
        values.add(id);
    }
}
