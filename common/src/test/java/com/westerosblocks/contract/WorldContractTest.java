package com.westerosblocks.contract;

import com.westerosblocks.contract.WorldContract.BlockEntry;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldContractTest {
    private final WorldContract contract = WorldContract.load();

    private List<String> check(Map<String, BlockEntry> blocks) {
        return contract.check(blocks, new HashSet<>(contract.items()), contract.blockEntities(),
                new HashSet<>(contract.entities()));
    }

    @Test
    void holdsTheWholeMap() {
        assertEquals(5463, contract.blocks().size());
        assertEquals(5449, contract.items().size());
        assertEquals(24, contract.blockEntities().size());
        assertEquals(2, contract.entities().size());
        long states = contract.blocks().values().stream()
                .mapToLong(b -> b.properties().values().stream().mapToLong(List::size).reduce(1, (x, y) -> x * y))
                .sum();
        assertEquals(586_363, states);
    }

    @Test
    void identicalRegistrationPasses() {
        assertTrue(check(contract.blocks()).isEmpty());
    }

    @Test
    void newBlockIsAllowed() {
        Map<String, BlockEntry> blocks = new HashMap<>(contract.blocks());
        blocks.put("brand_new_block", new BlockEntry(true, "", Map.of()));
        assertTrue(check(blocks).isEmpty());
    }

    @Test
    void everyKindOfChangeIsReported() {
        BlockEntry banner = contract.blocks().get("algood_banner");
        assertEquals("facing=east,half=lower,waterlogged=false", banner.defaultState());

        Map<String, BlockEntry> missing = new HashMap<>(contract.blocks());
        missing.remove("algood_banner");
        assertEquals(List.of("Block 'algood_banner' is missing"), check(missing));

        Map<String, List<String>> fewer = new HashMap<>(banner.properties());
        fewer.remove("half");
        assertEquals(List.of("Block 'algood_banner' lost property 'half'"),
                check(with("algood_banner", new BlockEntry(true, banner.defaultState(), fewer))));

        Map<String, List<String>> more = new HashMap<>(banner.properties());
        more.put("lit", List.of("true", "false"));
        assertEquals(List.of("Block 'algood_banner' gained property 'lit'"),
                check(with("algood_banner", new BlockEntry(true, banner.defaultState(), more))));

        Map<String, List<String>> renamedValue = new HashMap<>(banner.properties());
        renamedValue.put("half", List.of("top", "lower"));
        assertEquals(1, check(with("algood_banner", new BlockEntry(true, banner.defaultState(), renamedValue))).size());

        assertEquals(1, check(with("algood_banner",
                new BlockEntry(true, "facing=north,half=lower,waterlogged=false", banner.properties()))).size());
        assertEquals(List.of("Block 'algood_banner' lost its item"),
                check(with("algood_banner", new BlockEntry(false, banner.defaultState(), banner.properties()))));
    }

    private Map<String, BlockEntry> with(String name, BlockEntry entry) {
        Map<String, BlockEntry> blocks = new HashMap<>(contract.blocks());
        blocks.put(name, entry);
        return blocks;
    }
}
