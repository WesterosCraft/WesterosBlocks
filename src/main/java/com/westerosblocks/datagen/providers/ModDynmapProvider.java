package com.westerosblocks.datagen.providers;

import com.google.common.hash.Hashing;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.westerosblocks.WesterosBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.data.DataOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.DataWriter;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Writes the tint list Dynmap (through DynmapBlockScan) reads from
 * {@code assets/westerosblocks/dynmap/blockstateoverrides.json}, and copies the colormaps it
 * names to {@code assets/westerosblocks/textures/colormap/}.
 *
 * <p>Dynmap does not run Polytone, so without this list it tints every face that has a
 * {@code tintindex} with the vanilla grass colormap, and stone renders green on the map.
 * The list holds the same blocks and colormaps as {@link ModPolytoneProvider}.
 *
 * <p>A Dynmap tint override takes one colormap for the whole block, so:
 * <ul>
 *   <li>Blocks tinted only by the {@code grass} colormap are left out: Dynmap's own grass
 *   tinting is already right for them, and an override would tint every face.</li>
 *   <li>Blocks with several {@code colorMults} get their first colormap that is not
 *   {@code grass} (e.g. the leaf colormap of {@code bushy_grass_*}).</li>
 * </ul>
 */
public class ModDynmapProvider implements DataProvider {
    /** Colormaps Dynmap already handles itself, so they get no override. */
    private static final Set<String> SKIPPED_COLORMAPS = Set.of("grass");
    private static final String COLORMAP_SOURCE_DIR = "assets/" + WesterosBlocks.MOD_ID + "/polytone/colormaps/";

    private final DataOutput.PathResolver dynmapPathResolver;
    private final DataOutput.PathResolver colormapPathResolver;

    public ModDynmapProvider(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registryLookup) {
        this.dynmapPathResolver = output.getResolver(DataOutput.OutputType.RESOURCE_PACK, "dynmap");
        this.colormapPathResolver = output.getResolver(DataOutput.OutputType.RESOURCE_PACK, "textures/colormap");
    }

    @Override
    public CompletableFuture<?> run(DataWriter writer) {
        // namespace -> block path -> colormap id, sorted for stable output
        Map<String, Map<String, String>> tinting = new TreeMap<>();
        for (BlockColormaps.Entry entry : BlockColormaps.collect()) {
            String colormapId = entry.colormapIds().stream()
                    .filter(id -> !SKIPPED_COLORMAPS.contains(id))
                    .findFirst()
                    .orElse(null);
            if (colormapId == null) {
                continue;
            }
            Identifier blockId = Identifier.of(entry.blockId());
            tinting.computeIfAbsent(blockId.getNamespace(), k -> new TreeMap<>())
                    .put(blockId.getPath(), colormapId);
        }

        if (tinting.isEmpty()) {
            WesterosBlocks.LOGGER.info("No tinted blocks found - skipping Dynmap tint list");
            return CompletableFuture.completedFuture(null);
        }

        Set<String> usedColormaps = new TreeSet<>();
        JsonObject tintingJson = new JsonObject();
        int blockCount = 0;
        for (Map.Entry<String, Map<String, String>> ns : tinting.entrySet()) {
            JsonObject blocksJson = new JsonObject();
            for (Map.Entry<String, String> block : ns.getValue().entrySet()) {
                JsonArray colormap = new JsonArray();
                // Resolved by Dynmap as assets/westerosblocks/textures/colormap/<id>.png
                colormap.add(WesterosBlocks.MOD_ID + ":colormap/" + block.getValue());
                JsonObject override = new JsonObject();
                override.add("colormap", colormap);
                JsonArray overrides = new JsonArray();
                overrides.add(override);
                blocksJson.add(block.getKey(), overrides);
                usedColormaps.add(block.getValue());
                blockCount++;
            }
            tintingJson.add(ns.getKey(), blocksJson);
        }

        JsonObject json = new JsonObject();
        json.add("overrides", new JsonObject());
        json.add("tinting", tintingJson);

        List<CompletableFuture<?>> futures = new ArrayList<>();
        futures.add(DataProvider.writeToPath(writer, json,
                dynmapPathResolver.resolveJson(Identifier.of(WesterosBlocks.MOD_ID, "blockstateoverrides"))));

        for (String colormapId : usedColormaps) {
            futures.add(CompletableFuture.runAsync(() -> copyColormap(writer, colormapId)));
        }

        WesterosBlocks.LOGGER.info("Generated Dynmap tint list: {} blocks, {} colormaps", blockCount, usedColormaps.size());
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
    }

    /** Copies polytone/colormaps/<id>.png to textures/colormap/<id>.png, where Dynmap looks. */
    private void copyColormap(DataWriter writer, String colormapId) {
        Path source = findColormap(colormapId);
        if (source == null) {
            throw new IllegalStateException("Colormap " + COLORMAP_SOURCE_DIR + colormapId + ".png not found");
        }
        try {
            byte[] bytes = Files.readAllBytes(source);
            Path target = colormapPathResolver.resolve(Identifier.of(WesterosBlocks.MOD_ID, colormapId), "png");
            writer.write(target, bytes, Hashing.sha1().hashBytes(bytes));
        } catch (IOException e) {
            throw new RuntimeException("Could not copy colormap " + colormapId, e);
        }
    }

    private static Path findColormap(String colormapId) {
        ModContainer container = FabricLoader.getInstance().getModContainer(WesterosBlocks.MOD_ID).orElse(null);
        if (container == null) {
            return null;
        }
        for (Path root : container.getRootPaths()) {
            Path path = root.resolve(COLORMAP_SOURCE_DIR + colormapId + ".png");
            if (Files.isRegularFile(path)) {
                return path;
            }
        }
        return null;
    }

    @Override
    public String getName() {
        return "Dynmap Tint List";
    }
}
