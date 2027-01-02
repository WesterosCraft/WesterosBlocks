package com.westerosblocks.definition;

/**
 * Some block types register a second block next to the one the definition names: a torch
 * or fan has a wall-mounted partner, a bunting a ceiling one. The partner's name follows
 * from the first block's name and is part of the world contract.
 */
public final class Companions {
    private Companions() {
    }

    /** The partner block's name, or null when the type has no partner. */
    public static String of(String type, String blockName) {
        return switch (type) {
            case "torch", "fan" -> "wall_" + blockName;
            case "bunting" -> blockName + "_ceiling";
            default -> null;
        };
    }
}
