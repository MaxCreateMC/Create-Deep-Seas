package com.maxenonyme.highseas.mixin;

import com.maxenonyme.highseas.harpoon.HarpoonMuzzle;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public class HarpoonMuzzleMixin {

    @Inject(method = "renderItem", at = @At("HEAD"))
    private void createhighseas$captureMuzzle(LivingEntity entity, ItemStack stack, ItemDisplayContext context,
            boolean leftHand, PoseStack poseStack, MultiBufferSource buffers, int seed, CallbackInfo ci) {
        HarpoonMuzzle.capture(entity, stack, context, leftHand, poseStack);
    }
}
