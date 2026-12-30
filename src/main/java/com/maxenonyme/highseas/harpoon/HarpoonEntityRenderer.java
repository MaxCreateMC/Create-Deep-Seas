package com.maxenonyme.highseas.harpoon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.simulated_team.simulated.content.entities.launched_plunger.LaunchedPlungerEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class HarpoonEntityRenderer extends EntityRenderer<HarpoonEntity> {

    private static final double TAIL = 0.6;
    private static final double ROPE_STEP = 0.5;
    private static final double SAG = 0.4;
    private static final double LONGEST_ROPE = 64;
    private static final double SHOULDER = 1.29;
    private static final double SHOULDER_CROUCHING = 0.97;
    private static final double ACROSS = 0.35;
    private static final double AHEAD = 1.35;
    private static final double ABOVE = 0.56;
    private static final float ARM_INWARD = 17.2f;
    private static final float ARM_DROOP = 5.7f;

    public HarpoonEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(HarpoonEntity harpoon, float entityYaw, float partialTicks, PoseStack poseStack,
            MultiBufferSource buffers, int light) {
        Vec3 origin = harpoon.getPosition(partialTicks);
        Vec3 center = harpoon.isStuck() ? harpoon.position() : origin;
        float yaw = Mth.lerp(partialTicks, harpoon.yRotO, harpoon.getYRot());
        float pitch = Mth.lerp(partialTicks, harpoon.xRotO, harpoon.getXRot());

        Entity target = harpoon.impaled();
        if (target != null) {
            center = HarpoonEntity.chest(target, partialTicks);
            float body = target instanceof LivingEntity living
                    ? Mth.rotLerp(partialTicks, living.yBodyRotO, living.yBodyRot)
                    : target.getViewYRot(partialTicks);
            yaw = body + harpoon.twist();
            pitch = harpoon.tilt();
        }

        Vec3 direction = Vec3.directionFromRotation(-pitch, yaw).multiply(-1, 1, 1);
        Vec3 tail = center.subtract(direction.scale(TAIL));
        if (target == null && Sable.HELPER.getContainingClient(tail) instanceof ClientSubLevel ship)
            tail = ship.renderPose(partialTicks).transformPosition(tail);
        if (harpoon.getOwner() instanceof Player owner)
            renderRope(harpoon, tail, muzzle(owner, partialTicks), poseStack, buffers);

        poseStack.pushPose();
        poseStack.translate(center.x - origin.x, center.y - origin.y, center.z - origin.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
        poseStack.translate(-0.5, -0.5, -0.5);
        CachedBuffers.partial(HarpoonClient.SPEAR, Blocks.AIR.defaultBlockState())
                .light(light)
                .renderInto(poseStack, buffers.getBuffer(RenderType.cutout()));
        poseStack.popPose();

        super.render(harpoon, entityYaw, partialTicks, poseStack, buffers, light);
    }

    private static void renderRope(HarpoonEntity harpoon, Vec3 tail, Vec3 hand, PoseStack poseStack,
            MultiBufferSource buffers) {
        Vec3 span = tail.subtract(hand);
        double length = span.length();
        if (length < 1.0e-3 || length > LONGEST_ROPE)
            return;

        boolean slack = harpoon.isStuck() && !harpoon.isGrappling() || harpoon.impaledId() >= 0;
        double sag = slack ? SAG : 0;
        List<Vec3> points = new ArrayList<>();
        points.add(hand);
        points.add(hand);
        for (double along = ROPE_STEP; along < length; along += ROPE_STEP) {
            double delta = along / length;
            points.add(hand.add(span.scale(delta)).subtract(0, sag * 4 * delta * (1 - delta), 0));
        }

        points.add(tail);
        points.add(tail);
        LaunchedPlungerEntityRenderer.renderRope(points, buffers, Minecraft.getInstance().level, poseStack);
    }

    private static Vec3 muzzle(Player owner, float partialTicks) {
        Vec3 captured = HarpoonMuzzle.of(owner);
        if (captured != null)
            return captured;

        int side = owner.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        if (!(owner.getMainHandItem().getItem() instanceof HarpoonItem))
            side = -side;

        float yaw = owner.getViewYRot(partialTicks);
        float body = Mth.lerp(partialTicks, owner.yBodyRotO, owner.yBodyRot);
        float armYaw = yaw - side * ARM_INWARD;
        Vec3 arm = Vec3.directionFromRotation(owner.getViewXRot(partialTicks) + ARM_DROOP, armYaw);
        Vec3 up = Vec3.directionFromRotation(0, armYaw + 90).cross(arm);
        Vec3 shoulderSide = Vec3.directionFromRotation(0, body + 90);

        double scale = owner.getScale();
        double shoulder = owner.isCrouching() ? SHOULDER_CROUCHING : SHOULDER;
        return owner.getPosition(partialTicks)
                .add(0, shoulder * scale, 0)
                .add(shoulderSide.scale(side * ACROSS * scale))
                .add(arm.scale(AHEAD * scale))
                .add(up.scale(ABOVE * scale));
    }

    @Override
    public boolean shouldRender(HarpoonEntity harpoon, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(HarpoonEntity harpoon) {
        return ResourceLocation.withDefaultNamespace("missing");
    }
}
