package com.westerosblocks.definition;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every block definition, in registration order. */
public final class Definitions {
    public static final String RESOURCE = "/definitions/WesterosBlocks.json";

    private final List<BlockDefinition> all;
    private final Map<String, BlockDefinition> byName = new LinkedHashMap<>();

    private Definitions(List<BlockDefinition> all) {
        this.all = all;
        all.forEach(def -> byName.put(def.name(), def));
    }

    /** Loads the definitions packed in the mod. */
    public static Definitions load() {
        try (InputStream in = Definitions.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Missing " + RESOURCE);
            }
            return load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** @throws DefinitionException if anything in the file is wrong */
    public static Definitions load(Reader reader) {
        return new Definitions(DefinitionLoader.load(reader));
    }

    public List<BlockDefinition> all() {
        return all;
    }

    public BlockDefinition get(String blockName) {
        return byName.get(blockName);
    }

    public int size() {
        return all.size();
    }

    /** The definition as one line of JSON, fields in file-format order. */
    public static String toJson(BlockDefinition definition) {
        return DefinitionLoader.GSON.toJson(definition);
    }
}
