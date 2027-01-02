package com.westerosblocks.block;

import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.Cuboid;
import com.westerosblocks.definition.StateDefinition;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A shape for each way a block can face, made from cuboids drawn for one horizontal
 * facing. Horizontal facings turn the cuboids about the block's vertical axis; up and down
 * first turn them to face east and then tip them over.
 */
public final class FacingShapes {
    /** Minimum and maximum corner of a box, in block units. */
    private record Bounds(double x1, double y1, double z1, double x2, double y2, double z2) {
        Bounds turnClockwise(int quarterTurns) {
            Bounds b = this;
            for (int i = 0; i < Math.floorMod(quarterTurns, 4); i++) {
                b = new Bounds(1 - b.z2, b.y1, b.x1, 1 - b.z1, b.y2, b.x2);
            }
            return b;
        }

        Bounds tipUp() {
            return new Bounds(1 - y2, x1, z1, 1 - y1, x2, z2);
        }

        Bounds tipDown() {
            return new Bounds(y1, 1 - x2, z1, y2, 1 - x1, z2);
        }
    }

    private final Map<Direction, VoxelShape> byFacing = new EnumMap<>(Direction.class);

    private FacingShapes(List<Cuboid> cuboids, Direction drawnFor) {
        for (Direction facing : Direction.values()) {
            VoxelShape shape = Shapes.empty();
            for (Cuboid c : cuboids) {
                Bounds b = new Bounds(c.xMin(), c.yMin(), c.zMin(), c.xMax(), c.yMax(), c.zMax());
                Direction turnTo = facing.getAxis().isHorizontal() ? facing : Direction.EAST;
                b = b.turnClockwise(turnTo.get2DDataValue() - drawnFor.get2DDataValue());
                if (facing == Direction.UP) b = b.tipUp();
                if (facing == Direction.DOWN) b = b.tipDown();
                shape = Shapes.or(shape, Shapes.box(b.x1, b.y1, b.z1, b.x2, b.y2, b.z2));
            }
            byFacing.put(facing, shape);
        }
    }

    private FacingShapes(VoxelShape same) {
        for (Direction facing : Direction.values()) {
            byFacing.put(facing, same);
        }
    }

    /** The shapes of one state; a state without cuboids is a full block. */
    public static FacingShapes of(StateDefinition state, Direction drawnFor) {
        if (!drawnFor.getAxis().isHorizontal()) {
            throw new IllegalArgumentException("Cuboids must be drawn for a horizontal facing, not " + drawnFor);
        }
        List<Cuboid> cuboids = state.cuboids();
        return cuboids == null || cuboids.isEmpty() ? new FacingShapes(Shapes.block()) : new FacingShapes(cuboids, drawnFor);
    }

    /** The shapes of a list of cuboids drawn for {@code drawnFor}; an empty list is a full block. */
    public static FacingShapes of(List<Cuboid> cuboids, Direction drawnFor) {
        return cuboids == null || cuboids.isEmpty() ? new FacingShapes(Shapes.block()) : new FacingShapes(cuboids, drawnFor);
    }

    /** The shapes of every state of a block, in state order. */
    public static List<FacingShapes> ofStates(BlockDefinition definition, Direction drawnFor) {
        return definition.states().stream().map(state -> of(state, drawnFor)).toList();
    }

    public VoxelShape get(Direction facing) {
        return byFacing.get(facing);
    }
}
