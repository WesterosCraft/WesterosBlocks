package com.westerosblocks.block;

import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.Box;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Builds what the game needs from a definition: block properties and shapes. */
public final class BlockSettings {
    private BlockSettings() {
    }

    public static BlockBehaviour.Properties properties(BlockDefinition def) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of();
        if (def.strength() != null) {
            properties.strength(def.strength(), def.strength());
        } else if (def.hardness() != 0 || def.resistance() != 0) {
            properties.strength(def.hardness(), def.resistance());
        }
        properties.sound(Materials.sound(def.soundGroup()));
        MapColor color = Materials.mapColor(def.mapColor(), def.soundGroup());
        if (color != null) {
            properties.mapColor(color);
        }
        int light = def.luminance();
        if (light > 0) {
            properties.lightLevel(state -> light);
        }
        if (def.nonOpaque()) {
            properties.noOcclusion();
        }
        if (!def.ambientOcclusion()) {
            properties.noOcclusion().isViewBlocking((state, level, pos) -> false);
        }
        if (def.noCollision()) {
            properties.noCollision();
        }
        if (def.requiresTool()) {
            properties.requiresCorrectToolForDrops();
        }
        return properties;
    }

    /** The union of the definition's {@code collisionBoxes}, or a full block when it has none. */
    public static VoxelShape collisionShape(BlockDefinition def) {
        if (def.collisionBoxes() == null || def.collisionBoxes().isEmpty()) {
            return Shapes.block();
        }
        VoxelShape shape = Shapes.empty();
        for (Box box : def.collisionBoxes()) {
            shape = Shapes.or(shape, shape(box));
        }
        return shape;
    }

    public static VoxelShape shape(Box box) {
        return Shapes.box(box.xMin(), box.yMin(), box.zMin(), box.xMax(), box.yMax(), box.zMax());
    }
}
