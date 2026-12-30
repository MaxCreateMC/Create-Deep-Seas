package com.maxenonyme.createsubmarine.submarine.mixin.compat.sable;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import it.unimi.dsi.fastutil.ints.Int2IntFunction;
import net.minecraft.client.renderer.blockentity.BrightnessCombiner;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BrightnessCombiner.class)
public abstract class BrightnessCombinerMixin {

    @ModifyReturnValue(method = "acceptDouble(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/level/block/entity/BlockEntity;)Lit/unimi/dsi/fastutil/ints/Int2IntFunction;", at = @At("RETURN"))
    private Int2IntFunction createsubmarine$dimInShip(Int2IntFunction light,
            @Local(argsOnly = true, ordinal = 0) BlockEntity first) {
        ClientSubLevel ship = Sable.HELPER.getContainingClient(first);
        if (ship == null)
            return light;

        return packed -> ship.scaleLightColor(light.get(packed));
    }
}
