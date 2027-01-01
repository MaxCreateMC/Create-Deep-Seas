package com.maxenonyme.createsubmarine.submarine.mixin.compat.particlerain;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "pigcart.particlerain.ParticleSpawner", remap = false)
public class ParticleRainSpawnerMixin {
    @WrapOperation(method = "tickBlockFX", at = @At(value = "INVOKE", target = "Lpigcart/particlerain/config/ParticleData$ParticleStyle;spawn(Lnet/minecraft/client/multiplayer/ClientLevel;DDDLpigcart/particlerain/config/ParticleData;)V"))
    private static void createsubmarine$keepHoldsDry(@Coerce Object style, ClientLevel level, double x, double y,
            double z, @Coerce Object data, Operation<Void> original) {
        if (!CompartmentTracker.isOccludedExact(level, new Vec3(x, y, z)))
            original.call(style, level, x, y, z, data);
    }
}
