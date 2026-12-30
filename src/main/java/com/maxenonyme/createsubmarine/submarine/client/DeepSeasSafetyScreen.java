package com.maxenonyme.createsubmarine.submarine.client;

import com.maxenonyme.createsubmarine.submarine.config.SubmarineClientState;
import com.maxenonyme.createsubmarine.submarine.config.SubmarineConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.fml.ModList;
import com.maxenonyme.createsubmarine.CreateSubmarine;
import com.simibubi.create.foundation.gui.AllIcons;

import java.util.List;

public class DeepSeasSafetyScreen extends Screen {
    private static final int SIGN_YELLOW = 0xFFFFC61A;
    private static final int SIGN_BLACK = 0xFF111111;
    private static final int SIGN_H = 34;

    private final Screen titleScreen;

    private List<FormattedCharSequence> messageLines = List.of();
    private int panelX, panelY, panelW, panelH;
    private int signTop, titleY, bodyY;
    private int visibleLines;
    private int scroll;
    private BrassButton photosensitive;

    public DeepSeasSafetyScreen(Screen titleScreen) {
        super(Component.translatable("create_submarine.safety.title"));
        this.titleScreen = titleScreen;
    }

    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (!(event.getNewScreen() instanceof TitleScreen menu)) {
            return;
        }
        if (!SubmarineConfig.CLIENT_SPEC.isLoaded() || SubmarineClientState.hasSeenSafetyScreen()) {
            return;
        }
        if (SubmarineConfig.DISABLE_STARTUP_SCREENS.get()) {
            return;
        }
        event.setNewScreen(new DeepSeasSafetyScreen(menu));
    }

    @Override
    protected void init() {
        panelW = Math.min(380, this.width - 40);
        messageLines = this.font.split(Component.translatable("create_submarine.safety.message"), panelW - 28);

        int lineStep = this.font.lineHeight + 2;
        int bodyH = messageLines.size() * lineStep;
        int fullH = 14 + SIGN_H + 10 + 14 + 10 + bodyH + 12 + 18 + 12;
        panelH = Math.min(fullH, this.height - 6 - 14 - 18 - 6);

        int blockH = panelH + 14 + 18;
        panelX = (this.width - panelW) / 2;
        panelY = Math.max(6, (this.height - blockH) / 2);

        signTop = panelY + 14;
        titleY = signTop + SIGN_H + 8;
        bodyY = titleY + 14 + 10;
        int checkboxY = panelY + panelH - 12 - 18;

        visibleLines = Math.max(1, (checkboxY - 12 - bodyY) / lineStep);
        scroll = Mth.clamp(scroll, 0, Math.max(0, messageLines.size() - visibleLines));

        Component checkbox = Component.translatable("create_submarine.safety.checkbox");
        int checkboxW = Math.min(panelW - 24, this.font.width(checkbox) + 34);
        photosensitive = new BrassButton((this.width - checkboxW) / 2, checkboxY, checkboxW, checkbox,
                () -> photosensitive.setLit(!photosensitive.isLit()))
                .withLamp(SubmarineConfig.PHOTOSENSITIVE_MODE.get());
        addRenderableWidget(photosensitive);

        int gap = 8;
        int buttonW = Math.min(170, (panelW - gap) / 2);
        int buttonsY = panelY + panelH + 14;
        int centerX = this.width / 2;
        addRenderableWidget(new BrassButton(centerX - gap / 2 - buttonW, buttonsY, buttonW,
                Component.translatable("create_submarine.safety.continue"), this::onClose)
                .withIcon(AllIcons.I_CONFIRM));
        addRenderableWidget(new BrassButton(centerX + gap / 2, buttonsY, buttonW,
                Component.translatable("create_submarine.safety.settings"), this::openSettings)
                .withIcon(AllIcons.I_CONFIG_OPEN));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        BrassPanel.dim(g, this.width, this.height);
        BrassPanel.render(g, panelX, panelY, panelW, panelH);

        int centerX = this.width / 2;
        drawSign(g, centerX, signTop);
        BrassPanel.centeredPlaque(g, this.font, this.title, centerX, titleY);

        int ty = bodyY;
        int last = Math.min(messageLines.size(), scroll + visibleLines);

        for (int i = scroll; i < last; i++) {
            g.drawCenteredString(this.font, messageLines.get(i), centerX, ty, BrassPanel.TEXT);
            ty += this.font.lineHeight + 2;
        }

        if (last < messageLines.size())
            g.drawCenteredString(this.font, "...", centerX, ty, BrassPanel.TEXT);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int limit = Math.max(0, messageLines.size() - visibleLines);
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, limit);
        return true;
    }

    private static void drawSign(GuiGraphics g, int centerX, int top) {
        triangle(g, centerX, top, SIGN_H, SIGN_BLACK);
        triangle(g, centerX, top + 5, SIGN_H - 8, SIGN_YELLOW);
        g.fill(centerX - 2, top + 12, centerX + 2, top + SIGN_H - 11, SIGN_BLACK);
        g.fill(centerX - 2, top + SIGN_H - 9, centerX + 2, top + SIGN_H - 5, SIGN_BLACK);
    }

    private static void triangle(GuiGraphics g, int centerX, int top, int height, int color) {
        for (int row = 0; row < height; row++) {
            int half = (row * 9 / 8 + 1) / 2 + 1;
            g.fill(centerX - half, top + row, centerX + half, top + row + 1, color);
        }
    }

    private void acknowledge() {
        SubmarineConfig.PHOTOSENSITIVE_MODE.set(photosensitive != null && photosensitive.isLit());
        SubmarineConfig.PHOTOSENSITIVE_MODE.save();
        SubmarineClientState.setSafetyScreenSeen(true);
    }

    private void openSettings() {
        acknowledge();
        ModList.get().getModContainerById(CreateSubmarine.MOD_ID).ifPresentOrElse(
                container -> this.minecraft.setScreen(new ConfigurationScreen(container, titleScreen)),
                () -> this.minecraft.setScreen(titleScreen));
    }

    @Override
    public void onClose() {
        acknowledge();
        this.minecraft.setScreen(titleScreen);
    }
}
