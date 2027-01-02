package com.westerosblocks.definition;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Holds the new loader to the 1.21.1 mod: for every block, the resolved definition must be
 * the same, character for character, as the one WesterosBlocks 1.21.1 wrote in its
 * {@code block_definitions.json} report.
 */
class DefinitionsTest {
    private static Definitions definitions;
    private static Map<String, String> reference;

    @BeforeAll
    static void load() throws IOException {
        definitions = Definitions.load();
        reference = new LinkedHashMap<>();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(new GZIPInputStream(
                DefinitionsTest.class.getResourceAsStream("/reference/block_definitions.json.gz")),
                StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                // Block lines look like:    "name": {...},
                if (!line.startsWith("    \"")) {
                    continue;
                }
                int split = line.indexOf("\": {");
                String json = line.substring(split + 3);
                reference.put(line.substring(5, split), json.endsWith(",") ? json.substring(0, json.length() - 1) : json);
            }
        }
    }

    @Test
    void sameBlocksAsReference() {
        List<String> names = definitions.all().stream().map(BlockDefinition::name).sorted().toList();
        assertEquals(new ArrayList<>(reference.keySet()).stream().sorted().toList(), names);
    }

    @Test
    void everyDefinitionMatchesReference() {
        List<String> different = new ArrayList<>();
        for (BlockDefinition def : definitions.all()) {
            if (!Definitions.toJson(def).equals(reference.get(def.name()))) {
                different.add(def.name());
            }
        }
        String first = different.isEmpty() ? "" : different.getFirst();
        assertTrue(different.isEmpty(), () -> different.size() + " definitions differ, first: " + first
                + "\n  new: " + Definitions.toJson(definitions.get(first))
                + "\n  old: " + reference.get(first));
    }

    @Test
    void unknownKeyIsRejected() {
        String json = "{\"blocks\":[{\"blockName\":\"a\",\"blockType\":\"solid\",\"lable\":\"A\"}],\"blockSets\":[]}";
        DefinitionException e = assertThrows(DefinitionException.class, () -> Definitions.load(new StringReader(json)));
        assertTrue(e.problems().getFirst().contains("unknown key 'lable'"), e.getMessage());
    }

    @Test
    void duplicateNameIsRejected() {
        String json = "{\"blocks\":[{\"blockName\":\"a\",\"blockType\":\"solid\"},"
                + "{\"blockName\":\"a\",\"blockType\":\"solid\"}],\"blockSets\":[]}";
        assertThrows(DefinitionException.class, () -> Definitions.load(new StringReader(json)));
    }
}
