package com.westerosblocks.contract;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Everything a saved world names: each block with its properties, their values and its
 * default state, plus every item, block entity and entity id. It is read from
 * {@code known_blocks.json}, the list WesterosBlocks 1.21.1 writes of itself.
 *
 * <p>The map is built from these ids and states. A block that is missing, or whose states
 * differ in any way, would corrupt blocks already placed, so {@link #check} reports every
 * such difference and the mod refuses to start on any of them. Blocks the contract does not
 * list are new and always allowed.
 */
public final class WorldContract {
    public static final String RESOURCE = "/definitions/known_blocks.json";
    private static final int FORMAT = 2;

    /** A block's saved form. {@code defaultState} is {@code name=value} pairs joined by commas, sorted by name. */
    public record BlockEntry(boolean item, String defaultState, Map<String, List<String>> properties) {
    }

    private int format;
    private Map<String, BlockEntry> blocks;
    private List<String> items;
    private Map<String, List<String>> blockEntities;
    private List<String> entities;

    private WorldContract() {
    }

    public static WorldContract load() {
        try (InputStream in = WorldContract.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Missing " + RESOURCE);
            }
            return load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static WorldContract load(Reader reader) {
        WorldContract contract = new Gson().fromJson(reader, WorldContract.class);
        if (contract == null || contract.format != FORMAT || contract.blocks == null || contract.items == null
                || contract.blockEntities == null || contract.entities == null) {
            throw new IllegalStateException("known_blocks.json is not a format " + FORMAT + " world contract");
        }
        return contract;
    }

    public Map<String, BlockEntry> blocks() {
        return blocks;
    }

    public List<String> items() {
        return items;
    }

    /** Block entity id to the blocks that use it. */
    public Map<String, List<String>> blockEntities() {
        return blockEntities;
    }

    public List<String> entities() {
        return entities;
    }

    /**
     * Compares what the mod registered with the contract.
     *
     * @return one line per difference that would harm a saved world; empty when there is none
     */
    public List<String> check(Map<String, BlockEntry> registeredBlocks, Set<String> registeredItems,
                              Map<String, List<String>> registeredBlockEntities, Set<String> registeredEntities) {
        List<String> problems = new ArrayList<>();
        for (Map.Entry<String, BlockEntry> entry : new TreeMap<>(blocks).entrySet()) {
            String name = entry.getKey();
            BlockEntry expected = entry.getValue();
            BlockEntry actual = registeredBlocks.get(name);
            if (actual == null) {
                problems.add("Block '" + name + "' is missing");
                continue;
            }
            for (String property : expected.properties().keySet()) {
                if (!actual.properties().containsKey(property)) {
                    problems.add("Block '" + name + "' lost property '" + property + "'");
                }
            }
            for (Map.Entry<String, List<String>> property : actual.properties().entrySet()) {
                List<String> expectedValues = expected.properties().get(property.getKey());
                if (expectedValues == null) {
                    problems.add("Block '" + name + "' gained property '" + property.getKey() + "'");
                } else if (!new HashSet<>(expectedValues).equals(new HashSet<>(property.getValue()))) {
                    problems.add("Block '" + name + "' property '" + property.getKey() + "' has values "
                            + property.getValue() + ", expected " + expectedValues);
                }
            }
            if (!expected.defaultState().equals(actual.defaultState())) {
                problems.add("Block '" + name + "' default state is '" + actual.defaultState()
                        + "', expected '" + expected.defaultState() + "'");
            }
            if (expected.item() && !actual.item()) {
                problems.add("Block '" + name + "' lost its item");
            }
        }
        for (String item : items) {
            if (!registeredItems.contains(item)) {
                problems.add("Item '" + item + "' is missing");
            }
        }
        for (Map.Entry<String, List<String>> entry : new TreeMap<>(blockEntities).entrySet()) {
            List<String> actual = registeredBlockEntities.get(entry.getKey());
            if (actual == null) {
                problems.add("Block entity '" + entry.getKey() + "' is missing");
            } else if (!actual.containsAll(entry.getValue())) {
                List<String> lost = new ArrayList<>(entry.getValue());
                lost.removeAll(actual);
                problems.add("Block entity '" + entry.getKey() + "' no longer covers " + lost);
            }
        }
        for (String entity : entities) {
            if (!registeredEntities.contains(entity)) {
                problems.add("Entity '" + entity + "' is missing");
            }
        }
        return problems;
    }
}
