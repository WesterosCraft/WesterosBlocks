package com.westerosblocks.item;

import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.Tooltip;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

/** The item of a block: shows the definition's tooltip lines and how many looks a block cycles through. */
public class WbBlockItem extends BlockItem {
    private final BlockDefinition definition;

    public WbBlockItem(Block block, BlockDefinition definition, Item.Properties properties) {
        super(block, properties);
        this.definition = definition;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        for (int i = 0; i < definition.tooltips().size(); i++) {
            Tooltip tooltip = definition.tooltips().get(i);
            ChatFormatting format = tooltip.format() == null ? null : ChatFormatting.getByName(tooltip.format());
            lines.accept(Component.translatable("tooltip.westerosblocks." + definition.name() + "." + i)
                    .withStyle(format != null ? format : ChatFormatting.GRAY));
        }
        if (definition.options().toggleOnUse()) {
            lines.accept(Component.literal(definition.states().size() + " cyclable variants")
                    .withStyle(ChatFormatting.GOLD));
        }
    }
}
