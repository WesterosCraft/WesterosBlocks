package com.westerosblocks.datagen.providers;

import com.google.common.hash.Hashing;
import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.data.WorldIdManifest;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.DataWriter;
import net.minecraft.registry.RegistryWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

/**
 * Writes {@code reports/westerosblocks/known_blocks.json}: every block with all its property
 * values, default state and item, plus every item, block entity and entity id
 * ({@link WorldIdManifest}), one per line. It is committed with the rest of the datagen output,
 * so a diff shows each block whose states changed on one line. It is not packed into the jar;
 * {@code ./gradlew updateKnownBlocks} copies it to the startup baseline at a release.
 */
public class ModKnownBlocksProvider implements DataProvider {
    public static final String REPORT_PATH = "reports/" + WesterosBlocks.MOD_ID + "/known_blocks.json";

    private final Path output;

    public ModKnownBlocksProvider(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registryLookup) {
        this.output = output.getPath().resolve(REPORT_PATH);
    }

    @Override
    public CompletableFuture<?> run(DataWriter writer) {
        return CompletableFuture.runAsync(() -> {
            byte[] bytes = WorldIdManifest.capture().toText().getBytes(StandardCharsets.UTF_8);
            try {
                writer.write(output, bytes, Hashing.sha1().hashBytes(bytes));
            } catch (IOException e) {
                throw new RuntimeException("Could not write " + REPORT_PATH, e);
            }
        });
    }

    @Override
    public String getName() {
        return "Known Blocks Manifest";
    }
}
