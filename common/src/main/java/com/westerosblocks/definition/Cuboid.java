package com.westerosblocks.definition;

import java.util.List;

/**
 * One box of a block's model. {@code sideTextures} gives, per face, the index into the
 * block's texture list; {@code shape} names a non-box form such as a crossed plant.
 */
public record Cuboid(double xMin, double xMax, double yMin, double yMax, double zMin, double zMax,
                     int[] sideTextures, int[] sideRotations, boolean[] noTint, String shape) {

    public static Cuboid of(double xMin, double yMin, double zMin, double xMax, double yMax, double zMax,
                            int[] sideTextures) {
        return new Cuboid(xMin, xMax, yMin, yMax, zMin, zMax, sideTextures, null, null, null);
    }

    public static Cuboid of(Box box) {
        return new Cuboid(box.xMin(), box.xMax(), box.yMin(), box.yMax(), box.zMin(), box.zMax(),
                null, null, null, null);
    }

    /** The smallest box that holds every cuboid in the list. */
    public static Box bounds(List<Cuboid> cuboids) {
        double minX = 1, minY = 1, minZ = 1, maxX = 0, maxY = 0, maxZ = 0;
        for (Cuboid c : cuboids) {
            minX = Math.min(minX, c.xMin);
            minY = Math.min(minY, c.yMin);
            minZ = Math.min(minZ, c.zMin);
            maxX = Math.max(maxX, c.xMax);
            maxY = Math.max(maxY, c.yMax);
            maxZ = Math.max(maxZ, c.zMax);
        }
        return new Box(minX, maxX, minY, maxY, minZ, maxZ);
    }
}
