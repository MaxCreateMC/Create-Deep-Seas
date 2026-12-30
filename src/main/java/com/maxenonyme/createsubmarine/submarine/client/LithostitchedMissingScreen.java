package com.maxenonyme.createsubmarine.submarine.client;

import com.maxenonyme.createsubmarine.CreateSubmarine;
import com.simibubi.create.foundation.gui.AllIcons;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.Util;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ScreenEvent;
import com.maxenonyme.createsubmarine.submarine.config.SubmarineConfig;

import java.util.List;
import com.maxenonyme.createsubmarine.submarine.config.SubmarineClientState;

public class LithostitchedMissingScreen extends Screen {
    private final Screen previousScreen;

    private List<FormattedCharSequence> messageLines = List.of();
    private int panelX, panelY, panelW, panelH;

    public LithostitchedMissingScreen(Screen previousScreen) {
        super(Component.translatable("create_submarine.lithostitched_missing.title"));
        this.previousScreen = previousScreen;
    }

    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (!(event.getNewScreen() instanceof TitleScreen menu)) {
            return;
        }
        if (!SubmarineConfig.COMMON_SPEC.isLoaded()) {
            return;
        }

        if (ModList.get().isLoaded("lithostitched")) {
            return;
        }

        if (SubmarineConfig.ENABLE_DEEPER_OCEANS.get()) {

            SubmarineConfig.ENABLE_DEEPER_OCEANS.set(false);
            SubmarineConfig.COMMON_SPEC.save();

            if (!SubmarineClientState.hasSeenLithostitchedScreen()) {
                event.setNewScreen(new LithostitchedMissingScreen(menu));
            }
        }
    }

    @Override
    protected void init() {
        panelW = Math.min(360, this.width - 40);
        messageLines = this.font.split(Component.translatable("create_submarine.lithostitched_missing.message"), panelW - 28);

        int titleBlock = 14 + 8;
        int bodyBlock = messageLines.size() * (this.font.lineHeight + 2);
        panelH = titleBlock + bodyBlock + 12;

        int buttonW = Math.min(170, (panelW - 8) / 2);
        int gap = 8;
        int blockH = panelH + 14 + 18;
        panelX = (this.width - panelW) / 2;
        panelY = Math.max(10, (this.height - blockH) / 2);

        int centerX = this.width / 2;
        int buttonsY = panelY + panelH + 14;

        addRenderableWidget(new BrassButton(centerX - gap / 2 - buttonW, buttonsY, buttonW,
                Component.translatable("create_submarine.lithostitched_missing.download"),
                () -> Util.getPlatform().openUri("https://modrinth.com/project/XaDC71GB"))
                .withIcon(AllIcons.I_CONFIG_OPEN));

        addRenderableWidget(new BrassButton(centerX + gap / 2, buttonsY, buttonW,
                Component.translatable("create_submarine.ui.button.later"), this::onClose)
                .withIcon(AllIcons.I_CONFIG_BACK));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        int centerX = this.width / 2;
        int ty = panelY + 14 + 8;
        for (FormattedCharSequence line : messageLines) {
            g.drawCenteredString(this.font, line, centerX, ty, BrassPanel.TEXT);
            ty += this.font.lineHeight + 2;
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        BrassPanel.dim(g, this.width, this.height);
        BrassPanel.render(g, panelX, panelY, panelW, panelH);
        BrassPanel.centeredPlaque(g, this.font, this.title, this.width / 2, panelY - 7);
    }

    @Override
    public void onClose() {
        SubmarineClientState.setLithostitchedScreenSeen(true);
        this.minecraft.setScreen(previousScreen);
    }
}
