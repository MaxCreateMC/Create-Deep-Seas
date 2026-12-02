package com.maxenonyme.createsubmarine.submarine.block;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

public class HeadlightItem extends BlockItem {

    private static final String KEY = "item.create_submarine.headlight.tooltip.";

    public HeadlightItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (Screen.hasShiftDown()) {
            tooltip.add(Component.empty());
            BallastTankItem.addTranslatableLines(tooltip, KEY + "summary", 0xEBC255);
            tooltip.add(Component.empty());
            BallastTankItem.addTranslatableLines(tooltip, KEY + "condition1", ChatFormatting.GRAY.getColor());
            BallastTankItem.addTranslatableLines(tooltip, KEY + "behaviour1", 0xEBC255);
            BallastTankItem.addTranslatableLines(tooltip, KEY + "condition2", ChatFormatting.GRAY.getColor());
            BallastTankItem.addTranslatableLines(tooltip, KEY + "behaviour2", 0xEBC255);
        } else {
            tooltip.add(Component.translatable("create_submarine.tooltip.holdForInfo",
                    Component.translatable("create_submarine.tooltip.keyShift").withStyle(ChatFormatting.GRAY))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }

        super.appendHoverText(stack, context, tooltip, flag);
    }
}
