package com.westerosblocks.block;

import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.Box;
import com.westerosblocks.definition.StateDefinition;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.HashMap;
import java.util.Map;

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

    /**
     * Makes the block's light follow its {@code state} property, for definitions that give
     * any state its own {@code luminance}. States that give none use the block's.
     */
    public static void applyStateLight(BlockDefinition def, BlockBehaviour.Properties properties) {
        if (def.stateIds().isEmpty() || def.states().stream().allMatch(state -> state.luminance() == null)) {
            return;
        }
        int fallback = def.luminance();
        Map<String, Integer> byState = new HashMap<>();
        for (StateDefinition state : def.states()) {
            byState.put(state.id(), state.luminance() != null ? state.luminance() : fallback);
        }
        // Runs once per block state while the state is being built, so it reads the
        // property from the state itself: the block's own fields are not set yet.
        properties.lightLevel(blockState -> {
            for (Property<?> property : blockState.getProperties()) {
                if (property instanceof StateProperty stateProperty) {
                    return byState.getOrDefault(blockState.getValue(stateProperty), fallback);
                }
            }
            return fallback;
        });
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
