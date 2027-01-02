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

    /** A quarter turn about the Z axis, with how the six faces' textures move and turn with it. */
    public enum Tip {
        /** East face ends up facing down. */
        DOWN(new int[] {5, 4, 2, 3, 0, 1}, new int[] {270, 90, 270, 90, 90, 90}),
        /** East face ends up facing up. */
        UP(new int[] {4, 5, 2, 3, 1, 0}, new int[] {90, 270, 90, 270, 270, 270});

        private final int[] faceFrom;
        private final int[] faceTurn;

        Tip(int[] faceFrom, int[] faceTurn) {
            this.faceFrom = faceFrom;
            this.faceTurn = faceTurn;
        }
    }

    /** This cuboid turned three quarter turns about the vertical axis, textures carried along. */
    public Cuboid turnedY270() {
        int[] from = {0, 1, 5, 4, 2, 3};
        int[] textures = null;
        if (sideTextures != null) {
            textures = new int[6];
            for (int i = 0; i < 6; i++) {
                textures[i] = sideTextures[from[i]];
            }
        }
        boolean[] untinted = null;
        if (noTint != null) {
            untinted = new boolean[6];
            for (int i = 0; i < 6; i++) {
                untinted[i] = noTint[from[i]];
            }
        }
        return new Cuboid(zMin, zMax, yMin, yMax, 1.0 - xMax, 1.0 - xMin, textures,
                new int[] {90, 270, 0, 0, 0, 0}, untinted, shape);
    }

    /** The same cuboid moved up so its top is the top of the block. */
    public Cuboid atTop() {
        return new Cuboid(xMin, xMax, 1.0 - (yMax - yMin), 1.0, zMin, zMax, sideTextures, sideRotations, noTint, shape);
    }

    /** This cuboid tipped over, textures carried along. */
    public Cuboid tipped(Tip tip) {
        int[] textures = null;
        if (sideTextures != null) {
            textures = new int[6];
            for (int i = 0; i < 6; i++) {
                textures[i] = sideTextures[tip.faceFrom[i]];
            }
        }
        boolean[] untinted = null;
        if (noTint != null) {
            untinted = new boolean[6];
            for (int i = 0; i < 6; i++) {
                untinted[i] = noTint[tip.faceFrom[i]];
            }
        }
        return tip == Tip.DOWN
                ? new Cuboid(yMin, yMax, 1.0 - xMax, 1.0 - xMin, zMin, zMax, textures, tip.faceTurn.clone(), untinted, shape)
                : new Cuboid(1.0 - yMax, 1.0 - yMin, xMin, xMax, zMin, zMax, textures, tip.faceTurn.clone(), untinted, shape);
    }
}
