package com.westerosblocks.block;

import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Block state properties of our own that more than one block type uses. */
public final class WbProperties {
    private WbProperties() {
    }

    /** Set by builders to pick which connected texture a block shows. */
    public static final IntegerProperty CONNECTSTATE = IntegerProperty.create("connectstate", 0, 3);
    /** How far a hanging plant is lowered, in steps of 2 pixels. Not the game's "layers", which other blocks read. */
    public static final IntegerProperty LAYER = IntegerProperty.create("layer", 0, 7);
    /** Set by builders to stop a stair, wall or fence from reshaping itself to its neighbours. */
    public static final BooleanProperty UNCONNECT = BooleanProperty.create("unconnect");
    public static final BooleanProperty SYMMETRICAL = BooleanProperty.create("symmetrical");
}
