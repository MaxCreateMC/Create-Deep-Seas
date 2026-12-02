package com.maxenonyme.createsubmarine.submarine.client;

import com.maxenonyme.createsubmarine.CreateSubmarine;
import com.maxenonyme.createsubmarine.submarine.config.SubmarineClientState;
import com.maxenonyme.createsubmarine.submarine.config.SubmarineConfig;
import com.simibubi.create.foundation.gui.AllIcons;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PressureModelScreen extends Screen {
    private static final int SUMMARY_COLOR = 0xFFCEDDE4;
    private static final int PRO_COLOR = 0xFF6FE08A;
    private static final int CON_COLOR = 0xFFFF7A66;
    private static final int LIST_W = 136;
    private static final int PAD = 12;
    private static final Path SERVER_CONFIG = FMLPaths.CONFIGDIR.get().resolve("create_submarine-server.toml");
    private static final Pattern MODEL_LINE = Pattern.compile("(?m)^(\\s*pressureModel\\s*=\\s*\")([A-Z]+)(\")");

    private record Line(FormattedCharSequence text, int color) {
    }

    private final Screen titleScreen;
    private final SubmarineConfig.PressureModel[] models = SubmarineConfig.PressureModel.values();
    private final List<BrassButton> choices = new ArrayList<>();
    private SubmarineConfig.PressureModel picked;
    private final List<Line> info = new ArrayList<>();
    private int panelX, panelY, panelW, panelH, infoX, infoY, infoW, infoH, listX, listY;

    public PressureModelScreen(Screen titleScreen) {
        super(Component.translatable("create_submarine.pressure_choice.title"));
        this.titleScreen = titleScreen;
        this.picked = current();
    }

    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (!(event.getNewScreen() instanceof TitleScreen menu))
            return;
        if (!SubmarineConfig.CLIENT_SPEC.isLoaded() || SubmarineClientState.hasSeenPressureChoice())
            return;
        if (SubmarineConfig.DISABLE_STARTUP_SCREENS.get())
            return;

        event.setNewScreen(new PressureModelScreen(menu));
    }

    @Override
    protected void init() {
        clearWidgets();
        choices.clear();
        panelW = Math.min(440, this.width - 20);
        panelH = Math.min(196, this.height - 48);
        panelX = (this.width - panelW) / 2;
        panelY = Math.max(10, (this.height - panelH - 28) / 2);

        listX = panelX + PAD;
        listY = panelY + PAD + 8 + this.font.lineHeight + 6;
        infoX = listX + LIST_W + 10;
        infoY = panelY + PAD + 8;
        infoW = panelX + panelW - PAD - infoX;
        infoH = panelY + panelH - PAD - infoY;

        for (int i = 0; i < models.length; i++) {
            SubmarineConfig.PressureModel model = models[i];
            BrassButton choice = new BrassButton(listX, listY + i * 22, LIST_W, name(model), () -> pick(model))
                    .withLamp(model == picked)
                    .withColor(color(model));
            choices.add(choice);
            addRenderableWidget(choice);
        }

        int buttonW = Math.min(160, panelW);
        addRenderableWidget(new BrassButton((this.width - buttonW) / 2, panelY + panelH + 8, buttonW,
                Component.translatable("create_submarine.pressure_choice.confirm"), this::onClose)
                .withIcon(AllIcons.I_CONFIRM));
        layoutInfo();
    }

    private void pick(SubmarineConfig.PressureModel model) {
        picked = model;
        for (int i = 0; i < models.length; i++)
            choices.get(i).setLit(models[i] == picked);
        layoutInfo();
    }

    private Component name(SubmarineConfig.PressureModel model) {
        Component name = model.getTranslatedName();
        if (model == SubmarineConfig.PressureModel.HYBRID)
            return Component.translatable("create_submarine.pressure_choice.recommended", name);
        if (model == SubmarineConfig.PressureModel.REALISTIC)
            return Component.translatable("create_submarine.pressure_choice.experimental", name);

        return name;
    }

    private void layoutInfo() {
        info.clear();
        String key = "create_submarine.pressure_choice." + picked.name().toLowerCase();
        int w = infoW - 2 * 9;
        add(Component.translatable(key + ".summary"), w, SUMMARY_COLOR, "");
        add(Component.translatable(key + ".pro1"), w, PRO_COLOR, "+ ");
        add(Component.translatable(key + ".pro2"), w, PRO_COLOR, "+ ");
        add(Component.translatable(key + ".con"), w, CON_COLOR, "- ");
        add(Component.translatable(key + ".depth"), w, BrassPanel.GOLD, "\u25C6 ");
    }

    private void add(Component text, int width, int color, String bullet) {
        Component full = bullet.isEmpty() ? text : Component.literal(bullet).append(text);
        if (!info.isEmpty())
            info.add(new Line(FormattedCharSequence.EMPTY, color));
        for (FormattedCharSequence line : this.font.split(full, width))
            info.add(new Line(line, color));
    }

    private static int color(SubmarineConfig.PressureModel model) {
        ChatFormatting tint = model == SubmarineConfig.PressureModel.CLASSIC ? ChatFormatting.GREEN
                : model == SubmarineConfig.PressureModel.HYBRID ? ChatFormatting.AQUA : ChatFormatting.LIGHT_PURPLE;
        return 0xFF000000 | tint.getColor();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        BrassPanel.dim(g, this.width, this.height);
        BrassPanel.render(g, panelX, panelY, panelW, panelH);
        BrassPanel.centeredPlaque(g, this.font, this.title, this.width / 2, panelY - 7);
        g.drawString(this.font, Component.translatable("create_submarine.pressure_choice.label"), listX + 2, infoY + 2,
                BrassPanel.GOLD, false);

        BrassPanel.inset(g, infoX, infoY, infoW, infoH);
        BrassPanel.plaque(g, this.font, picked.getTranslatedName(), infoX + 9, infoY + 6);
        int y = infoY + 6 + 14 + 6;
        int bottom = infoY + infoH - this.font.lineHeight - 5;

        for (Line line : info) {
            if (y > bottom)
                break;

            g.drawString(this.font, line.text(), infoX + 9, y, line.color());
            y += line.text() == FormattedCharSequence.EMPTY ? 4 : this.font.lineHeight + 1;
        }
    }

    @Override
    public void onClose() {
        apply(picked);
        SubmarineClientState.setPressureChoiceSeen(true);
        this.minecraft.setScreen(titleScreen);
    }

    private static SubmarineConfig.PressureModel current() {
        if (SubmarineConfig.SERVER_SPEC.isLoaded())
            return SubmarineConfig.PRESSURE_MODEL.get();

        try {
            if (Files.exists(SERVER_CONFIG)) {
                Matcher matcher = MODEL_LINE.matcher(Files.readString(SERVER_CONFIG, StandardCharsets.UTF_8));
                if (matcher.find())
                    return SubmarineConfig.PressureModel.valueOf(matcher.group(2));
            }
        } catch (IOException | IllegalArgumentException e) {
            CreateSubmarine.LOGGER.warn("Couldn't read the pressure model from {}", SERVER_CONFIG, e);
        }

        return SubmarineConfig.PressureModel.HYBRID;
    }

    private static void apply(SubmarineConfig.PressureModel model) {
        if (SubmarineConfig.SERVER_SPEC.isLoaded()) {
            SubmarineConfig.PRESSURE_MODEL.set(model);
            SubmarineConfig.PRESSURE_MODEL.save();
            return;
        }

        String entry = "[hullStrength]" + System.lineSeparator() + "\tpressureModel = \"" + model.name() + "\""
                + System.lineSeparator();
        try {
            if (!Files.exists(SERVER_CONFIG)) {
                Files.writeString(SERVER_CONFIG, entry, StandardCharsets.UTF_8);
                return;
            }

            String text = Files.readString(SERVER_CONFIG, StandardCharsets.UTF_8);
            Matcher matcher = MODEL_LINE.matcher(text);
            Files.writeString(SERVER_CONFIG, matcher.find() ? matcher.replaceFirst("$1" + model.name() + "$3")
                    : text + System.lineSeparator() + entry, StandardCharsets.UTF_8);
        } catch (IOException e) {
            CreateSubmarine.LOGGER.warn("Could not save the pressure model choice", e);
        }
    }
}
