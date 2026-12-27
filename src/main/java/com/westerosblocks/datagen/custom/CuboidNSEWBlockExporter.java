package com.westerosblocks.datagen.custom;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.block.custom.WCCuboidNSEWBlock;
import com.westerosblocks.data.BlockDefinition;
import com.westerosblocks.data.CuboidElement;
import com.westerosblocks.data.CuboidElement.CuboidRotation;
import net.minecraft.block.Block;
import net.minecraft.data.client.*;
import net.minecraft.util.Identifier;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Exporter for NSEW (4-directional) cuboid blocks.
 * Extends CuboidBlockExporter and only customizes blockstate generation with facing rotations.
 */
public class CuboidNSEWBlockExporter extends CuboidBlockExporter {

    static final FacingRotation[] NSEW_ROTATIONS = {
        new FacingRotation("north", 270),
        new FacingRotation("east", 0),
        new FacingRotation("south", 90),
        new FacingRotation("west", 180)
    };

    public static void registerCustomCuboidNSEWBlock(BlockStateModelGenerator generator, Block block, BlockDefinition definition) {
        if (!(block instanceof WCCuboidNSEWBlock cuboidBlock)) {
            throw new IllegalArgumentException("Block must be a WCCuboidNSEWBlock instance");
        }

        var states = definition.getStates();
        if (states == null || states.isEmpty()) {
            throw new IllegalStateException("Block definition states should never be null/empty after resolving for block: " + getBlockName(block));
        }
        boolean hasMultipleStates = definition.getStateCount() > 1;

        CuboidNSEWBlockExporter exporter = new CuboidNSEWBlockExporter();
        Map<String, List<TextureSetVariants.Choice>> stateModelMap = exporter.generateModelsReturnMap(generator, block, definition);

        if (stateModelMap.isEmpty()) {
            WesterosBlocks.LOGGER.warn("No models generated for NSEW cuboid block: {}", getBlockName(block));
            return;
        }

        BlockStateSupplier blockState = generateFacingBlockState(block, stateModelMap, states, hasMultipleStates, s -> NSEW_ROTATIONS);
        if (definition.isTrapdoorLike()) {
            Map<String, BlockStateSupplier> parts = new LinkedHashMap<>();
            parts.put("half=bottom,open=false", blockState);
            for (TrapdoorPart part : TrapdoorPart.values()) {
                var models = new PartExporter(part).generateModelsReturnMap(generator, block, definition);
                parts.put(part.key, generateFacingBlockState(block, models, states, hasMultipleStates, s -> NSEW_ROTATIONS));
            }
            blockState = merge(block, parts);
        }
        generator.blockStateCollector.accept(blockState);

        Identifier firstModel = stateModelMap.values().iterator().next().get(0).model();
        registerParentedItemModel(generator, block, firstModel);
    }

    /**
     * The other positions of an {@code options.trapdoor} block. Cuboids are authored facing east, so
     * the hinge is the west edge. Tipping leaves the hinge edge at the bottom (up) or top (down).
     */
    private enum TrapdoorPart {
        TOP("half=top,open=false", "_top", CuboidElement::atTop),
        OPEN_BOTTOM("half=bottom,open=true", "_open", c -> c.atTop().rotateCuboid(CuboidRotation.ROTZ270)),
        OPEN_TOP("half=top,open=true", "_top_open", c -> c.rotateCuboid(CuboidRotation.ROTZ90));

        final String key;
        final String suffix;
        final UnaryOperator<CuboidElement> move;

        TrapdoorPart(String key, String suffix, UnaryOperator<CuboidElement> move) {
            this.key = key;
            this.suffix = suffix;
            this.move = move;
        }
    }

    private static final class PartExporter extends CuboidNSEWBlockExporter {
        private final TrapdoorPart part;

        PartExporter(TrapdoorPart part) {
            this.part = part;
        }

        @Override
        protected List<CuboidElement> getModelCuboids(BlockDefinition definition) {
            return definition.getCuboids().stream().map(part.move).toList();
        }

        @Override
        protected String modelNameSuffix() {
            return part.suffix;
        }
    }

    /** One blockstate file with the variants of every part, each under the part's own properties. */
    private static BlockStateSupplier merge(Block block, Map<String, BlockStateSupplier> parts) {
        return new BlockStateSupplier() {
            @Override
            public Block getBlock() {
                return block;
            }

            @Override
            public JsonElement get() {
                JsonObject variants = new JsonObject();
                parts.forEach((key, part) -> part.get().getAsJsonObject().getAsJsonObject("variants").entrySet()
                        .forEach(e -> variants.add(e.getKey() + "," + key, e.getValue())));
                JsonObject json = new JsonObject();
                json.add("variants", variants);
                return json;
            }
        };
    }
}
