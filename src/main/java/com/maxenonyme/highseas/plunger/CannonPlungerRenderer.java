package com.maxenonyme.highseas.plunger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.engine_room.flywheel.lib.transform.PoseTransformStack;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.simulated_team.simulated.content.entities.launched_plunger.LaunchedPlungerEntityRenderer;
import dev.simulated_team.simulated.index.SimPartialModels;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class CannonPlungerRenderer extends EntityRenderer<CannonPlunger> {

    public static final float ROPE_OFFSET = 0.6f;

    public CannonPlungerRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(CannonPlunger entity, float yaw, float partialTicks, PoseStack poseStack,
            MultiBufferSource buffers, int light) {
        super.render(entity, yaw, partialTicks, poseStack, buffers, light);

        Vec3 normal = entity.isPlunged() ? Vec3.atLowerCornerOf(entity.plungedFace().getNormal())
                : entity.getDeltaMovement().normalize().reverse();
        Vec3 position = entity.getPosition(partialTicks);
        if (Sable.HELPER.getContainingClient(entity.position()) instanceof ClientSubLevel ship) {
            Pose3dc pose = ship.renderPose(partialTicks);
            position = pose.transformPosition(position);
            normal = pose.transformNormal(normal);
        }

        Vec3 mouth = mouth(entity, partialTicks);
        if (mouth != null)
            renderRope(entity, position.add(normal.scale(ROPE_OFFSET)), mouth, buffers, poseStack);

        renderPlunger(entity, partialTicks, poseStack, buffers, light);
    }

    private static Vec3 mouth(CannonPlunger entity, float partialTicks) {
        BlockPos pos = entity.launcherPos();
        BlockState state = entity.level().getBlockState(pos);
        if (!(state.getBlock() instanceof PlungerCannonBlock))
            return null;

        Vec3 mouth = PlungerCannonBlockEntity.mouthOf(pos, state);
        if (Sable.HELPER.getContainingClient(mouth) instanceof ClientSubLevel ship)
            mouth = ship.renderPose(partialTicks).transformPosition(mouth);
        return mouth;
    }

    private static void renderRope(CannonPlunger entity, Vec3 start, Vec3 end, MultiBufferSource buffers,
            PoseStack poseStack) {
        double length = start.distanceTo(end);
        if (length < 1.0e-3 || length > 1000)
            return;

        List<Vec3> points = new ArrayList<>(PlungerRope.path(start, end, PlungerRope.sag(entity, length)));
        points.add(end);
        LaunchedPlungerEntityRenderer.renderRope(points, buffers, Minecraft.getInstance().level, poseStack);
    }

    private static void renderPlunger(CannonPlunger entity, float partialTicks, PoseStack poseStack,
            MultiBufferSource buffers, int light) {
        PoseTransformStack stack = TransformStack.of(poseStack);
        poseStack.pushPose();

        if (entity.isPlunged()) {
            stack.rotate(entity.plungedFace().getRotation());
        } else {
            poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTicks, entity.yRotO, entity.getYRot()) - 90));
            poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTicks, entity.xRotO, entity.getXRot())));
            stack.rotateZDegrees(90);
        }

        renderModel(poseStack, buffers, light);
        poseStack.popPose();
    }

    public static void renderModel(PoseStack poseStack, MultiBufferSource buffers, int light) {
        PoseTransformStack stack = TransformStack.of(poseStack);
        stack.rotateXDegrees(-90);
        stack.scale(1.75f, 1.75f, 1.75f);
        stack.translate(0, 0, 2.5f / 16);
        stack.rotateZDegrees(90);

        VertexConsumer buffer = buffers.getBuffer(RenderType.solid());
        BlockState air = Blocks.AIR.defaultBlockState();
        CachedBuffers.partial(SimPartialModels.LAUNCHED_PLUNGER_BODY, air).light(light).renderInto(poseStack, buffer);
        CachedBuffers.partial(SimPartialModels.LAUNCHED_PLUNGER_JOINT, air).light(light).renderInto(poseStack, buffer);
        stack.translate(0, 0, 3f / 16);
        CachedBuffers.partial(SimPartialModels.LAUNCHED_PLUNGER_SPOOL, air).light(light).renderInto(poseStack, buffer);
    }

    @Override
    public ResourceLocation getTextureLocation(CannonPlunger entity) {
        return ResourceLocation.withDefaultNamespace("missing");
    }

    @Override
    public boolean shouldRender(CannonPlunger entity, Frustum frustum, double x, double y, double z) {
        return true;
    }
}
