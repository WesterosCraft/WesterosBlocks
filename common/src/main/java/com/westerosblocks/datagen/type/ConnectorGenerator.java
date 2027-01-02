package com.westerosblocks.datagen.type;

import com.westerosblocks.datagen.Assets;
import com.westerosblocks.datagen.Assets.Part;
import com.westerosblocks.datagen.Assets.Variant;
import com.westerosblocks.datagen.BlockGenerator;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.StateDefinition;
import com.westerosblocks.definition.TextureSet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Block types {@code wall} and {@code fence}: a post and one arm per side, put together by a
 * multipart blockstate. A wall also has a tall arm, a short size and a hedge look. The item
 * has a model of its own (a post with two arms).
 */
public final class ConnectorGenerator implements BlockGenerator {
    private static final Map<String, Integer> SIDE_TURN = sideTurns();

    private final boolean wall;

    public ConnectorGenerator(boolean wall) {
        this.wall = wall;
    }

    /** The models of one texture set. {@code tall} is null for a fence. */
    private record Models(String post, String side, String tall, int weight) {
    }

    /** Face textures, and overlay face textures when the model has an overlay. */
    private record Faces(List<String> textures, List<String> overlay) {
    }

    @Override
    public void generate(BlockDefinition block, Assets assets) {
        boolean tinted = block.tinted();
        List<Part> parts = new ArrayList<>();
        Faces itemFaces = null;
        boolean itemOverlay;

        if (block.states().size() > 1) {
            for (StateDefinition state : block.states()) {
                List<TextureSet> sets = state.randomTextures() == null ? List.of() : state.randomTextures();
                if (sets.isEmpty()) {
                    continue;
                }
                boolean overlay = state.hasOverlayTextures();
                List<Models> models = new ArrayList<>();
                for (int i = 0; i < sets.size(); i++) {
                    Faces faces = new Faces(fill(sets.get(i).textures()), overlay ? fill(state.overlayTextures()) : null);
                    models.add(models(assets, block, tinted, overlay, faces, state.id() + "/", "_v" + (i + 1),
                            weight(sets.get(i))));
                    if (itemFaces == null) {
                        // A wall's item shows its side texture on every face and never an overlay.
                        itemFaces = wall
                                ? new Faces(fill(List.of(faces.textures().get(2))), null)
                                : faces;
                    }
                }
                addParts(parts, models, state.id());
            }
            itemOverlay = block.states().getFirst().hasOverlayTextures();
        } else {
            boolean overlay = block.hasOverlayTextures();
            itemOverlay = overlay;
            List<Models> models = new ArrayList<>();
            if (block.randomTextures() != null && !block.randomTextures().isEmpty()) {
                List<TextureSet> sets = block.randomTextures();
                for (int i = 0; i < sets.size(); i++) {
                    List<String> textures = sets.get(i).textures();
                    Faces faces;
                    if (textures == null || textures.isEmpty()) {
                        faces = new Faces(fill(List.of("missingno")), null);
                    } else {
                        // The overlay list must cover every texture of the set to be used.
                        boolean covered = overlay && block.overlayTextures().size() >= textures.size();
                        faces = new Faces(fill(textures),
                                covered ? fill(block.overlayTextures().subList(0, textures.size())) : null);
                    }
                    models.add(models(assets, block, tinted, overlay, faces, "", "_v" + (i + 1), weight(sets.get(i))));
                    if (itemFaces == null) {
                        itemFaces = faces;
                    }
                }
            } else {
                boolean named = block.textures() != null && !block.textures().isEmpty();
                Faces faces = named
                        ? new Faces(fill(block.textures()), overlay ? fill(block.overlayTextures()) : null)
                        : new Faces(fill(List.of("missingno")), null);
                models.add(models(assets, block, tinted, overlay, faces, "", "", 1));
                itemFaces = faces;
            }
            addParts(parts, models, null);
        }
        if (itemFaces == null) {
            throw new IllegalStateException("Block '" + block.name() + "' has no textures");
        }

        assets.multipart(block, parts);
        String inventory = wall
                ? (hedge(block) ? "hedge_wall_inventory" : "wall_inventory")
                : "fence_inventory";
        boolean inventoryOverlay = !wall && itemOverlay;
        model(assets, Assets.itemModelId(block), inventory, tinted || (wall && hedge(block)), inventoryOverlay, itemFaces);
        assets.blockItem(block, Assets.itemModelId(block));
    }

