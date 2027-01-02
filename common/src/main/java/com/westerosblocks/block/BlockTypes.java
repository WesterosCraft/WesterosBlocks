package com.westerosblocks.block;

import com.westerosblocks.block.type.WbBeaconBlock;
import com.westerosblocks.block.type.WbCuboidBlock;
import com.westerosblocks.block.type.WbCuboidNeBlock;
import com.westerosblocks.block.type.WbCuboidNsewBlock;
import com.westerosblocks.block.type.WbCuboidNsewudBlock;
import com.westerosblocks.block.type.WbCuboidTurnBlock;
import com.westerosblocks.block.type.WbCuboidNsewStackBlock;
import com.westerosblocks.block.type.WbDoorBlock;
import com.westerosblocks.block.type.WbFenceGateBlock;
import com.westerosblocks.block.type.WbHalfDoorBlock;
import com.westerosblocks.block.type.WbTrapDoorBlock;
import com.westerosblocks.block.type.WbFlowerPotBlock;
import com.westerosblocks.block.type.WbLayerBlock;
import com.westerosblocks.block.type.WbLeavesBlock;
import com.westerosblocks.block.type.WbLogBlock;
import com.westerosblocks.block.type.WbSandBlock;
import com.westerosblocks.block.type.WbSoulSandBlock;
import com.westerosblocks.block.type.WbPlantBlock;
import com.westerosblocks.block.type.WbWebBlock;
import com.westerosblocks.block.type.WbFenceBlock;
import com.westerosblocks.block.type.WbSlabBlock;
import com.westerosblocks.block.type.WbSolidBlock;
import com.westerosblocks.block.type.WbStairBlock;
import com.westerosblocks.block.type.WbWallBlock;
import com.westerosblocks.definition.BlockDefinition;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** The one list of block types: the {@code blockType} ids and the block class each makes. */
public final class BlockTypes {
    private BlockTypes() {
    }

    @FunctionalInterface
    public interface Factory {
        Block create(BlockDefinition definition, BlockBehaviour.Properties properties);
    }

    /** Changes a type makes to the settings every block gets from its definition. */
    @FunctionalInterface
    public interface Settings {
        void apply(BlockDefinition definition, BlockBehaviour.Properties properties);
    }

    public record Type(String id, Factory factory, Settings settings) {
    }

    private static final Map<String, Type> TYPES = new LinkedHashMap<>();

    private static void add(String id, Factory factory) {
        add(id, factory, (definition, properties) -> { });
    }

    private static void add(String id, Factory factory, Settings settings) {
        TYPES.put(id, new Type(id, factory, settings));
    }

    static {
        add("solid", WbSolidBlock::new);
        add("slab", WbSlabBlock::new);
        add("stair", WbStairBlock::new);
        add("wall", WbWallBlock::new);
        add("fence", WbFenceBlock::new);
        add("cuboid", WbCuboidBlock::new, WbCuboidBlock::settings);
        add("cuboid-nsew", WbCuboidNsewBlock::new, WbCuboidBlock::settings);
        add("plant", WbPlantBlock::new, WbPlantBlock::settings);
        add("web", WbWebBlock::new, WbWebBlock::settings);
        add("layer", WbLayerBlock::new, WbLayerBlock::settings);
        add("flowerpot", WbFlowerPotBlock::new);
        add("fencegate", WbFenceGateBlock::new);
        add("sand", WbSandBlock::new);
        add("soul-sand", WbSoulSandBlock::new);
        add("beacon", WbBeaconBlock::new, WbCuboidBlock::settings);
        add("cuboid-ne", WbCuboidNeBlock::new, WbCuboidNeBlock::settings);
        add("cuboid-nsewud", WbCuboidNsewudBlock::new, WbCuboidBlock::settings);
        add("cuboid-16way", WbCuboidTurnBlock::sixteenWay, WbCuboidBlock::settings);
        add("cuboid-8way", WbCuboidTurnBlock::eightWay, WbCuboidBlock::settings);
        add("log", WbLogBlock::new);
        add("leaves", WbLeavesBlock::new, WbLeavesBlock::settings);
        add("door", WbDoorBlock::new);
        add("halfdoor", WbHalfDoorBlock::new);
        add("trapdoor", WbTrapDoorBlock::new);
        add("cuboid-nsew-stack", WbCuboidNsewStackBlock::new, WbCuboidNsewStackBlock::settings);
    }

    /** The type for a {@code blockType} id, or {@code null} while that type is not written yet. */
    public static Type get(String id) {
        return TYPES.get(id);
    }

    public static Set<String> ids() {
        return TYPES.keySet();
    }
}
