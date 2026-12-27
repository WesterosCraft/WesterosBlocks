package com.westerosblocks.data;

import com.google.gson.annotations.SerializedName;

/**
 * One cuboid of a block's {@code cuboids} list: a box plus per-face textures, rotations and tint flags.
 */
public class CuboidElement {
    @SerializedName("xMin")
    double xMin;

    @SerializedName("xMax")
    double xMax;

    @SerializedName("yMin")
    double yMin;

    @SerializedName("yMax")
    double yMax;

    @SerializedName("zMin")
    double zMin;

    @SerializedName("zMax")
    double zMax;

    @SerializedName("sideTextures")
    int[] sideTextures;

    @SerializedName("sideRotations")
    private int[] sideRotations;

    @SerializedName("noTint")
    private boolean[] noTint;

    @SerializedName("shape")
    private String shape;

    /**
     * Rotation operations for cuboid elements.
     * Each enum carries face index remapping (txtidx) and UV rotation (txtrot) arrays.
     * Face order: 0=bottom(down), 1=top(up), 2=north, 3=south, 4=west, 5=east
     */
    public enum CuboidRotation {
        ROTY90(new int[]{0,1,4,5,3,2}, new int[]{270,90,0,0,0,0}),
        ROTY180(new int[]{0,1,3,2,5,4}, new int[]{180,180,0,0,0,0}),
        ROTY270(new int[]{0,1,5,4,2,3}, new int[]{90,270,0,0,0,0}),
        ROTZ90(new int[]{5,4,2,3,0,1}, new int[]{270,90,270,90,90,90}),
        ROTZ270(new int[]{4,5,2,3,1,0}, new int[]{90,270,90,270,270,270});

        final int[] txtidx;
        final int[] txtrot;

        CuboidRotation(int[] txtidx, int[] txtrot) {
            this.txtidx = txtidx;
            this.txtrot = txtrot;
        }
    }

    /**
     * Creates a new CuboidElement rotated by the given rotation.
     * Transforms coordinates and remaps sideTextures, sideRotations, and noTint arrays.
     *
     * @param rot The rotation to apply
     * @return A new CuboidElement with rotated coordinates and remapped textures
     */
    public CuboidElement rotateCuboid(CuboidRotation rot) {
        CuboidElement result = new CuboidElement();

        // Rotate coordinates
        switch (rot) {
            case ROTY90:
                result.xMin = 1.0 - this.zMax;
                result.xMax = 1.0 - this.zMin;
                result.yMin = this.yMin;
                result.yMax = this.yMax;
                result.zMin = this.xMin;
                result.zMax = this.xMax;
                break;
            case ROTY180:
                result.xMin = 1.0 - this.xMax;
                result.xMax = 1.0 - this.xMin;
                result.yMin = this.yMin;
                result.yMax = this.yMax;
                result.zMin = 1.0 - this.zMax;
                result.zMax = 1.0 - this.zMin;
                break;
            case ROTY270:
                result.xMin = this.zMin;
                result.xMax = this.zMax;
                result.yMin = this.yMin;
                result.yMax = this.yMax;
                result.zMin = 1.0 - this.xMax;
                result.zMax = 1.0 - this.xMin;
                break;
            case ROTZ90:
                result.xMin = this.yMin;
                result.xMax = this.yMax;
                result.yMin = 1.0 - this.xMax;
                result.yMax = 1.0 - this.xMin;
                result.zMin = this.zMin;
                result.zMax = this.zMax;
                break;
            case ROTZ270:
                result.xMin = 1.0 - this.yMax;
                result.xMax = 1.0 - this.yMin;
                result.yMin = this.xMin;
                result.yMax = this.xMax;
                result.zMin = this.zMin;
                result.zMax = this.zMax;
                break;
        }

        // Remap sideTextures via txtidx
        if (this.sideTextures != null) {
            result.sideTextures = new int[6];
            for (int i = 0; i < 6; i++) {
                result.sideTextures[i] = this.sideTextures[rot.txtidx[i]];
            }
        }

        // Replace sideRotations with txtrot
        result.sideRotations = rot.txtrot.clone();

        // Remap noTint via txtidx
        if (this.noTint != null) {
            result.noTint = new boolean[6];
            for (int i = 0; i < 6; i++) {
                result.noTint[i] = this.noTint[rot.txtidx[i]];
            }
        }

        // Copy shape unchanged
        result.shape = this.shape;

        return result;
    }

    /** The same cuboid moved up so its top sits at the top of the block, like {@code Box.atTop}. */
    public CuboidElement atTop() {
        CuboidElement result = new CuboidElement();
        result.xMin = xMin;
        result.xMax = xMax;
        result.yMin = 1.0 - (yMax - yMin);
        result.yMax = 1.0;
        result.zMin = zMin;
        result.zMax = zMax;
        result.sideTextures = sideTextures;
        result.sideRotations = sideRotations;
        result.noTint = noTint;
        result.shape = shape;
        return result;
    }

    public double getXMin() {
        return xMin;
    }

    public double getXMax() {
        return xMax;
    }

    public double getYMin() {
        return yMin;
    }

    public double getYMax() {
        return yMax;
    }

    public double getZMin() {
        return zMin;
    }

    public double getZMax() {
        return zMax;
    }

    public int[] getSideTextures() {
        return sideTextures;
    }

    public int[] getSideRotations() {
        return sideRotations;
    }

    public boolean[] getNoTint() {
        return noTint;
    }

    public String getShape() {
        return shape;
    }
}
