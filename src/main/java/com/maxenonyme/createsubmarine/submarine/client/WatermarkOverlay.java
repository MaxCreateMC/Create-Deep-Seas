package com.maxenonyme.createsubmarine.submarine.client;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLEnvironment;

public class WatermarkOverlay {

    public static final boolean ALWAYS_SHOWN = false;

    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, ResourceLocation.fromNamespaceAndPath("create_submarine", "watermark"), (guiGraphics, partialTick) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options.hideGui || FMLEnvironment.production && !ALWAYS_SHOWN)
                return;

            String text = "[Create Deep Seas: Extended Look]";
            int x = 10;
            int y = guiGraphics.guiHeight() - 25;

            guiGraphics.drawString(mc.font, text, x, y, 0xAAFFFFFF, true);
            String build = "Test Build";
            int centered = x + (mc.font.width(text) - mc.font.width(build)) / 2;
            guiGraphics.drawString(mc.font, build, centered, y + 10, 0xFFFF1A1A, true);
        });
    }
}
