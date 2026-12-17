package com.westerosblocks.data;

import com.westerosblocks.WesterosBlocks;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Writes {@link WorldIdManifest#capture()} to {@code known_blocks.json} in the config directory
 * when the config flag {@code exportKnownBlocks} is on.
 *
 * <p>The same manifest is written on every {@code runDatagen} to
 * {@code src/main/generated/reports/westerosblocks/known_blocks.json}; at a release,
 * {@code ./gradlew updateKnownBlocks} copies it to the committed baseline
 * {@code src/main/resources/definitions/known_blocks.json}. This config export is for
 * checking a jar outside the dev tree.
 */
public final class KnownBlocksExporter {

    private static final String FILENAME = "known_blocks.json";

    private KnownBlocksExporter() {}

    public static void export() {
        Path outputFile = FabricLoader.getInstance().getConfigDir().resolve(FILENAME);
        WesterosBlocks.LOGGER.info("Exporting known-blocks manifest to: {}", outputFile.toAbsolutePath());
        try {
            WorldIdManifest manifest = WorldIdManifest.capture();
            Files.writeString(outputFile, manifest.toText(), StandardCharsets.UTF_8);
            WesterosBlocks.LOGGER.info("Exported {} blocks, {} items, {} block entities, {} entities to {}",
                manifest.blocks.size(), manifest.items.size(), manifest.blockEntities.size(),
                manifest.entities.size(), FILENAME);
        } catch (IOException e) {
            WesterosBlocks.LOGGER.error("Failed to export " + FILENAME, e);
        }
    }
}
