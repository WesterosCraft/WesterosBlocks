package com.westerosblocks.datagen;

import com.google.gson.JsonObject;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.Companions;
import com.westerosblocks.definition.Definitions;

import java.util.Map;
import java.util.TreeMap;

/**
 * Writes the English names: every block's {@code label}, its tooltip lines, and the few
 * names that do not come from a definition. Keys are sorted.
 */
public final class LangGenerator {
    private LangGenerator() {
    }

    public static void generate(Definitions definitions, Output output) {
        Map<String, String> names = new TreeMap<>();
        for (BlockDefinition block : definitions.all()) {
            if (TagGenerator.TEST_TAB.equals(block.creativeTab())) {
                continue;
            }
            if (block.label() != null && !block.label().isEmpty()) {
                names.put("block.westerosblocks." + block.name(), block.label());
                String companion = Companions.of(block.type(), block.name());
                if (companion != null) {
                    names.put("block.westerosblocks." + companion, block.label());
                }
            }
            for (int i = 0; i < block.tooltips().size(); i++) {
                names.put("tooltip.westerosblocks." + block.name() + "." + i, block.tooltips().get(i).text());
            }
        }
        names.put("container.westerosblocks.furnace", "Furnace");
        names.put("entity.westerosblocks.rope_entity", "Rope");
        names.put("tag.item.westerosblocks.c.shield", "shield");
        names.put("item.westerosblocks.longclaw", "Longclaw");
        names.put("item.westerosblocks.valyrian_steel_ingot", "Valyrian Steel Ingot");
        names.put("item.westerosblocks.tully_heater_shield", "Tully Heater Shield");
        names.put("item.westerosblocks.hedge_knight_heater_shield", "Hedge Knight Heater Shield");
        names.put("item.westerosblocks.laughing_tree_heater_shield", "Laughing Tree Heater Shield");
        names.put("item.westerosblocks.targaryen_heater_shield", "Targaryen Heater Shield");
        names.put("item.westerosblocks.bracken_heater_shield", "Bracken Heater Shield");
        names.put("item.westerosblocks.greyjoy_round_shield", "Greyjoy Round Shield");
        names.put("item.westerosblocks.blackfyre_heater_shield", "Blackfyre Heater Shield");
        names.put("item.westerosblocks.blackwood_heater_shield", "Blackwood Heater Shield");
        names.put("item.westerosblocks.rope", "Rope");
        names.put("item_obliterator.disabled_item", "Disabled Item");

        JsonObject json = new JsonObject();
        names.forEach(json::addProperty);
        output.put("assets/" + Assets.NAMESPACE + "/lang/en_us.json", json);
    }
}
