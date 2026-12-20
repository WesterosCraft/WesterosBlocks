package com.westerosblocks.block;

import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.data.BlockDefinition;
import com.westerosblocks.data.BoundingBox;
import com.westerosblocks.data.StateVariant;

import com.westerosblocks.utils.ModProperties;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the Minecraft-side block settings, sounds, map colors and shapes for a resolved
 * {@link BlockDefinition}. The definition holds only data; everything Minecraft builds from it
 * is made here, in the block layer.
 */
public final class BlockSettingsFactory {

    private BlockSettingsFactory() {}

    /**
     * Creates AbstractBlock.Settings from a block definition, optionally copying from another block.
     * Applies strength (hardness/resistance), sound group, map color, luminance, opacity,
     * collision and tool requirements.
     */
    public static AbstractBlock.Settings makeSettings(BlockDefinition def) {
        return makeSettings(def, null);
    }

    public static AbstractBlock.Settings makeSettings(BlockDefinition def, Block copyFrom) {
        AbstractBlock.Settings settings;

        // Start with either copy or fresh settings
        if (copyFrom != null) {
            settings = AbstractBlock.Settings.copy(copyFrom);
        } else {
            settings = AbstractBlock.Settings.create();
        }

        if (def.hasStrength()) {
            // Use strength shorthand if provided (sets both to same value)
            float strength = def.getStrength();
            settings = settings.strength(strength, strength);
        } else if (def.getHardness() != 0.0f || def.getResistance() != 0.0f) {
            settings = settings.strength(def.getHardness(), def.getResistance());
        }

        // Apply sound group
        settings = settings.sounds(BlockMaterialTables.soundGroup(def.getSoundGroup()));

        // Apply map color (used by paper maps + minimap mods like Xaero/Dynmap).
        // Explicit mapColor wins; otherwise derive from soundGroup. Skip when copyFrom
        // is set with no explicit override so we inherit the source block's color.
        if (def.hasMapColor() || copyFrom == null) {
            MapColor resolved = mapColor(def);
            if (resolved != null) {
                settings = settings.mapColor(resolved);
            }
        }

        // Apply luminance (light level 0-15)
        int light = def.getLuminance();
        if (light > 0) {
            settings = settings.luminance(lum -> light);
        }

        // Apply opacity settings
        if (def.isNonOpaque()) {
            settings = settings.nonOpaque();
        }
        // 1.18.2: ambientOcclusion false meant noOcclusion() and isViewBlocking(never).
        if (!def.hasAmbientOcclusion()) {
            settings = settings.nonOpaque().blockVision((state, world, pos) -> false);
        }

        // Apply collision settings
        if (def.hasNoCollision()) {
            settings = settings.noCollision();
        }

        // Apply tool requirements
        if (def.isRequiresTool()) {
            settings = settings.requiresTool();
        }

        return settings;
    }

    /**
     * Overrides the settings luminance function with one that reads the per-state
     * {@code luminance} field from {@link StateVariant}. See
     * {@link #makeSettings}, which already applied the block's own luminance.
     */
    public static AbstractBlock.Settings applyStateLuminance(
            BlockDefinition def,
            AbstractBlock.Settings settings,
            ModProperties.StateProperty stateProperty) {
        List<StateVariant> states = def.getStates();
        if (!def.hasPerStateLuminance() || stateProperty == null || states == null) {
            return settings;
        }
        int fallback = def.getLuminance();
        Map<String, Integer> byState = new HashMap<>();
        for (StateVariant sv : states) {
            int lum = sv.getLuminance() != null ? sv.getLuminance() : fallback;
            byState.put(sv.getStateID(), lum);
        }
        return settings.luminance(state -> {
            if (state.contains(stateProperty)) {
                Integer v = byState.get(state.get(stateProperty));
                if (v != null) return v;
            }
            return fallback;
        });
    }

    // Ports 1.18.2 makeCollisionBoxShape(): union of collisionBoxes (0..1 coords),
    // defaulting to a full cube when none are defined.
    public static VoxelShape makeCollisionBoxShape(BlockDefinition def) {
        List<BoundingBox> collisionBoxes = def.getCollisionBoxes();
        if (collisionBoxes == null || collisionBoxes.isEmpty()) {
            return VoxelShapes.fullCube();
        }
        VoxelShape s = VoxelShapes.empty();
        for (BoundingBox b : collisionBoxes) {
            s = VoxelShapes.union(s, VoxelShapes.cuboid(b.getXMin(), b.getYMin(), b.getZMin(), b.getXMax(), b.getYMax(), b.getZMax()));
        }
        return s;
    }

    /**
     * The block's map color: its explicit {@code mapColor}, else one derived from its sound
     * group. Null when neither gives one, which leaves the settings' color unchanged.
     */
    public static MapColor mapColor(BlockDefinition def) {
        if (def.hasMapColor()) {
            MapColor named = BlockMaterialTables.resolveNamedMapColor(def.getMapColor());
            if (named != null) {
                return named;
            }
            WesterosBlocks.LOGGER.warn("Unknown mapColor '{}' on block '{}' — using soundGroup fallback",
                    def.getMapColor(), def.getBlockName());
        }
        if (def.getSoundGroup() != null) {
            return BlockMaterialTables.mapColorForSoundGroup(def.getSoundGroup());
        }
        return null;
    }
}
