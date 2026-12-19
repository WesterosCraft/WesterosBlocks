package com.westerosblocks.data;

import com.google.gson.Gson;
import com.westerosblocks.WesterosBlocks;
import westeroscraft.blockstateconverter.BlockStateConverter;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * World-save compatibility guard. Compares what the mod registers now ({@link WorldIdManifest#capture()})
 * with the committed baseline {@value #BASELINE_RESOURCE}, taken from the last release, and fails
 * startup if anything an existing world or inventory relies on has changed:
 * <ul>
 *   <li>a block, item, block entity type or entity type id is gone;</li>
 *   <li>a block lost a property (removed or renamed), lost a value, or changed a default value;</li>
 *   <li>a block gained a property (placed blocks have no value for it and load with the default),
 *       unless {@value #CHANGES_RESOURCE} lists that exact property and default;</li>
 *   <li>a block lost its block item;</li>
 *   <li>a block entity type stopped accepting a block it accepted before.</li>
 * </ul>
 * New ids and new values are fine.
 *
 * <p>With the config flag {@code exportKnownBlocks} problems are only logged, so a new baseline can
 * be written. Never regenerate the baseline to make a failing check pass: a failure means an existing
 * block changed, which needs Jacob's okay and a migration.
 */
public final class BlockCompatibilityValidator {

    /** Committed baseline from the last release, in {@link WorldIdManifest} format. */
    public static final String BASELINE_RESOURCE = "/definitions/known_blocks.json";
    /** Reviewed exceptions: properties added to existing blocks on purpose. */
    public static final String CHANGES_RESOURCE = "/definitions/known_blocks_changes.json";

    private BlockCompatibilityValidator() {}

    /** Gson target for {@value #CHANGES_RESOURCE}. */
    static final class ReviewedChanges {
        List<AddedProperty> addedProperties = new ArrayList<>();
    }

    static final class AddedProperty {
        String block;
        String property;
        /** Value blocks placed before the change load with; must equal the new default. */
        String existingBlocksLoadAs;
        String reason;
    }

    /**
     * Checks the current registries against the baseline. Call after every block, item, block
     * entity and entity has been registered.
     *
     * @param reportOnly when true, log problems instead of throwing (baseline-regeneration mode)
     */
    public static void validate(WorldIdManifest current, boolean reportOnly) {
        WorldIdManifest baseline = loadBaseline();
        if (baseline == null) {
            // A missing baseline must never disarm the guard silently in a release build.
            String msg = "No world-compatibility baseline bundled at " + BASELINE_RESOURCE;
            if (!reportOnly) throw new IllegalStateException(msg);
            WesterosBlocks.LOGGER.warn("{} - skipping the check (exportKnownBlocks is on)", msg);
            return;
        }
        ReviewedChanges reviewed = loadReviewedChanges();

        // Blocks with conversion rules are allowed to change: the converter proves every old state
        // converts to a valid current one and no current state is mistaken for an old one.
        BlockStateConverter converter = BlockStateRules.CONVERTER;
        List<String> errors = compare(baseline, current, reviewed, converter);
        errors.addAll(converter.verify(schema(baseline), schema(current)));

        if (errors.isEmpty()) {
            WesterosBlocks.LOGGER.info("World compatibility check passed: {} baseline blocks, {} items, {} block "
                    + "entities, {} entities all still present and unchanged.", baseline.blocks.size(),
                    baseline.items.size(), baseline.blockEntities.size(), baseline.entities.size());
            return;
        }
        IllegalStateException failure = BlockDefinitionRegistry.definitionErrors(
                "WesterosBlocks changed blocks or ids that existing worlds rely on (baseline " + BASELINE_RESOURCE
                + "). Fix the change, or get Jacob's okay and add a migration", errors);
        if (reportOnly) {
            WesterosBlocks.LOGGER.error(failure.getMessage());
            WesterosBlocks.LOGGER.warn("exportKnownBlocks is on - continuing so a new baseline can be written.");
            return;
        }
        throw failure;
    }

    private static BlockStateConverter.Schema schema(WorldIdManifest manifest) {
        return new BlockStateConverter.Schema() {
            @Override public Set<String> blocks() {
                Set<String> names = new java.util.LinkedHashSet<>();
                for (String b : manifest.blocks.keySet()) names.add(WesterosBlocks.MOD_ID + ":" + b);
                return names;
            }
            @Override public Map<String, List<String>> properties(String block) {
                WorldIdManifest.BlockEntry e = manifest.blocks.get(block.substring(block.indexOf(':') + 1));
                return e == null || !block.startsWith(WesterosBlocks.MOD_ID + ":") ? null : e.properties;
            }
        };
    }

    static List<String> compare(WorldIdManifest baseline, WorldIdManifest current, ReviewedChanges reviewed, BlockStateConverter converter) {
        List<String> errors = new ArrayList<>();
        Set<AddedProperty> usedReviews = new HashSet<>();

        for (Map.Entry<String, WorldIdManifest.BlockEntry> known : baseline.blocks.entrySet()) {
            String name = known.getKey();
            WorldIdManifest.BlockEntry old = known.getValue();
            WorldIdManifest.BlockEntry now = current.blocks.get(name);
            if (now == null) {
                errors.add("block '" + name + "' is gone (removed or renamed)");
                continue;
            }
            if (old.item && !now.item) {
                errors.add("block '" + name + "' lost its block item");
            }
            if (converter.handles(WesterosBlocks.MOD_ID + ":" + name)) continue; // checked by converter.verify
            for (Map.Entry<String, List<String>> prop : old.properties.entrySet()) {
                List<String> nowValues = now.properties.get(prop.getKey());
                if (nowValues == null) {
                    errors.add("block '" + name + "' lost property '" + prop.getKey() + "' (removed or renamed); "
                            + "was " + prop.getKey() + "=" + String.join(",", prop.getValue())
                            + ", now " + describe(now));
                    continue;
                }
                List<String> lost = new ArrayList<>(prop.getValue());
                lost.removeAll(nowValues);
                if (!lost.isEmpty()) {
                    errors.add("block '" + name + "' property '" + prop.getKey() + "' lost value(s) "
                            + String.join(",", lost) + "; was " + String.join(",", prop.getValue())
                            + ", now " + String.join(",", nowValues));
                }
                String oldDefault = WorldIdManifest.defaultValue(old, prop.getKey());
                String nowDefault = WorldIdManifest.defaultValue(now, prop.getKey());
                if (oldDefault != null && !oldDefault.equals(nowDefault)) {
                    errors.add("block '" + name + "' default " + prop.getKey() + " changed from " + oldDefault
                            + " to " + nowDefault);
                }
            }
            for (String added : now.properties.keySet()) {
                if (old.properties.containsKey(added)) continue;
                String nowDefault = WorldIdManifest.defaultValue(now, added);
                AddedProperty review = findReview(reviewed, name, added);
                if (review == null) {
                    errors.add("block '" + name + "' gained property '" + added + "' ("
                            + String.join(",", now.properties.get(added)) + "); placed blocks will load as "
                            + added + "=" + nowDefault + ". If that is intended, list it in " + CHANGES_RESOURCE);
                } else if (!review.existingBlocksLoadAs.equals(nowDefault)) {
                    errors.add("block '" + name + "' gained property '" + added + "' with default " + nowDefault
                            + ", but " + CHANGES_RESOURCE + " says placed blocks load as "
                            + review.existingBlocksLoadAs);
                    usedReviews.add(review);
                } else {
                    usedReviews.add(review);
                }
            }
        }

        for (String item : baseline.items) {
            if (!current.items.contains(item)) errors.add("item '" + item + "' is gone (removed or renamed)");
        }
        for (Map.Entry<String, ? extends Set<String>> be : baseline.blockEntities.entrySet()) {
            Set<String> now = current.blockEntities.get(be.getKey());
            if (now == null) {
                errors.add("block entity type '" + be.getKey() + "' is gone (removed or renamed)");
                continue;
            }
            for (String block : be.getValue()) {
                if (!now.contains(block)) {
                    errors.add("block entity type '" + be.getKey() + "' no longer accepts block '" + block + "'");
                }
            }
        }
        for (String entity : baseline.entities) {
            if (!current.entities.contains(entity)) errors.add("entity type '" + entity + "' is gone (removed or renamed)");
        }

        for (AddedProperty review : reviewed.addedProperties) {
            if (!usedReviews.contains(review)) {
                WesterosBlocks.LOGGER.warn("{} entry for block '{}' property '{}' matches no change against the "
                        + "baseline (already in the baseline, or not added); remove it once the baseline is refreshed.",
                        CHANGES_RESOURCE, review.block, review.property);
            }
        }
        return errors;
    }

    private static AddedProperty findReview(ReviewedChanges reviewed, String block, String property) {
        for (AddedProperty p : reviewed.addedProperties) {
            if (block.equals(p.block) && property.equals(p.property)) return p;
        }
        return null;
    }

    private static String describe(WorldIdManifest.BlockEntry e) {
        if (e.properties.isEmpty()) return "(no properties)";
        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, List<String>> p : e.properties.entrySet()) {
            parts.add(p.getKey() + "=" + String.join(",", p.getValue()));
        }
        return String.join(" ", parts);
    }

    private static WorldIdManifest loadBaseline() {
        try (InputStream in = BlockCompatibilityValidator.class.getResourceAsStream(BASELINE_RESOURCE)) {
            if (in == null) return null;
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return WorldIdManifest.parse(reader);
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Could not read " + BASELINE_RESOURCE + ": " + e, e);
        }
    }

    private static ReviewedChanges loadReviewedChanges() {
        try (InputStream in = BlockCompatibilityValidator.class.getResourceAsStream(CHANGES_RESOURCE)) {
            if (in == null) return new ReviewedChanges();
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                ReviewedChanges changes = new Gson().fromJson(reader, ReviewedChanges.class);
                if (changes == null || changes.addedProperties == null) return new ReviewedChanges();
                for (AddedProperty p : changes.addedProperties) {
                    if (p.block == null || p.property == null || p.existingBlocksLoadAs == null) {
                        throw new IllegalStateException(CHANGES_RESOURCE
                                + ": every addedProperties entry needs block, property and existingBlocksLoadAs");
                    }
                }
                return changes;
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Could not read " + CHANGES_RESOURCE + ": " + e, e);
        }
    }
}
