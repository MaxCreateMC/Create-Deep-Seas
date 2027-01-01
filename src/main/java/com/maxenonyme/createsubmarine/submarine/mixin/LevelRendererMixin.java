package com.maxenonyme.createsubmarine.submarine.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.maxenonyme.createsubmarine.submarine.client.renderer.CameraPocket;
import com.maxenonyme.createsubmarine.submarine.client.renderer.WaterOcclusionLayers;
import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.ryanhcode.sable.render.water_occlusion.WaterOcclusionRenderer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import dev.ryanhcode.sable.SableClient;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void createsubmarine$preRenderTranslucent(DeltaTracker deltaTracker, boolean renderBlockOutline, Camera camera,
            GameRenderer gameRenderer, LightTexture lightTexture, Matrix4f modelView, Matrix4f projection,
            CallbackInfo ci) {

        CameraPocket.newFrame();
        WaterOcclusionLayers.reset();
        if (!WaterOcclusionRenderer.isEnabled())
            return;

        Minecraft mc = Minecraft.getInstance();
        RenderTarget target = mc.getMainRenderTarget();
        if (target.width != mc.getWindow().getWidth() || target.height != mc.getWindow().getHeight())
            return;

        WaterOcclusionRenderer renderer = SableClient.WATER_OCCLUSION_RENDERER;

        renderer.preRenderTranslucent(new Matrix4f(modelView), new Matrix4f(projection));
        WaterOcclusionLayers.render(modelView, projection);
    }

    @WrapOperation(method = "tickRain", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private void createsubmarine$keepHoldsDry(ClientLevel level, ParticleOptions particle, double x, double y, double z,
            double speedX, double speedY, double speedZ, Operation<Void> original) {
        if (!CompartmentTracker.isOccludedExact(level, new Vec3(x, y, z)))
            original.call(level, particle, x, y, z, speedX, speedY, speedZ);
    }
}
