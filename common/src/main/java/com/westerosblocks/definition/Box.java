package com.westerosblocks.definition;

/** An axis-aligned box in block units, where 0 to 1 spans one block. */
public record Box(double xMin, double xMax, double yMin, double yMax, double zMin, double zMax) {
}
