package com.westerosblocks.datagen.providers;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.data.BlockDefinitionRegistry;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.data.DataOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.DataWriter;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public class ModPolytoneProvider implements DataProvider {
    private final DataOutput.PathResolver blockModifiersPathResolver;
    private final DataOutput.PathResolver itemModifiersPathResolver;

    public ModPolytoneProvider(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registryLookup) {
        // Create path resolvers for polytone/block_modifiers and polytone/item_modifiers
        this.blockModifiersPathResolver = output.getResolver(DataOutput.OutputType.RESOURCE_PACK, "polytone/block_modifiers");
        this.itemModifiersPathResolver = output.getResolver(DataOutput.OutputType.RESOURCE_PACK, "polytone/item_modifiers");
    }

    @Override
    public CompletableFuture<?> run(DataWriter writer) {
        Map<String, List<String>> blocksByColormap = new HashMap<>();
        BlockDefinitionRegistry registry = BlockDefinitionRegistry.getInstance();

        if (!registry.isInitialized()) {
            WesterosBlocks.LOGGER.warn("BlockDefinitionRegistry not initialized - skipping Polytone generation");
            return CompletableFuture.completedFuture(null);
        }

        // Blocks with several colorMults, keyed by their ordered colormap ids. Each list
        // entry maps to the tint index of the same position (colorMults[0] -> tintindex 0).
        // Polytone 1.21.1 replaces (not merges) the colormap when two modifiers target one
        // block, so these get one indexed colormap instead of one file per colormap.
        Map<List<String>, List<String>> blocksByIndexedColormaps = new HashMap<>();

        for (BlockColormaps.Entry entry : BlockColormaps.collect()) {
            if (entry.indexed()) {
                blocksByIndexedColormaps.computeIfAbsent(entry.colormapIds(), k -> new ArrayList<>()).add(entry.blockId());
            } else {
                blocksByColormap.computeIfAbsent(entry.colormapIds().get(0), k -> new ArrayList<>()).add(entry.blockId());
            }
        }

        if (blocksByColormap.isEmpty() && blocksByIndexedColormaps.isEmpty()) {
            WesterosBlocks.LOGGER.info("No blocks with colorMult found - skipping Polytone generation");
            return CompletableFuture.completedFuture(null);
        }

        // Create list of write futures
        List<CompletableFuture<?>> futures = new ArrayList<>();

        for (Map.Entry<String, List<String>> entry : blocksByColormap.entrySet()) {
            String colormapId = entry.getKey();
            writeModifiers(writer, futures, colormapId + "_tinted_blocks", entry.getValue(),
                    new JsonPrimitive(WesterosBlocks.MOD_ID + ":" + colormapId));
        }

        for (Map.Entry<List<String>, List<String>> entry : blocksByIndexedColormaps.entrySet()) {
            List<String> colormapIds = entry.getKey();
            JsonObject indexed = new JsonObject();
            for (int i = 0; i < colormapIds.size(); i++) {
                indexed.addProperty(String.valueOf(i), WesterosBlocks.MOD_ID + ":" + colormapIds.get(i));
            }
            writeModifiers(writer, futures, String.join("__", colormapIds) + "_tinted_blocks", entry.getValue(), indexed);
        }

        int fileCount = blocksByColormap.size() + blocksByIndexedColormaps.size();
        WesterosBlocks.LOGGER.info("Successfully generated {} Polytone modifier files ({} in block_modifiers, {} in item_modifiers)",
                fileCount * 2, fileCount, fileCount);

        // Return combined future of all writes
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
    }

    /**
     * Writes the same modifier (targets + colormap) to block_modifiers and item_modifiers.
     */
    private void writeModifiers(DataWriter writer, List<CompletableFuture<?>> futures, String fileName,
                                List<String> blockIds, JsonElement colormap) {
        // Sort block IDs for consistent output
        Collections.sort(blockIds);

        JsonObject json = new JsonObject();
        JsonArray targetsArray = new JsonArray();
        blockIds.forEach(targetsArray::add);
        json.add("targets", targetsArray);
        json.add("colormap", colormap);

        Identifier fileId = Identifier.of(WesterosBlocks.MOD_ID, fileName);
        futures.add(DataProvider.writeToPath(writer, json, blockModifiersPathResolver.resolveJson(fileId)));
        futures.add(DataProvider.writeToPath(writer, json, itemModifiersPathResolver.resolveJson(fileId)));
    }

    @Override
    public String getName() {
        return "Polytone Block & Item Modifiers";
    }
}
