package com.westerosblocks.item;

import com.westerosblocks.WesterosBlocks;
import com.westerosblocks.platform.Platform;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.BlocksAttacks;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** The mod's items that are not blocks. Their names are part of the world contract. */
public final class ModItems {
    private ModItems() {
    }

    /** What repairs Valyrian steel: the item tag {@code westerosblocks:valyrian_steel_tool_materials}. */
    public static final TagKey<Item> VALYRIAN_STEEL_REPAIR =
            TagKey.create(Registries.ITEM, WesterosBlocks.id("valyrian_steel_tool_materials"));
    public static final ToolMaterial VALYRIAN_STEEL = new ToolMaterial(
            TagKey.create(Registries.BLOCK, WesterosBlocks.id("needs_valyrian_steel_tool")),
            2500, 12.0F, 5.0F, 20, VALYRIAN_STEEL_REPAIR);

    /** The shields, in the order the Combat tab shows them. */
    public static final List<String> SHIELD_NAMES = List.of("targaryen_heater_shield", "greyjoy_round_shield",
            "blackfyre_heater_shield", "blackwood_heater_shield", "bracken_heater_shield", "tully_heater_shield",
            "hedge_knight_heater_shield", "laughing_tree_heater_shield");

    public static Supplier<Item> VALYRIAN_STEEL_INGOT;
    public static Supplier<Item> LONGCLAW;
    public static Supplier<Item> ROPE;
    public static final List<Supplier<Item>> SHIELDS = new ArrayList<>();

    public static void register() {
        Platform platform = Platform.INSTANCE;
        VALYRIAN_STEEL_INGOT = platform.registerItem("valyrian_steel_ingot", Item::new, new Item.Properties());
        // Sword and shield settings look things up in the game's registries, so they are made
        // when the item is, which on NeoForge is later than this call.
        LONGCLAW = platform.registerItem("longclaw",
                properties -> new Item(properties.sword(VALYRIAN_STEEL, 8.0F, -2.8F).durability(3000)),
                new Item.Properties());
        for (String name : SHIELD_NAMES) {
            SHIELDS.add(platform.registerItem(name, properties -> new Item(shield(properties)),
                    new Item.Properties()));
        }
        ROPE = platform.registerItem("rope", RopeItem::new, new Item.Properties());

        platform.addToCreativeTab(vanillaTab("combat"), () -> {
            List<Item> items = new ArrayList<>();
            items.add(LONGCLAW.get());
            SHIELDS.forEach(shield -> items.add(shield.get()));
            return items;
        });
        platform.addToCreativeTab(vanillaTab("functional_blocks"), () -> List.of(ROPE.get()));
        platform.addToCreativeTab(vanillaTab("ingredients"), () -> List.of(VALYRIAN_STEEL_INGOT.get()));
    }

    /** One of the game's own creative tabs, by its name. The game keeps its own keys to itself. */
    private static ResourceKey<CreativeModeTab> vanillaTab(String name) {
        return ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace(name));
    }

    /** A shield that blocks as the game's own shield does, lasts 2,800 uses and is mended with Valyrian steel. */
    private static Item.Properties shield(Item.Properties properties) {
        return properties
                .durability(2800)
                .repairable(VALYRIAN_STEEL_REPAIR)
                .equippableUnswappable(EquipmentSlot.OFFHAND)
                .delayedComponent(DataComponents.BLOCKS_ATTACKS, registries -> new BlocksAttacks(0.25F, 1.0F,
                        List.of(new BlocksAttacks.DamageReduction(90.0F, Optional.empty(), 0.0F, 1.0F)),
                        new BlocksAttacks.ItemDamageFunction(3.0F, 1.0F, 1.0F),
                        Optional.of(registries.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
                        Optional.of(SoundEvents.SHIELD_BLOCK),
                        Optional.of(SoundEvents.SHIELD_BREAK)))
                .component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK);
    }
}
