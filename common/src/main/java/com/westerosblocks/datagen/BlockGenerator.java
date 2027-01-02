package com.westerosblocks.datagen;

import com.westerosblocks.definition.BlockDefinition;

/** Writes the blockstate, models and item definition for the blocks of one block type. */
@FunctionalInterface
public interface BlockGenerator {
    void generate(BlockDefinition block, Assets assets);
}
