package com.maxenonyme.highseas.harpoon;

import com.maxenonyme.highseas.CreateHighSeas;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.gui.UIRenderHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class HarpoonClient {

    public static final PartialModel SPEAR = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(CreateHighSeas.MOD_ID, "item/harpoon/spear"));

    public static final KeyMapping ESCAPE = new KeyMapping("key.create_high_seas.harpoon_escape",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.create_high_seas");

    private static final Map<Integer, Long> RELOADS = new HashMap<>();
    private static final Set<Integer> FIRED = new HashSet<>();
    private static final float LOADED_AT = 0.85f;
    private static final int BRASS_TEXT = 0x442000;

    private static float tug;
    private static float tugO;
    private static boolean canGrapple;
    private static boolean grappling;

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(HarpoonClient::onClientSetup);
        modEventBus.addListener(HarpoonClient::onRegisterRenderers);
        modEventBus.addListener(HarpoonClient::onRegisterKeys);
        modEventBus.addListener(HarpoonClient::onRegisterGuiLayers);
        modEventBus.addListener(HarpoonClient::onRegisterExtensions);
        NeoForge.EVENT_BUS.addListener(HarpoonClient::onAttackInput);
        NeoForge.EVENT_BUS.addListener(HarpoonClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(HarpoonClient::onRenderHand);
        NeoForge.EVENT_BUS.addListener(HarpoonMuzzle::onRenderLevel);
        NeoForge.EVENT_BUS.addListener(HarpoonClient::onLoggingOut);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(CreateHighSeas.HARPOON_ITEM.get(),
                ResourceLocation.fromNamespaceAndPath(CreateHighSeas.MOD_ID, "loaded"),
                (stack, level, entity, seed) -> entity == null || loaded(entity) ? 1 : 0));
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CreateHighSeas.HARPOON.get(), HarpoonEntityRenderer::new);
    }

    private static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(ESCAPE);
    }

    private static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CROSSHAIR,
                ResourceLocation.fromNamespaceAndPath(CreateHighSeas.MOD_ID, "harpoon_escape"),
                HarpoonClient::renderPrompt);
    }

    private static void onRegisterExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return HumanoidModel.ArmPose.CROSSBOW_HOLD;
            }
        }, CreateHighSeas.HARPOON_ITEM.get());
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        FIRED.clear();
        RELOADS.clear();
        grappling = false;
    }

    public static void reloaded(int playerId, boolean fired) {
        if (fired) {
            FIRED.add(playerId);
            return;
        }

        FIRED.remove(playerId);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null)
            RELOADS.put(playerId, mc.level.getGameTime());
    }

    public static float reload(Entity player, float partialTicks) {
        Long start = RELOADS.get(player.getId());
        if (start == null)
            return -1;

        float progress = (player.level().getGameTime() - start + partialTicks) / HarpoonEntity.RELOAD_TICKS;
        if (progress < 0 || progress >= 1) {
            RELOADS.remove(player.getId());
            return -1;
        }
        return progress;
    }

    private static boolean loaded(LivingEntity entity) {
        float reload = reload(entity, 0);
        if (reload >= 0)
            return reload >= LOADED_AT;
        return !FIRED.contains(entity.getId()) && HarpoonEntity.of(entity) == null;
    }

    private static boolean holding(Player player) {
        return player.getMainHandItem().getItem() instanceof HarpoonItem;
    }

    private static void onAttackInput(InputEvent.InteractionKeyMappingTriggered event) {
        Player player = Minecraft.getInstance().player;
        if (!event.isAttack() || player == null || !holding(player))
            return;

        event.setSwingHand(false);
        event.setCanceled(true);
        PacketDistributor.sendToServer(HarpoonFirePayload.INSTANCE);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Player player = Minecraft.getInstance().player;
        tugO = tug;
        tug *= 0.6f;
        if (player == null)
            return;

        HarpoonEntity.forgetOthers(player.level());
        boolean impaled = HarpoonEntity.impaling(player) != null;
        while (ESCAPE.consumeClick()) {
            if (!impaled)
                continue;
            PacketDistributor.sendToServer(HarpoonStrugglePayload.INSTANCE);
            tug = 1;
        }

        grapple(player);
    }

    private static void grapple(Player player) {
        HarpoonEntity harpoon = HarpoonEntity.of(player);
        boolean attacking = Minecraft.getInstance().options.keyAttack.isDown();
        if (harpoon == null)
            canGrapple = false;
        else if (!attacking)
            canGrapple = true;

        boolean pulling = canGrapple && attacking && harpoon.isStuck() && holding(player) && !player.isPassenger();
        if (pulling && !grappling)
            harpoon.tighten(player);
        if (pulling)
            harpoon.pullOwner(player);
        if (pulling == grappling)
            return;

        grappling = pulling;
        PacketDistributor.sendToServer(new HarpoonGrapplePayload(pulling));
    }

    private static void renderPrompt(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui)
            return;

        HarpoonEntity harpoon = HarpoonEntity.impaling(mc.player);
        if (harpoon == null)
            return;

        Font font = mc.font;
        int x = graphics.guiWidth() / 2;
        int y = graphics.guiHeight() / 2 + 14;

        boolean pressed = tug > 0.3f || (mc.player.tickCount / 4) % 2 == 0;
        int press = pressed ? 1 : 0;
        AllGuiTextures.VALUE_SETTINGS_CURSOR_ICON.render(graphics, x - 11, y + press);
        Component key = ESCAPE.getTranslatedKeyMessage();
        graphics.drawString(font, key, x - font.width(key) / 2 + 1, y + 6 + press, BRASS_TEXT, false);

        Component label = Component.translatable("create_high_seas.harpoon.escape");
        int labelWidth = font.width(label) + 8;
        UIRenderHelper.drawCropped(graphics, x - labelWidth / 2, y + 23, labelWidth, 11, 0,
                AllGuiTextures.VALUE_SETTINGS_LABEL_BG);
        graphics.drawString(font, label, x - font.width(label) / 2, y + 25, BRASS_TEXT, false);

        renderStruggle(graphics, x - labelWidth / 2, y + 37, labelWidth, harpoon.struggle());
    }

    private static void renderStruggle(GuiGraphics graphics, int x, int y, int width, float struggle) {
        int height = 14;
        AllGuiTextures.BRASS_FRAME_TL.render(graphics, x, y);
        AllGuiTextures.BRASS_FRAME_TR.render(graphics, x + width - 4, y);
        AllGuiTextures.BRASS_FRAME_BL.render(graphics, x, y + height - 4);
        AllGuiTextures.BRASS_FRAME_BR.render(graphics, x + width - 4, y + height - 4);
        UIRenderHelper.drawStretched(graphics, x, y + 4, 3, height - 8, 0, AllGuiTextures.BRASS_FRAME_LEFT);
        UIRenderHelper.drawStretched(graphics, x + width - 3, y + 4, 3, height - 8, 0,
                AllGuiTextures.BRASS_FRAME_RIGHT);
        UIRenderHelper.drawCropped(graphics, x + 4, y, width - 8, 3, 0, AllGuiTextures.BRASS_FRAME_TOP);
        UIRenderHelper.drawCropped(graphics, x + 4, y + height - 3, width - 8, 3, 0,
                AllGuiTextures.BRASS_FRAME_BOTTOM);

        int inner = width - 6;
        UIRenderHelper.drawCropped(graphics, x + 3, y + 3, inner, 8, 0, AllGuiTextures.VALUE_SETTINGS_BAR);
        int filled = Mth.floor(inner * struggle);
        if (filled > 0)
            UIRenderHelper.drawCropped(graphics, x + 3, y + 3, filled, 8, 0, AllGuiTextures.VALUE_SETTINGS_LABEL_BG);
    }

    private static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        AbstractClientPlayer player = mc.player;
        if (player == null)
            return;

        if (HarpoonEntity.impaling(player) != null) {
            event.setCanceled(true);
            if (event.getHand() == InteractionHand.MAIN_HAND)
                renderGrip(event, player);
            return;
        }

        if (event.getHand() != InteractionHand.MAIN_HAND || !holding(player))
            return;

        float reload = reload(player, event.getPartialTick());
        if (reload >= 0)
            renderReload(event, player, reload);
    }

    private static void renderGrip(RenderHandEvent event, AbstractClientPlayer player) {
        float pull = Mth.lerp(event.getPartialTick(), tugO, tug);
        for (HumanoidArm arm : HumanoidArm.values())
            renderArm(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), player, arm,
                    -0.38f, -0.22f, 0.05f + pull * 0.18f, 25 - pull * 10);
    }

    private static void renderReload(RenderHandEvent event, AbstractClientPlayer player, float progress) {
        PoseStack poseStack = event.getPoseStack();
        HumanoidArm free = player.getMainArm().getOpposite();
        float side = free == HumanoidArm.RIGHT ? 1 : -1;

        float x;
        float y;
        float z;
        boolean carrying = progress >= 0.45f && progress < LOADED_AT;
        if (progress < 0.4f) {
            float out = progress / 0.4f;
            x = 0.1f * out;
            y = -0.7f * out;
            z = 0.2f * out;
        } else if (progress < 0.45f) {
            x = 0.1f;
            y = -0.7f;
            z = 0.2f;
        } else if (progress < LOADED_AT) {
            float in = (progress - 0.45f) / (LOADED_AT - 0.45f);
            x = Mth.lerp(in, 0.1f, -0.55f);
            y = Mth.lerp(in, -0.7f, -0.12f);
            z = Mth.lerp(in, 0.2f, -0.25f);
        } else {
            float back = (progress - LOADED_AT) / (1 - LOADED_AT);
            x = Mth.lerp(back, -0.55f, 0);
            y = Mth.lerp(back, -0.12f, -0.7f);
            z = Mth.lerp(back, -0.25f, 0);
        }

        renderArm(poseStack, event.getMultiBufferSource(), event.getPackedLight(), player, free, x, y, z, 0);

        if (carrying) {
            poseStack.pushPose();
            poseStack.translate(side * (0.64f + x), -0.45f + y, -0.95f + z);
            poseStack.mulPose(Axis.YP.rotationDegrees(180 - side * 8));
            poseStack.scale(0.6f, 0.6f, 0.6f);
            poseStack.translate(-0.5, -0.5, -0.5);
            CachedBuffers.partial(SPEAR, Blocks.AIR.defaultBlockState())
                    .light(event.getPackedLight())
                    .renderInto(poseStack, event.getMultiBufferSource().getBuffer(RenderType.cutout()));
            poseStack.popPose();
        }

        poseStack.translate(0, -0.08f * Mth.sin(progress * Mth.PI), 0);
    }

    private static void renderArm(PoseStack poseStack, MultiBufferSource buffers, int light,
            AbstractClientPlayer player, HumanoidArm arm, float x, float y, float z, float roll) {
        float side = arm == HumanoidArm.RIGHT ? 1 : -1;
        poseStack.pushPose();
        poseStack.translate(side * (0.64f + x), -0.6f + y, -0.72f + z);
        poseStack.mulPose(Axis.YP.rotationDegrees(side * 45));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * roll));
        poseStack.translate(side * -1, 3.6f, 3.5f);
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * 120));
        poseStack.mulPose(Axis.XP.rotationDegrees(200));
        poseStack.mulPose(Axis.YP.rotationDegrees(side * -135));
        poseStack.translate(side * 5.6f, 0, 0);

        PlayerRenderer renderer = (PlayerRenderer) Minecraft.getInstance().getEntityRenderDispatcher()
                .getRenderer(player);
        if (arm == HumanoidArm.RIGHT)
            renderer.renderRightHand(poseStack, buffers, light, player);
        else
            renderer.renderLeftHand(poseStack, buffers, light, player);
        poseStack.popPose();
    }
}
