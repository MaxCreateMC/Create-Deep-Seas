package com.maxenonyme.createsubmarine.submarine.client;

import com.simibubi.create.foundation.gui.AllGuiTextures;
import net.createmod.catnip.gui.UIRenderHelper;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class BrassPanel {
    public static final int TEXT = 0xFFDDDDDD;
    public static final int INK = 0xFF442000;
    public static final int GOLD = 0xFFFBDC7D;
    private static final int WOOD = 0xF02A1D14;

    public static void dim(GuiGraphics graphics, int width, int height) {
        graphics.fill(0, 0, width, height, 0x50101010);
    }

    public static void render(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, WOOD);
        frame(graphics, x, y, w, h);
    }

    public static void inset(GuiGraphics graphics, int x, int y, int w, int h) {
        UIRenderHelper.drawStretched(graphics, x + 2, y + 2, w - 4, h - 4, 0, AllGuiTextures.VALUE_SETTINGS_BAR_BG);
        frame(graphics, x, y, w, h);
    }

    public static void frame(GuiGraphics graphics, int x, int y, int w, int h) {
        AllGuiTextures.BRASS_FRAME_TL.render(graphics, x, y);
        AllGuiTextures.BRASS_FRAME_TR.render(graphics, x + w - 4, y);
        AllGuiTextures.BRASS_FRAME_BL.render(graphics, x, y + h - 4);
        AllGuiTextures.BRASS_FRAME_BR.render(graphics, x + w - 4, y + h - 4);

        if (h > 8) {
            UIRenderHelper.drawStretched(graphics, x, y + 4, 3, h - 8, 0, AllGuiTextures.BRASS_FRAME_LEFT);
            UIRenderHelper.drawStretched(graphics, x + w - 3, y + 4, 3, h - 8, 0, AllGuiTextures.BRASS_FRAME_RIGHT);
        }

        for (int done = 0; done < w - 8; done += 248) {
            int piece = Math.min(248, w - 8 - done);
            UIRenderHelper.drawCropped(graphics, x + 4 + done, y, piece, 3, 0, AllGuiTextures.BRASS_FRAME_TOP);
            UIRenderHelper.drawCropped(graphics, x + 4 + done, y + h - 3, piece, 3, 0,
                    AllGuiTextures.BRASS_FRAME_BOTTOM);
        }
    }

    public static int plaque(GuiGraphics graphics, Font font, Component text, int x, int y) {
        int width = (font.width(text) / 2) * 2 + 3;
        AllGuiTextures.VALUE_SETTINGS_CURSOR_LEFT.render(graphics, x - 3, y);

        for (int done = 0; done < width; done += 56)
            UIRenderHelper.drawCropped(graphics, x + done, y, Math.min(56, width - done), 14, 0,
                    AllGuiTextures.VALUE_SETTINGS_CURSOR);

        AllGuiTextures.VALUE_SETTINGS_CURSOR_RIGHT.render(graphics, x + width, y);
        graphics.drawString(font, text, x + 2, y + 3, INK, false);
        return width;
    }

    public static void centeredPlaque(GuiGraphics graphics, Font font, Component text, int centerX, int y) {
        plaque(graphics, font, text, centerX - ((font.width(text) / 2) * 2 + 3) / 2, y);
    }
}
