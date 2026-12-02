package com.maxenonyme.highseas.harpoon;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

public class HarpoonLauncherItem extends BlockItem {

    private static final int CREATE_YELLOW = 0xEBC255;
    private static final String KEY = "item.create_high_seas.harpoon_launcher.tooltip.";

    public HarpoonLauncherItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (Screen.hasShiftDown()) {
            tooltip.add(Component.empty());
            addLines(tooltip, KEY + "summary", CREATE_YELLOW);
            for (int i = 1; i <= 3; i++) {
                tooltip.add(Component.empty());
                addLines(tooltip, KEY + "condition" + i, ChatFormatting.GRAY.getColor());
                addLines(tooltip, KEY + "behaviour" + i, CREATE_YELLOW);
            }
        } else {
            tooltip.add(Component.translatable("create_submarine.tooltip.holdForInfo",
                    Component.translatable("create_submarine.tooltip.keyShift").withStyle(ChatFormatting.GRAY))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }

        super.appendHoverText(stack, context, tooltip, flag);
    }

    private static void addLines(List<Component> tooltip, String key, int color) {
        for (String line : Component.translatable(key).getString().split("\n"))
            tooltip.add(Component.literal(line).withStyle(style -> style.withColor(color)));
    }
}
