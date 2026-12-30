package com.maxenonyme.createsubmarine.submarine.client;

import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.gui.AllIcons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public class BrassButton extends AbstractButton {
    private final Runnable action;
    private AllIcons icon;
    private boolean lamp;
    private boolean lit;
    private int color = 0xFFFFFFFF;

    public BrassButton(int x, int y, int width, Component message, Runnable action) {
        super(x, y, width, 18, message);
        this.action = action;
    }

    public BrassButton withIcon(AllIcons icon) {
        this.icon = icon;
        return this;
    }

    public BrassButton withLamp(boolean lit) {
        this.lamp = true;
        this.lit = lit;
        return this;
    }

    public BrassButton withColor(int color) {
        this.color = color;
        return this;
    }

    public void setLit(boolean lit) {
        this.lit = lit;
    }

    public boolean isLit() {
        return lit;
    }

    @Override
    public void onPress() {
        action.run();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        AllGuiTextures face = AllGuiTextures.BUTTON;
        if (!active)
            face = AllGuiTextures.BUTTON_DISABLED;
        else if (lamp && lit)
            face = AllGuiTextures.BUTTON_DOWN;
        else if (isHoveredOrFocused())
            face = AllGuiTextures.BUTTON_HOVER;

        int u = face.getStartX();
        int v = face.getStartY();
        graphics.blit(face.location, getX(), getY(), u, v, 3, 18);
        graphics.blit(face.location, getX() + 3, getY(), width - 6, 18, u + 3, v, 12, 18, 256, 256);
        graphics.blit(face.location, getX() + width - 3, getY(), u + 15, v, 3, 18);

        int textLeft = getX() + 4;
        if (icon != null) {
            icon.render(graphics, getX() + 1, getY() + 1);
            textLeft += 15;
        }

        if (lamp) {
            AllGuiTextures indicator = lit ? AllGuiTextures.INDICATOR_GREEN : AllGuiTextures.INDICATOR;
            indicator.render(graphics, getX() + 3, getY() + 6);
            textLeft += 19;
        }

        int textColor = active ? color : 0xFF888888;
        renderScrollingString(graphics, Minecraft.getInstance().font, getMessage(), textLeft, getY(),
                getX() + width - 4, getY() + height, textColor);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
