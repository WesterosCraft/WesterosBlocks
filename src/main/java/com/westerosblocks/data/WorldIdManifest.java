package com.westerosblocks.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.block.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;

import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Everything this mod puts into a saved world or inventory, read from the live registries:
 * every block with each property's full value list, its default state and whether it has a
 * block item; every item id; every block entity type with the blocks it is valid for; and
 * every entity type. Saved chunks, block entities, entities and item stacks refer to these
 * ids and values, so removing or changing any of them breaks existing worlds.
 *
 * <p>Dev-only blocks (the test creative tab, not registered in production) are left out.
 *
 * <p>The same text is the committed baseline ({@code definitions/known_blocks.json}, checked by
 * {@link BlockCompatibilityValidator}) and the datagen report
 * ({@code src/main/generated/reports/westerosblocks/known_blocks.json}). It is JSON with one
 * block, item or type per line, so a diff shows each change on one line.
 */
public final class WorldIdManifest {
    public static final int FORMAT = 2;

    /** One registered block. Field order is the order written. */
    public static final class BlockEntry {
        public boolean item;
        /** Default state as {@code prop=value,...} in property-name order; empty without properties. */
        public String defaultState = "";
        /** Property name to every value, in the property's own order. */
        public Map<String, List<String>> properties = new LinkedHashMap<>();
    }

    public int format = FORMAT;
    public Map<String, BlockEntry> blocks = new TreeMap<>();
    public TreeSet<String> items = new TreeSet<>();
    /** Block entity type id to the block ids it is valid for. */
    public Map<String, TreeSet<String>> blockEntities = new TreeMap<>();
    public TreeSet<String> entities = new TreeSet<>();

    private static final Gson COMPACT = new GsonBuilder().disableHtmlEscaping().create();

    /** Reads the manifest of what is registered now. Call after all registration. */
    public static WorldIdManifest capture() {
        WorldIdManifest m = new WorldIdManifest();
        for (Block block : Registries.BLOCK) {
            Identifier id = Registries.BLOCK.getId(block);
            if (!isOurs(id)) continue;
            BlockEntry e = new BlockEntry();
            // Its own block item (wall variants return their standing block's item instead)
            e.item = block.asItem() != Items.AIR && Registries.ITEM.getId(block.asItem()).equals(id);
            BlockState def = block.getDefaultState();
            List<String> defaults = new ArrayList<>();
            for (Property<?> p : block.getStateManager().getProperties()) {
                e.properties.put(p.getName(), valueNames(p));
                defaults.add(p.getName() + "=" + valueName(p, def));
            }
            e.defaultState = String.join(",", defaults);
            m.blocks.put(id.getPath(), e);
        }
        for (Item item : Registries.ITEM) {
            Identifier id = Registries.ITEM.getId(item);
            if (isOurs(id)) m.items.add(id.getPath());
        }
        for (BlockEntityType<?> type : Registries.BLOCK_ENTITY_TYPE) {
            Identifier id = Registries.BLOCK_ENTITY_TYPE.getId(type);
            if (!isOurs(id)) continue;
            TreeSet<String> valid = new TreeSet<>();
            for (Block block : Registries.BLOCK) {
                Identifier blockId = Registries.BLOCK.getId(block);
                boolean ours = blockId.getNamespace().equals(WesterosBlocks.MOD_ID);
                if (ours && ModBlocks.isDevOnly(blockId.getPath())) continue;
                if (type.supports(block.getDefaultState())) {
                    valid.add(ours ? blockId.getPath() : blockId.toString());
                }
            }
            m.blockEntities.put(id.getPath(), valid);
        }
        for (EntityType<?> type : Registries.ENTITY_TYPE) {
            Identifier id = Registries.ENTITY_TYPE.getId(type);
            if (isOurs(id)) m.entities.add(id.getPath());
        }
        return m;
    }

    private static boolean isOurs(Identifier id) {
        return id.getNamespace().equals(WesterosBlocks.MOD_ID) && !ModBlocks.isDevOnly(id.getPath());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static List<String> valueNames(Property p) {
        List<String> out = new ArrayList<>();
        for (Object v : p.getValues()) out.add(p.name((Comparable) v));
        return out;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String valueName(Property p, BlockState state) {
        return p.name(state.get(p));
    }

    /** Default value of one property, from {@link BlockEntry#defaultState}. */
    public static String defaultValue(BlockEntry e, String property) {
        if (e.defaultState.isEmpty()) return null;
        for (String kv : e.defaultState.split(",")) {
            int eq = kv.indexOf('=');
            if (kv.substring(0, eq).equals(property)) return kv.substring(eq + 1);
        }
        return null;
    }

    /** Writes the manifest as JSON with one entry per line (LF line endings, trailing newline). */
    public String toText() {
        StringBuilder sb = new StringBuilder("{\n");
        sb.append("  \"format\": ").append(format).append(",\n");
        sb.append("  \"blocks\": {\n");
        appendEntries(sb, blocks);
        sb.append("  },\n  \"items\": [\n");
        appendList(sb, items);
        sb.append("  ],\n  \"blockEntities\": {\n");
        appendEntries(sb, blockEntities);
        sb.append("  },\n  \"entities\": [\n");
        appendList(sb, entities);
        sb.append("  ]\n}\n");
        return sb.toString();
    }

    private static void appendEntries(StringBuilder sb, Map<String, ?> map) {
        int i = 0;
        for (Map.Entry<String, ?> e : map.entrySet()) {
            sb.append("    ").append(COMPACT.toJson(e.getKey())).append(": ").append(COMPACT.toJson(e.getValue()));
            sb.append(++i < map.size() ? ",\n" : "\n");
        }
    }

    private static void appendList(StringBuilder sb, TreeSet<String> list) {
        int i = 0;
        for (String s : list) {
            sb.append("    ").append(COMPACT.toJson(s)).append(++i < list.size() ? ",\n" : "\n");
        }
    }

    /** Parses a manifest written by {@link #toText()}; rejects older formats. */
    public static WorldIdManifest parse(Reader reader) {
        JsonElement json = JsonParser.parseReader(reader);
        JsonObject obj = json.getAsJsonObject();
        if (!obj.has("format") || obj.get("format").getAsInt() != FORMAT) {
            throw new IllegalStateException("known_blocks.json is not format " + FORMAT
                    + "; regenerate it from the last release (see AGENTS.md)");
        }
        return COMPACT.fromJson(obj, WorldIdManifest.class);
    }
}
