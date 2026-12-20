package com.westerosblocks.data;

import com.westerosblocks.block.BlockType;
import com.westerosblocks.block.BlockTypes;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Finds definition keys that a block's type never reads, such as {@code "stack"} on a solid
 * block or {@code "options.unconnect"} on a door. Such a key does nothing in the game, so it is a
 * load error, like a key no type reads at all ({@link DefinitionKeyChecker}).
 *
 * <p>Only keys that some types read and others don't are checked here: {@link #TYPE_SPECIFIC}
 * and every key under {@code options}. Each type lists the ones it reads with
 * {@code BlockType.Builder.reads}. Runs on block set variants too, after they expand.
 */
final class DefinitionTypeChecker {
    /** Top-level keys only some types read. */
    private static final Set<String> TYPE_SPECIFIC = Set.of(
        "stack", "woodType", "itemTexture", "customItemTexture", "lightOpacity", "particle", "itemTextureIndex");

    /** Option keys every type reads: the "Cyclable" item tooltip, and the climbable tag. */
    private static final Set<String> ALL_TYPES = Set.of("options.toggleOnUse", "options.hasClimb");

    /**
     * Keys that do nothing on these types today but are kept until Jacob decides to wire each
     * up or delete it (see the "Ignored fields" decision in the block definitions redesign).
     * Remove an entry once its decision is carried out. Keyed {@code "<type>:<key>"}.
     */
    private static final Map<String, String> AWAITING_DECISION = Map.ofEntries(
        Map.entry("flowerpot:options.plantId", "never read: the pot doesn't use the plant id"),
        Map.entry("table:woodType", "never read: tables have no wood type"),
        Map.entry("particle:particle", "never read: emitters take their particle from their Polytone file"),
        Map.entry("cuboid-ne:itemTexture", "never read: waits on the itemTextureIndex flat-icon work"),
        Map.entry("cuboid-nsew:itemTexture", "never read: waits on the itemTextureIndex flat-icon work"),
        Map.entry("bed:itemTexture", "never read: waits on the itemTextureIndex flat-icon work"),
        Map.entry("cuboid:itemTextureIndex", "never read: to be wired up as flat item icons"),
        Map.entry("cuboid-ne:itemTextureIndex", "never read: to be wired up as flat item icons"),
        Map.entry("cuboid-nsew:itemTextureIndex", "never read: to be wired up as flat item icons"),
        Map.entry("cuboid-nsew-stack:itemTextureIndex", "never read: to be wired up as flat item icons"),
        Map.entry("cuboid:lightOpacity", "never read: only solid blocks read it (always 0 here)"),
        Map.entry("cuboid-ne:lightOpacity", "never read: only solid blocks read it (always 0 here)"),
        Map.entry("pane:lightOpacity", "never read: only solid blocks read it (always 0 here)"),
        Map.entry("slab:lightOpacity", "never read: only solid blocks read it (always 0 here)"),
        Map.entry("arrow-slit:lightOpacity", "never read: only solid blocks read it (always 0 here)"));

    private DefinitionTypeChecker() {}

    static void check(Collection<BlockDefinition> definitions, List<String> errors) {
        Map<String, Field> optionFields = DefinitionKeyChecker.fieldsOf(OptionsProperties.class);
        Map<String, Field> topFields = DefinitionKeyChecker.fieldsOf(BlockDefinition.class);
        for (BlockDefinition definition : definitions) {
            BlockType type = BlockTypes.of(definition);
            if (type == null) {
                continue; // reported by the loader as an unknown type
            }
            for (String key : TYPE_SPECIFIC) {
                if (isSet(topFields.get(key), definition)) {
                    report(definition, type, key, errors);
                }
            }
            OptionsProperties options = definition.getOptions();
            if (options != null) {
                for (Map.Entry<String, Field> e : optionFields.entrySet()) {
                    if (isSet(e.getValue(), options)) {
                        report(definition, type, "options." + e.getKey(), errors);
                    }
                }
            }
        }
    }

    private static void report(BlockDefinition definition, BlockType type, String key, List<String> errors) {
        if (ALL_TYPES.contains(key) || type.reads(key) || AWAITING_DECISION.containsKey(type.id() + ":" + key)) {
            return;
        }
        errors.add("'" + definition.getBlockName() + "': key '" + key + "' does nothing on block type '"
            + type.id() + "'");
    }

    private static boolean isSet(Field field, Object owner) {
        if (field == null) {
            return false;
        }
        try {
            field.setAccessible(true);
            return field.get(owner) != null;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot read " + field, e);
        }
    }
}
