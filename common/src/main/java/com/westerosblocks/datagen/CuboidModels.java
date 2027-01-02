package com.westerosblocks.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.Box;
import com.westerosblocks.definition.Cuboid;

import java.util.List;

/**
 * Writes the model of a block built from boxes: one element per cuboid, with the texture
 * cut to the part of the face the box covers, and two crossed planes for a {@code crossed}
 * cuboid. Textures are named {@code txt0}, {@code txt1}, ... in the order the set lists them.
 */
public final class CuboidModels {
    private static final String[] FACES = {"down", "up", "north", "south", "west", "east"};
    private static final int[] FACE_ORDER = {0, 1, 2, 3, 4, 5};

    private CuboidModels() {
    }

    /** True when the block names boxes of its own, so it is not a plain cube. */
    public static boolean hasCuboids(BlockDefinition block) {
        return (block.cuboids() != null && !block.cuboids().isEmpty()) || block.boundingBox() != null;
    }

    /**
     * @param cuboids  the boxes to draw; when empty the block's bounding box is drawn
     * @param rotation degrees to turn every element around the block's centre, or null
     */
    public static void write(Assets assets, String id, BlockDefinition block, List<String> textures,
                             List<Cuboid> cuboids, Float rotation) {
        JsonObject json = new JsonObject();
        json.addProperty("parent", "block/block");
        JsonObject map = new JsonObject();
        map.addProperty("particle", Assets.textureId(textures.getFirst()));
        for (int i = 0; i < Math.max(6, textures.size()); i++) {
            map.addProperty("txt" + i, Assets.textureId(Assets.texture(textures, i)));
        }
        json.add("textures", map);

        boolean tinted = block.tinted();
        JsonArray elements = new JsonArray();
        if (cuboids != null && !cuboids.isEmpty()) {
            for (Cuboid cuboid : cuboids) {
                if ("crossed".equals(cuboid.shape())) {
                    json.addProperty("ambientocclusion", false);
                    elements.add(turned(crossed(cuboid, true, tinted), rotation));
                    elements.add(turned(crossed(cuboid, false, tinted), rotation));
                } else {
                    elements.add(turned(box(cuboid, tinted), rotation));
                }
            }
        } else if (block.boundingBox() != null) {
            elements.add(turned(box(Cuboid.of(block.boundingBox()), tinted), rotation));
        }
        json.add("elements", elements);
        assets.model(id, json);
    }

    private static JsonObject turned(JsonObject element, Float angle) {
        if (angle != null) {
            JsonObject rotation = new JsonObject();
            rotation.add("origin", array(8.0, 8.0, 8.0));
            rotation.addProperty("axis", "y");
            rotation.addProperty("angle", angle);
            rotation.addProperty("rescale", false);
            element.add("rotation", rotation);
        }
        return element;
    }

    private static JsonObject box(Cuboid c, boolean tinted) {
        JsonObject element = new JsonObject();
        element.add("from", array(px(c.xMin()), px(c.yMin()), px(c.zMin())));
        element.add("to", array(px(c.xMax()), px(c.yMax()), px(c.zMax())));
        int[] texture = c.sideTextures() != null ? c.sideTextures() : FACE_ORDER;
        int[] turn = c.sideRotations() != null ? c.sideRotations() : new int[6];
        JsonObject faces = new JsonObject();
        for (int i = 0; i < 6; i++) {
            JsonObject face = new JsonObject();
            Number[] uv = uv(FACES[i], c);
            if (turn[i] == 90 || turn[i] == 270) {
                uv = new Number[] {uv[1], uv[0], uv[3], uv[2]};
            }
            face.add("uv", array(uv));
            face.addProperty("texture", "#txt" + texture[i]);
            if (turn[i] != 0) {
                face.addProperty("rotation", turn[i]);
            }
            if (tinted && !(c.noTint() != null && c.noTint()[i])) {
                face.addProperty("tintindex", 0);
            }
            if (touchesSide(FACES[i], c)) {
                face.addProperty("cullface", FACES[i]);
            }
            faces.add(FACES[i], face);
        }
        element.add("faces", faces);
        return element;
    }

    /** One of the two planes of a crossed shape: the first runs west to east, the second north to south. */
    private static JsonObject crossed(Cuboid c, boolean first, boolean tinted) {
        JsonObject element = new JsonObject();
        if (first) {
            element.add("from", array(px(c.xMin()), px(c.yMin()), 8.0));
            element.add("to", array(px(c.xMax()), px(c.yMax()), 8.0));
        } else {
            element.add("from", array(8.0, px(c.yMin()), px(c.zMin())));
            element.add("to", array(8.0, px(c.yMax()), px(c.zMax())));
        }
        element.addProperty("shade", false);
        JsonObject faces = new JsonObject();
        for (String name : first ? new String[] {"north", "south"} : new String[] {"east", "west"}) {
            JsonObject face = new JsonObject();
            face.add("uv", array(0.0, 0.0, 16.0, 16.0));
            face.addProperty("texture", "#txt0");
            if (tinted) {
                face.addProperty("tintindex", 0);
            }
            faces.add(name, face);
        }
        element.add("faces", faces);
        return element;
    }

    private static Number[] uv(String face, Cuboid c) {
        float x0 = px(c.xMin()), x1 = px(c.xMax()), y0 = px(c.yMin()), y1 = px(c.yMax());
        float z0 = px(c.zMin()), z1 = px(c.zMax());
        return switch (face) {
            case "down" -> new Number[] {x0, 16 - z1, x1, 16 - z0};
            case "up" -> new Number[] {x0, z0, x1, z1};
            case "north" -> new Number[] {16 - x1, 16 - y1, 16 - x0, 16 - y0};
            case "south" -> new Number[] {x0, 16 - y1, x1, 16 - y0};
            case "west" -> new Number[] {z0, 16 - y1, z1, 16 - y0};
            default -> new Number[] {16 - z1, 16 - y1, 16 - z0, 16 - y0};
        };
    }

    private static boolean touchesSide(String face, Cuboid c) {
        return switch (face) {
            case "down" -> c.yMin() <= 0;
            case "up" -> c.yMax() >= 1;
            case "north" -> c.zMin() <= 0;
            case "south" -> c.zMax() >= 1;
            case "west" -> c.xMin() <= 0;
            default -> c.xMax() >= 1;
        };
    }

    /** Block units to model units (sixteenths), kept inside what a model may hold. */
    private static float px(double value) {
        float f = (float) (16.0 * value);
        return Math.max(-16f, Math.min(32f, f));
    }

    private static JsonArray array(Number... values) {
        JsonArray array = new JsonArray();
        for (Number value : values) {
            array.add(value);
        }
        return array;
    }
}
