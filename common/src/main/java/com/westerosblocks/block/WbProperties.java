package com.westerosblocks.block;

import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Block state properties of our own that more than one block type uses. */
public final class WbProperties {
    private WbProperties() {
    }

    /** Set by builders to pick which connected texture a block shows. */
    public static final IntegerProperty CONNECTSTATE = IntegerProperty.create("connectstate", 0, 3);
    /** Set by builders to stop a stair, wall or fence from reshaping itself to its neighbours. */
    public static final BooleanProperty UNCONNECT = BooleanProperty.create("unconnect");
    public static final BooleanProperty SYMMETRICAL = BooleanProperty.create("symmetrical");
}
