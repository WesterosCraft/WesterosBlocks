package com.westerosblocks.data;

import com.google.gson.annotations.SerializedName;

/**
 * An axis-aligned box in block coordinates (0..1), as used by {@code boundingBox} and {@code collisionBoxes}.
 */
public class BoundingBox {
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

    public BoundingBox() {}

    public BoundingBox(double xMin, double yMin, double zMin, double xMax, double yMax, double zMax) {
        this.xMin = xMin; this.yMin = yMin; this.zMin = zMin;
        this.xMax = xMax; this.yMax = yMax; this.zMax = zMax;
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
}
