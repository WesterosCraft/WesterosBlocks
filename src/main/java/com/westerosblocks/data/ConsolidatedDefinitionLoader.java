package com.westerosblocks.data;

import com.westerosblocks.block.BlockTypes;
import com.westerosblocks.block.BlockType;
import com.google.gson.*;
import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.WesterosCreativeModeTabs;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads all block definitions and block set definitions from the single
 * consolidated definitions/WesterosBlocks.json file:
 *
 * <pre>
 * {
 *     "blocks": [ { BlockDefinition }, ... ],
 *     "blockSets": [ { BlockSetDefinition }, ... ]
 * }
 * </pre>
 *
 * Array order is authoritative: definitions register (and appear in creative
 * tabs) in the order they are declared in the file, blocks first, then
 * expanded block sets.
 */
public class ConsolidatedDefinitionLoader {
    /**
     * Custom deserializer for TooltipEntry that handles both formats:
     * - Simple string: "tooltip text" -> TooltipEntry{text: "tooltip text", format: "GRAY"}
     * - Object: {"text": "tooltip text", "format": "RED"} -> TooltipEntry{text: "tooltip text", format: "RED"}
     */
    private static final JsonDeserializer<TooltipEntry> TOOLTIP_ENTRY_DESERIALIZER =
        (json, typeOfT, context) -> {
            if (json == null || json.isJsonNull()) {
                return null;
            }
            if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
                // Simple string format - convert to TooltipEntry with default format
                return new TooltipEntry(json.getAsString(), "GRAY");
            } else if (json.isJsonObject()) {
                // Object format - deserialize manually
                JsonObject obj = json.getAsJsonObject();
                String text = obj.has("text") ? obj.get("text").getAsString() : "";
                String format = obj.has("format") ? obj.get("format").getAsString() : "GRAY";
                return new TooltipEntry(text, format);
            }
            return null;
        };

    private static final Gson GSON = new GsonBuilder()
        .setPrettyPrinting()
        .registerTypeAdapter(TooltipEntry.class, TOOLTIP_ENTRY_DESERIALIZER)
        .create();

    /** Gson target for the sectioned file. */
    private static class ConsolidatedDefinitions {
        List<BlockDefinition> blocks;
        List<BlockSetDefinition> blockSets;
    }

    private final String definitionsFilePath;
    private final List<String> errors = new ArrayList<>();
    private ConsolidatedDefinitions parsed;

    public ConsolidatedDefinitionLoader(String definitionsFilePath) {
        this.definitionsFilePath = definitionsFilePath;
    }

    /**
     * Problems found while reading definitions (unparsable entries, missing names or types,
     * unknown types, duplicates). The registry fails startup if any are present, so a broken
     * definition can never be dropped silently.
     */
    public List<String> getErrors() {
        return errors;
    }

    /**
     * Reads and parses the consolidated definitions file from mod resources.
     *
     * @return true if the file was found and parsed
     */
    public boolean load() {
        WesterosBlocks.LOGGER.info("Loading block definitions from: {}", definitionsFilePath);

        ModContainer container = FabricLoader.getInstance().getModContainer(WesterosBlocks.MOD_ID).orElse(null);
        if (container == null) {
            WesterosBlocks.LOGGER.error("Could not find mod container for {}", WesterosBlocks.MOD_ID);
            return false;
        }

        String pathWithoutSlash = definitionsFilePath.startsWith("/")
            ? definitionsFilePath.substring(1)
            : definitionsFilePath;

        // In dev environments the mod container can expose multiple root paths;
        // load from the first one containing the file so it is parsed exactly once.
        for (Path rootPath : container.getRootPaths()) {
            Path filePath = rootPath.resolve(pathWithoutSlash);
            if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
                continue;
            }
            try {
                String content = Files.readString(filePath);
                JsonElement tree = JsonParser.parseString(content);
                parsed = GSON.fromJson(tree, ConsolidatedDefinitions.class);
                if (parsed != null && tree.isJsonObject()) {
                    // Gson drops keys it has no field for; report each one instead.
                    DefinitionKeyChecker.checkSection(tree.getAsJsonObject(), "blocks", BlockDefinition.class,
                        "blockName", errors);
                    DefinitionKeyChecker.checkSection(tree.getAsJsonObject(), "blockSets", BlockSetDefinition.class,
                        "baseBlockName", errors);
                }
                if (parsed == null) {
                    WesterosBlocks.LOGGER.error("Consolidated definitions file is empty: {}", filePath);
                    return false;
                }
                // Both sections are required (schemas/westerosblocks.schema.json); a missing
                // section means the file is corrupt or was mis-edited.
                if (parsed.blocks == null || parsed.blockSets == null) {
                    WesterosBlocks.LOGGER.error("Consolidated definitions file is missing its '{}' section: {}",
                        parsed.blocks == null ? "blocks" : "blockSets", filePath);
                    parsed = null;
                    return false;
                }
                return true;
            } catch (IOException e) {
                WesterosBlocks.LOGGER.error("Failed to read consolidated definitions file: {}", filePath, e);
                return false;
            } catch (JsonSyntaxException e) {
                WesterosBlocks.LOGGER.error("Invalid JSON syntax in consolidated definitions file: {}", filePath, e);
                return false;
            }
        }

        WesterosBlocks.LOGGER.error("Consolidated definitions file not found: {}", definitionsFilePath);
        return false;
    }

    /**
     * Returns the individual block definitions from the "blocks" section,
     * keyed by block name in declaration order.
     */
    public Map<String, BlockDefinition> getBlockDefinitions() {
        Map<String, BlockDefinition> definitions = new LinkedHashMap<>();

        if (parsed == null || parsed.blocks == null) {
            WesterosBlocks.LOGGER.warn("Consolidated definitions file has no 'blocks' section");
            return definitions;
        }

        for (int i = 0; i < parsed.blocks.size(); i++) {
            addDefinition(i, parsed.blocks.get(i), definitions);
        }

        WesterosBlocks.LOGGER.info("Successfully loaded {} block definitions", definitions.size());
        return definitions;
    }

    /**
     * Returns the block set definitions from the "blockSets" section,
     * keyed by base block name in declaration order.
     */
    public Map<String, BlockSetDefinition> getBlockSetDefinitions() {
        Map<String, BlockSetDefinition> definitions = new LinkedHashMap<>();

        if (parsed == null || parsed.blockSets == null) {
            WesterosBlocks.LOGGER.warn("Consolidated definitions file has no 'blockSets' section");
            return definitions;
        }

        for (int i = 0; i < parsed.blockSets.size(); i++) {
            BlockSetDefinition definition = parsed.blockSets.get(i);
            if (definition == null) {
                error("blockSets[" + i + "] could not be parsed (null entry)");
                continue;
            }

            if (definition.getBaseBlockName() == null || definition.getBaseBlockName().isEmpty()) {
                error("blockSets[" + i + "] has no baseBlockName");
                continue;
            }

            if (definitions.containsKey(definition.getBaseBlockName())) {
                error("Duplicate block set '" + definition.getBaseBlockName() + "' (blockSets[" + i + "])");
                continue;
            }

            definitions.put(definition.getBaseBlockName(), definition);
            WesterosBlocks.LOGGER.debug("Loaded block set definition: {} with {} variants",
                definition.getBaseBlockName(),
                definition.hasVariants() ? definition.getVariants().size() : 0);
        }

        WesterosBlocks.LOGGER.info("Successfully loaded {} block set definitions", definitions.size());
        return definitions;
    }

    /**
     * Validates and adds a block definition to the definitions map.
     *
     * Every problem is recorded in {@link #getErrors()}; the registry then fails startup.
     *
     * @param index The definition's position in the "blocks" array (for error messages)
     * @param definition The block definition to add
     * @param definitions The map to add the definition to
     * @return true if the definition was successfully added, false if validation failed
     */
    private boolean addDefinition(int index, BlockDefinition definition, Map<String, BlockDefinition> definitions) {
        if (definition == null) {
            error("blocks[" + index + "] could not be parsed (null entry)");
            return false;
        }

        if (definition.getBlockName() == null || definition.getBlockName().isEmpty()) {
            error("blocks[" + index + "] has no blockName (blockType '" + definition.getBlockType() + "')");
            return false;
        }

        if (definition.getBlockType() == null || definition.getBlockType().isEmpty()) {
            error("Block '" + definition.getBlockName() + "' (blocks[" + index + "]) has no blockType");
            return false;
        }

        if (BlockTypes.of(definition) == null) {
            error("Block '" + definition.getBlockName() + "' (blocks[" + index + "]) has unknown blockType '"
                + definition.getBlockType() + "'");
            return false;
        }

        // Initialize the definition after loading (normalizes textures, inherits properties, etc.)
        try {
            definition.doInit();
            WesterosBlocks.LOGGER.debug("Initialized block definition: {}", definition.getBlockName());
        } catch (Exception e) {
            WesterosBlocks.LOGGER.error("Failed to initialize block definition '{}'",
                definition.getBlockName(), e);
            error("Block '" + definition.getBlockName() + "' (blocks[" + index + "]) failed to initialize: " + e);
            return false;
        }

        if (definitions.containsKey(definition.getBlockName())) {
            error("Duplicate blockName '" + definition.getBlockName() + "' (blocks[" + index + "])");
        }

        definitions.put(definition.getBlockName(), definition);
        WesterosBlocks.LOGGER.debug("Loaded block definition: {} ({})",
            definition.getBlockName(), definition.getBlockType());

        return true;
    }

    private void error(String message) {
        WesterosBlocks.LOGGER.error("Definition error in {}: {}", definitionsFilePath, message);
        errors.add(message);
    }

    public Map<String, List<BlockDefinition>> groupByType(Map<String, BlockDefinition> definitions) {
        Map<String, List<BlockDefinition>> groupedDefinitions = new LinkedHashMap<>();

        for (BlockDefinition definition : definitions.values()) {
            String blockType = definition.getBlockType();
            groupedDefinitions.computeIfAbsent(blockType, k -> new ArrayList<>()).add(definition);
        }

        return groupedDefinitions;
    }

    public void validateDefinitions(Map<String, BlockDefinition> definitions) {
        int validCount = 0;
        int warningCount = 0;

        for (BlockDefinition definition : definitions.values()) {
            boolean isValid = true;

            // Check textures (skip for custom model blocks as they handle textures in model files,
            // for particle emitters which have no block textures by design, and for definitions
            // whose states are all flagged as custom models)
            boolean stateLevelCustomModel = definition.getStates() != null
                    && !definition.getStates().isEmpty()
                    && definition.getStates().stream().allMatch(s -> s.isCustomModel());
            boolean skipTextureCheck = definition.hasCustomModel()
                    || stateLevelCustomModel
                    || BlockTypes.has(definition, BlockType.Trait.NO_BLOCK_TEXTURES);
            if (!skipTextureCheck) {
                // Check if block has textures defined either directly, in randomTextures, or in states
                boolean hasTextures = false;

                // Check direct textures
                if (definition.getTextures() != null && !definition.getTextures().isEmpty()) {
                    hasTextures = true;
                }

                // Check random textures
                if (definition.getRandomTextures() != null && !definition.getRandomTextures().isEmpty()) {
                    hasTextures = true;
                }

                // Check textures in states
                if (definition.getStates() != null && !definition.getStates().isEmpty()) {
                    for (var state : definition.getStates()) {
                        if ((state.getTextures() != null && !state.getTextures().isEmpty()) ||
                            (state.getRandomTextures() != null && !state.getRandomTextures().isEmpty())) {
                            hasTextures = true;
                            break;
                        }
                    }
                }

                // Check textures in stack property (for cuboid-nsew-stack blocks)
                if (definition.getStack() != null && !definition.getStack().isEmpty()) {
                    for (var stackElement : definition.getStack()) {
                        if (stackElement.getTextures() != null && !stackElement.getTextures().isEmpty()) {
                            hasTextures = true;
                            break;
                        }
                    }
                }

                if (!hasTextures) {
                    error("Block '" + definition.getBlockName() + "' has no textures defined");
                    warningCount++;
                    isValid = false;
                }
            }

            if (definition.getLabel() == null || definition.getLabel().isEmpty()) {
                error("Block '" + definition.getBlockName() + "' has no label defined");
                warningCount++;
                isValid = false;
            }

            if (isValid) {
                validCount++;
            }
        }

        WesterosBlocks.LOGGER.info("Validation complete: {} valid, {} with warnings", validCount, warningCount);
    }

    /**
     * Validates block set definitions.
     *
     * @param definitions Map of block set definitions to validate
     */
    public void validateBlockSets(Map<String, BlockSetDefinition> definitions) {
        int validCount = 0;
        int warningCount = 0;

        for (BlockSetDefinition definition : definitions.values()) {
            boolean isValid = true;

            // Check if textures are defined
            if (!definition.hasTextures()) {
                error("Block set '" + definition.getBaseBlockName() + "' has no textures defined");
                warningCount++;
                isValid = false;
            }

            // Check if base label is defined
            if (definition.getBaseLabel() == null || definition.getBaseLabel().isEmpty()) {
                // Test-tab sets never reach production, so a missing label there is only a warning
                if (WesterosCreativeModeTabs.TEST_TAB_NAME.equals(definition.getCreativeTab())) {
                    WesterosBlocks.LOGGER.warn("Test block set '{}' has no baseLabel defined", definition.getBaseBlockName());
                } else {
                    error("Block set '" + definition.getBaseBlockName() + "' has no baseLabel defined");
                }
                warningCount++;
                isValid = false;
            }

            // Check if hardness is defined
            if (definition.getHardness() == null) {
                WesterosBlocks.LOGGER.warn("Block set '{}' has no hardness defined", definition.getBaseBlockName());
                warningCount++;
                isValid = false;
            }

            // Check if sound is defined
            if (definition.getSoundGroup() == null || definition.getSoundGroup().isEmpty()) {
                WesterosBlocks.LOGGER.warn("Block set '{}' has no stepSound defined", definition.getBaseBlockName());
                warningCount++;
                isValid = false;
            }

            if (isValid) {
                validCount++;
            }
        }

        WesterosBlocks.LOGGER.info("Block set validation complete: {} valid, {} with warnings", validCount, warningCount);
    }
}
