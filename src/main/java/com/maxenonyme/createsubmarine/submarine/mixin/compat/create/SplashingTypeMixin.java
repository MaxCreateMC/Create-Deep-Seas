package com.maxenonyme.createsubmarine.submarine.mixin.compat.create;

import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AllFanProcessingTypes.SplashingType.class, remap = false)
public abstract class SplashingTypeMixin {

    @Inject(method = "isValidAt", at = @At("HEAD"), cancellable = true)
    private void createsubmarine$ignoreSeaInHull(Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (CompartmentTracker.isOccludedExact(level, pos.getCenter()))
            cir.setReturnValue(false);
    }
}
