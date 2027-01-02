package com.westerosblocks.block;

import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Block state properties of our own that more than one block type uses. */
public final class WbProperties {
    private WbProperties() {
    }

    /** Set by builders to pick which connected texture a block shows. */
    public static final IntegerProperty CONNECTSTATE = IntegerProperty.create("connectstate", 0, 3);
    public static final BooleanProperty SYMMETRICAL = BooleanProperty.create("symmetrical");
}
