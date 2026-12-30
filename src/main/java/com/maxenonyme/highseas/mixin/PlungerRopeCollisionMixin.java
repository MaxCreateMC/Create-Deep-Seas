package com.maxenonyme.highseas.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.maxenonyme.highseas.plunger.PlungerRope;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(Entity.class)
public class PlungerRopeCollisionMixin {

    @ModifyExpressionValue(method = "collide", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntityCollisions(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<VoxelShape> createhighseas$plungerRope(List<VoxelShape> shapes, Vec3 movement) {
        Entity entity = (Entity) (Object) this;
        return PlungerRope.withRope(entity, entity.getBoundingBox().expandTowards(movement), shapes);
    }
}
