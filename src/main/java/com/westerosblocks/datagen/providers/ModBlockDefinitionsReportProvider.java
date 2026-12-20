package com.westerosblocks.datagen.providers;

import com.google.common.hash.Hashing;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.data.BlockDefinition;
import com.westerosblocks.data.BlockDefinitionRegistry;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.DataWriter;
import net.minecraft.registry.RegistryWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Writes {@code reports/westerosblocks/block_definitions.json}: every block definition as the
 * mod uses it, after block sets are expanded, one block per line and sorted by name. A change to
 * a block set or a shared value shows up in the diff on every block it reaches. It is committed
 * with the rest of the datagen output and is not packed into the jar.
 */
public class ModBlockDefinitionsReportProvider implements DataProvider {
    public static final String REPORT_PATH = "reports/" + WesterosBlocks.MOD_ID + "/block_definitions.json";
    private static final int FORMAT = 1;
    private static final Gson COMPACT = new GsonBuilder().disableHtmlEscaping().create();

    private final Path output;

    public ModBlockDefinitionsReportProvider(FabricDataOutput output,
                                             CompletableFuture<RegistryWrapper.WrapperLookup> registryLookup) {
        this.output = output.getPath().resolve(REPORT_PATH);
    }

    @Override
    public CompletableFuture<?> run(DataWriter writer) {
        return CompletableFuture.runAsync(() -> {
            byte[] bytes = buildReport().getBytes(StandardCharsets.UTF_8);
            try {
                writer.write(output, bytes, Hashing.sha1().hashBytes(bytes));
            } catch (IOException e) {
                throw new RuntimeException("Could not write " + REPORT_PATH, e);
            }
        });
    }

    static String buildReport() {
        List<BlockDefinition> definitions = BlockDefinitionRegistry.getInstance().getAllDefinitions().stream()
            .sorted(Comparator.comparing(BlockDefinition::getBlockName))
            .toList();
        StringBuilder sb = new StringBuilder("{\n");
        sb.append("  \"format\": ").append(FORMAT).append(",\n");
        sb.append("  \"blocks\": {\n");
        for (int i = 0; i < definitions.size(); i++) {
            BlockDefinition definition = definitions.get(i);
            sb.append("    ").append(COMPACT.toJson(definition.getBlockName())).append(": ")
                .append(COMPACT.toJson(definition));
            sb.append(i + 1 < definitions.size() ? ",\n" : "\n");
        }
        sb.append("  }\n}\n");
        return sb.toString();
    }

    @Override
    public String getName() {
        return "Block Definitions Report";
    }
}
