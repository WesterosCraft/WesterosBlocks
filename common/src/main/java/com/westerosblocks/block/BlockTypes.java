package com.westerosblocks.block;

import com.westerosblocks.block.entity.WbFurnaceBlockEntity;
import com.westerosblocks.block.type.WbBeaconBlock;
import com.westerosblocks.block.type.WbBenchBlock;
import com.westerosblocks.block.type.WbChairBlock;
import com.westerosblocks.block.type.WbBigDoorBlock;
import com.westerosblocks.block.entity.WbBigDoorBlockEntity;
import com.westerosblocks.block.type.WbItemFrameBlock;
import com.westerosblocks.block.entity.WbItemFrameBlockEntity;
import com.westerosblocks.block.type.WbArrowSlitBlock;
import com.westerosblocks.block.type.WbAwningBlock;
import com.westerosblocks.block.type.WbBalconyBlock;
import com.westerosblocks.block.type.WbTallDoorBlock;
import com.westerosblocks.block.type.WbMountedBlock;
import com.westerosblocks.block.type.WbMountedSlabBlock;
import com.westerosblocks.block.type.WbFanBlock;
import com.westerosblocks.block.type.WbWallFanBlock;
import com.westerosblocks.block.type.WbTorchBlock;
import com.westerosblocks.block.type.WbWallTorchBlock;
import com.westerosblocks.block.type.WbParticleBlock;
import com.westerosblocks.block.type.WbTableBlock;
import com.westerosblocks.block.type.WbBedBlock;
import com.westerosblocks.block.type.WbCropBlock;
import com.westerosblocks.block.type.WbPaneBlock;
import com.westerosblocks.block.type.WbLadderBlock;
import com.westerosblocks.block.type.WbOrientedLadderBlock;
import com.westerosblocks.block.type.WbRailBlock;
import com.westerosblocks.block.type.WbFireBlock;
import com.westerosblocks.block.type.WbVinesBlock;
import com.westerosblocks.block.type.WbBuntingBlock;
import com.westerosblocks.block.type.WbCeilingBuntingBlock;
import com.westerosblocks.block.type.WbFlowerbedBlock;
import com.westerosblocks.block.type.WbFurnaceBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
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

    /** Makes the block entity of a block of this type. */
    @FunctionalInterface
    public interface BlockEntityMaker {
        BlockEntity create(BlockDefinition definition, BlockPos pos, BlockState state);
    }

    /**
     * @param companion   makes the type's second block (see {@code Companions}), or null
     * @param blockEntity makes the block entity every block of the type has, or null
     */
    public record Type(String id, Factory factory, Settings settings, Factory companion, BlockEntityMaker blockEntity) {
    }

    private static final Map<String, Type> TYPES = new LinkedHashMap<>();

    private static void add(String id, Factory factory) {
        add(id, factory, (definition, properties) -> { });
    }

    private static void add(String id, Factory factory, Settings settings) {
        TYPES.put(id, new Type(id, factory, settings, null, null));
    }

    private static void companion(String id, Factory companion) {
        Type type = TYPES.get(id);
        TYPES.put(id, new Type(id, type.factory(), type.settings(), companion, type.blockEntity()));
    }

    private static void blockEntity(String id, BlockEntityMaker maker) {
        Type type = TYPES.get(id);
        TYPES.put(id, new Type(id, type.factory(), type.settings(), type.companion(), maker));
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
        add("furnace", WbFurnaceBlock::new, WbFurnaceBlock::settings);
        blockEntity("furnace", WbFurnaceBlockEntity::new);
        add("flowerbed", WbFlowerbedBlock::new, WbFlowerbedBlock::settings);
        add("bunting", WbBuntingBlock::new);
        companion("bunting", WbCeilingBuntingBlock::new);
        add("bed", WbBedBlock::new);
        add("crop", WbCropBlock::new, WbCropBlock::settings);
        add("pane", WbPaneBlock::new);
        add("ladder", WbLadderBlock::new, WbLadderBlock::settings);
        add("oriented_ladder", WbOrientedLadderBlock::new, WbOrientedLadderBlock::settings);
        add("rail", WbRailBlock::new, WbRailBlock::settings);
        add("fire", WbFireBlock::new);
        add("vines", WbVinesBlock::new);
        add("mounted", WbMountedBlock::new);
        add("mounted_slab", WbMountedSlabBlock::new);
        add("fan", WbFanBlock::new);
        companion("fan", WbWallFanBlock::new);
        add("torch", WbTorchBlock::new);
        companion("torch", WbWallTorchBlock::new);
        add("particle", WbParticleBlock::new, WbParticleBlock::settings);
        add("table", WbTableBlock::new);
        add("arrow-slit", WbArrowSlitBlock::new);
        add("awning", WbAwningBlock::new);
        add("balcony", WbBalconyBlock::new);
        add("talldoor", WbTallDoorBlock::new, WbTallDoorBlock::settings);
        add("item-frame", WbItemFrameBlock::new, WbItemFrameBlock::settings);
        blockEntity("item-frame", WbItemFrameBlockEntity::new);
        add("bigdoor", WbBigDoorBlock::new, WbBigDoorBlock::settings);
        blockEntity("bigdoor", WbBigDoorBlockEntity::new);
        add("chair", WbChairBlock::new);
        add("bench", WbBenchBlock::new);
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
