package com.maxenonyme.createsubmarine.submarine.client.headlight;

import com.maxenonyme.createsubmarine.CreateSubmarine;
import com.maxenonyme.createsubmarine.submarine.block.entity.HeadlightBlockEntity;
import com.maxenonyme.createsubmarine.submarine.block.entity.HeadlightBlockEntity.Tint;
import com.maxenonyme.createsubmarine.submarine.network.HeadlightConfigurePayload;
import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.widget.IconButton;
import com.simibubi.create.foundation.gui.widget.Label;
import com.simibubi.create.foundation.gui.widget.ScrollInput;
import com.simibubi.create.foundation.gui.widget.SelectionScrollInput;
import net.createmod.catnip.gui.AbstractSimiScreen;
import net.createmod.catnip.gui.element.GuiGameElement;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

public class HeadlightScreen extends AbstractSimiScreen {

    private static final int ROW = 22;
    private static final int W = 200;
    private static final int H = 158;
    private static final int FIELD_X = 124;
    private static final int FIELD_W = 68;
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath(CreateSubmarine.MOD_ID,
            "textures/gui/industrial_alarm.png");
    private static final String KEY = "create_submarine.gui.headlight.";
    private static final String[] ROWS = { "brightness", "angle", "range" };

    private final HeadlightBlockEntity headlight;
    private final ItemStack icon = new ItemStack(CreateSubmarine.HEADLIGHT_ITEM.get());

    private Tint tint;
    private int brightness;
    private int angle;
    private int range;

    public HeadlightScreen(HeadlightBlockEntity headlight) {
        super(Component.translatable(KEY + "title"));
        this.headlight = headlight;
        this.tint = headlight.tint;
        this.brightness = headlight.brightness;
        this.angle = headlight.angle;
        this.range = headlight.range;
    }

    @Override
    protected void init() {
        setWindowSize(W, H);
        setWindowOffset(-20, 0);
        super.init();
        int x = guiLeft;
        int y = guiTop;

        List<Component> options = new ArrayList<>();
        for (Tint each : Tint.values())
            options.add(Component.translatable(KEY + "tint." + each.name().toLowerCase(Locale.ROOT)));

        Label tintLabel = new Label(x + 13, y + 25, Component.empty()).withShadow();
        ScrollInput tintInput = new SelectionScrollInput(x + 8, y + 20, W - 16, 18).forOptions(options)
                .titled(Component.translatable(KEY + "tint"))
                .writingTo(tintLabel)
                .calling(i -> {
                    tint = Tint.of(i);
                    preview();
                })
                .setState(tint.ordinal());

        tintInput.onChanged();
        addRenderableWidget(tintInput);
        addRenderableWidget(tintLabel);

        field(x, y + 20 + ROW, 0, 201, 5, brightness, "brightness", "%", v -> brightness = v);
        field(x, y + 20 + ROW * 2, 5, 121, 5, angle, "angle", "°", v -> angle = v);
        field(x, y + 20 + ROW * 3, 4, 65, 2, range, "range", " m", v -> range = v);

        IconButton confirm = new IconButton(x + W - 24, y + H - 22, AllIcons.I_CONFIRM);
        confirm.withCallback(this::onClose);
        addRenderableWidget(confirm);
    }

    private void field(int x, int y, int min, int max, int step, int value, String key, String unit,
            IntConsumer sink) {
        Label label = new Label(x + FIELD_X + 5, y + 5, Component.empty()).withShadow();
        ScrollInput input = new ScrollInput(x + FIELD_X, y, FIELD_W, 18).withRange(min, max)
                .withShiftStep(step * 5)
                .withStepFunction(ctx -> ctx.shift ? step * 5 : step)
                .format(v -> Component.literal(v + unit))
                .titled(Component.translatable(KEY + key))
                .writingTo(label)
                .calling(v -> {
                    sink.accept(v);
                    preview();
                })
                .setState(value);

        input.onChanged();
        addRenderableWidget(input);
        addRenderableWidget(label);
    }

    private void preview() {
        headlight.configure(tint, brightness, angle, range);
    }

    @Override
    protected void renderWindow(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        int x = guiLeft;
        int y = guiTop;
        graphics.blit(BACKGROUND, x, y, 0, 0, W, H);

        for (int row = 0; row < ROWS.length; row++)
            graphics.drawString(font, Component.translatable(KEY + ROWS[row]), x + 10, y + 25 + ROW * (row + 1),
                    0xFFFFEE);

        graphics.drawString(font, title, x + W / 2 - font.width(title) / 2, y + 4, 0x592424, false);
        GuiGameElement.of(icon).<GuiGameElement.GuiRenderBuilder>at(x + W + 6, y + H - 56, -100)
                .scale(5)
                .render(graphics);
    }

    @Override
    public void removed() {
        PacketDistributor.sendToServer(new HeadlightConfigurePayload(headlight.getBlockPos(), tint.ordinal(),
                brightness, angle, range));
    }
}