    private Models models(Assets assets, BlockDefinition block, boolean tinted, boolean overlay, Faces faces,
                          String prefix, String suffix, int weight) {
        String post = Assets.modelId(block, prefix + "post" + suffix);
        String side = Assets.modelId(block, prefix + "side" + suffix);
        if (!wall) {
            model(assets, post, "fence_post", tinted, overlay, faces);
            model(assets, side, "fence_side", tinted, overlay, faces);
            return new Models(post, side, null, weight);
        }
        String tall = Assets.modelId(block, prefix + "side_tall" + suffix);
        if (hedge(block)) {
            model(assets, post, "template_hedge_wall_post", true, false, faces);
            model(assets, side, "template_hedge_wall_side", true, false, faces);
            model(assets, tall, "template_hedge_wall_side_tall", true, false, faces);
        } else {
            boolean shortWall = "short".equals(block.options().wallSize());
            model(assets, post, "template_wall_post", tinted, overlay, faces);
            model(assets, side, shortWall ? "template_wall_side_2" : "template_wall_side", tinted, overlay, faces);
            model(assets, tall, "template_wall_side_tall", tinted, overlay, faces);
        }
        return new Models(post, side, tall, weight);
    }

    private static void model(Assets assets, String id, String shape, boolean tinted, boolean overlay, Faces faces) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("bottom", Assets.textureId(faces.textures().get(0)));
        map.put("top", Assets.textureId(faces.textures().get(1)));
        map.put("side", Assets.textureId(faces.textures().get(2)));
        map.put("particle", map.get("side"));
        if (overlay) {
            if (faces.overlay() == null) {
                throw new IllegalStateException("Model " + id + " has an overlay but no overlay textures");
            }
            map.put("bottom_ov", Assets.textureId(faces.overlay().get(0)));
            map.put("top_ov", Assets.textureId(faces.overlay().get(1)));
            map.put("side_ov", Assets.textureId(faces.overlay().get(2)));
        }
        String parent = Assets.NAMESPACE + ":block/" + (tinted ? "tinted/" : "untinted/") + shape
                + (overlay ? "_overlay" : "");
        assets.model(id, parent, map);
    }

    private void addParts(List<Part> parts, List<Models> models, String state) {
        Map<String, String> post = new LinkedHashMap<>();
        if (wall) {
            post.put("up", "true");
        }
        if (state != null) {
            post.put("state", state);
        }
        parts.add(new Part(post, variants(models, 0, false, false)));
        for (Map.Entry<String, Integer> side : SIDE_TURN.entrySet()) {
            if (wall) {
                parts.add(new Part(when(side.getKey(), "low", state), variants(models, side.getValue(), true, false)));
                parts.add(new Part(when(side.getKey(), "tall", state), variants(models, side.getValue(), true, true)));
            } else {
                parts.add(new Part(when(side.getKey(), "true", state), variants(models, side.getValue(), true, false)));
            }
        }
    }

    private static Map<String, String> when(String property, String value, String state) {
        Map<String, String> when = new LinkedHashMap<>();
        when.put(property, value);
        if (state != null) {
            when.put("state", state);
        }
        return when;
    }

    private static List<Variant> variants(List<Models> models, int y, boolean arm, boolean tall) {
        List<Variant> out = new ArrayList<>();
        for (Models set : models) {
            int weight = models.size() > 1 ? Math.max(set.weight(), 1) : 1;
            String model = !arm ? set.post() : tall ? set.tall() : set.side();
            out.add(new Variant(model, 0, y, arm, weight));
        }
        return out;
    }

    private static boolean hedge(BlockDefinition block) {
        return "hedge".equals(block.options().wallModel());
    }

    private static int weight(TextureSet set) {
        return set.weight() != null ? set.weight() : 1;
    }

    /** Bottom, top and side; a shorter list repeats its last entry. */
    private static List<String> fill(List<String> textures) {
        return List.of(Assets.texture(textures, 0), Assets.texture(textures, 1), Assets.texture(textures, 2));
    }

    private static Map<String, Integer> sideTurns() {
        Map<String, Integer> turns = new LinkedHashMap<>();
        turns.put("north", 0);
        turns.put("east", 90);
        turns.put("south", 180);
        turns.put("west", 270);
        return turns;
    }
}
