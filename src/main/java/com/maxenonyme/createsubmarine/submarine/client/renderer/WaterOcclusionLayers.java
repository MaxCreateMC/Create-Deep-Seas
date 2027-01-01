package com.maxenonyme.createsubmarine.submarine.client.renderer;

import com.maxenonyme.createsubmarine.CreateSubmarine;
import com.maxenonyme.createsubmarine.submarine.mixin.compat.sable.WaterOcclusionRendererAccessor;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import dev.ryanhcode.sable.SableClient;
import dev.ryanhcode.sable.render.region.SimpleCulledRenderRegion;
import dev.ryanhcode.sable.sublevel.water_occlusion.WaterOcclusionContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL32;

import java.io.IOException;
import java.nio.FloatBuffer;
import java.util.Set;

public class WaterOcclusionLayers {
    private static final int LAYERS = 4;

    private static ShaderInstance shader;
    private static final int[] queries = new int[LAYERS];
    private static int closeBuffer, farBuffer;
    private static int closeTexture, farTexture, depthTexture;
    private static int width, height;
    private static boolean ready;

    public static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath(CreateSubmarine.MOD_ID, "water_occlusion_layer"),
                    DefaultVertexFormat.POSITION), loaded -> shader = loaded);
        } catch (IOException e) {
            CreateSubmarine.LOGGER.warn("Couldn't load the water occlusion shader", e);
        }
    }

    public static boolean ready() {
        return ready;
    }

    public static int close() {
        return closeTexture;
    }

    public static int far() {
        return farTexture;
    }

    public static void reset() {
        ready = false;
    }

    public static void render(Matrix4f modelView, Matrix4f projection) {
        Minecraft mc = Minecraft.getInstance();
        WaterOcclusionContainer<?> container = WaterOcclusionContainer.getContainer(mc.level);
        Object sable = SableClient.WATER_OCCLUSION_RENDERER;
        Set<SimpleCulledRenderRegion> regions = ((WaterOcclusionRendererAccessor) sable).createsubmarine$getRegions();
        if (shader == null || container == null)
            return;

        RenderTarget main = mc.getMainRenderTarget();
        if (regions.isEmpty()) {
            if (width > 1) {
                allocate(1, 1);
                main.bindWrite(true);
            }
            return;
        }

        if (closeBuffer == 0 || width != main.width || height != main.height)
            allocate(main.width, main.height);

        boolean inside = container.isOccluded(mc.gameRenderer.getMainCamera().getPosition());

        GlStateManager._viewport(0, 0, width, height);
        GlStateManager._disableScissorTest();
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LESS);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.setShader(() -> shader);
        GL11.glEnable(GL32.GL_DEPTH_CLAMP);

        clear(closeBuffer, inside ? 0f : 1f);
        clear(farBuffer, 1f);

        boolean conditional = false;

        for (int layer = 0; layer < LAYERS; layer++) {
            if (layer > 0 || !inside) {
                GL15.glBeginQuery(GL15.GL_SAMPLES_PASSED, queries[layer]);
                draw(regions, closeBuffer, farTexture, layer, layer - 1, GL11.GL_BACK, modelView, projection);
                GL15.glEndQuery(GL15.GL_SAMPLES_PASSED);

                if (conditional)
                    GL30.glEndConditionalRender();
                GL30.glBeginConditionalRender(queries[layer], GL30.GL_QUERY_WAIT);
                conditional = true;
            }

            draw(regions, farBuffer, closeTexture, layer, layer, GL11.GL_FRONT, modelView, projection);
        }

        GL30.glEndConditionalRender();

        GL11.glDisable(GL32.GL_DEPTH_CLAMP);
        GL11.glCullFace(GL11.GL_BACK);
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        main.bindWrite(true);
        ready = true;
    }

    private static void clear(int buffer, float first) {
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, buffer);
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.clearColor(first, 1f, 1f, 1f);
        RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT, Minecraft.ON_OSX);
    }

    private static void draw(Set<SimpleCulledRenderRegion> regions, int buffer, int previous, int layer, int behind,
            int culled, Matrix4f modelView, Matrix4f projection) {
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, buffer);
        RenderSystem.clearDepth(1.0);
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.colorMask(layer == 0, layer == 1, layer == 2, layer == 3);
        GL11.glCullFace(culled);

        shader.setSampler("PreviousSampler", previous);
        shader.safeGetUniform("Previous").set(behind);

        for (SimpleCulledRenderRegion region : regions)
            region.render(modelView, projection);

        shader.clear();
    }

    private static void allocate(int newWidth, int newHeight) {
        width = newWidth;
        height = newHeight;

        if (closeBuffer == 0) {
            closeBuffer = GlStateManager.glGenFramebuffers();
            farBuffer = GlStateManager.glGenFramebuffers();
            closeTexture = GlStateManager._genTexture();
            farTexture = GlStateManager._genTexture();
            depthTexture = GlStateManager._genTexture();
            GL15.glGenQueries(queries);
        }

        store(closeTexture, GL30.GL_RGBA32F, GL11.GL_RGBA);
        store(farTexture, GL30.GL_RGBA32F, GL11.GL_RGBA);
        store(depthTexture, GL30.GL_DEPTH_COMPONENT32F, GL11.GL_DEPTH_COMPONENT);
        attach(closeBuffer, closeTexture);
        attach(farBuffer, farTexture);
    }

    private static void store(int texture, int internal, int format) {
        GlStateManager._bindTexture(texture);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internal, width, height, 0, format, GL11.GL_FLOAT, (FloatBuffer) null);
        GlStateManager._bindTexture(0);
    }

    private static void attach(int buffer, int texture) {
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, buffer);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, depthTexture, 0);
    }
}
