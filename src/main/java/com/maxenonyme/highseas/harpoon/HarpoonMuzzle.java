package com.maxenonyme.highseas.harpoon;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.HashMap;
import java.util.Map;

public class HarpoonMuzzle {

    private static final Vector3f MUZZLE = new Vector3f(8 / 16f, 19.5f / 16f, 14 / 16f);
    private static final Map<Integer, Capture> CAPTURES = new HashMap<>();
    private static final Matrix4f WORLD_TO_VIEW = new Matrix4f();
    private static final double FARTHEST_FROM_EYES = 3;
    private static final int OLDEST_FRAME = 2;

    private static int frame;

    private record Capture(Vec3 position, int frame) {
    }

    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY)
            return;

        frame++;
        event.getProjectionMatrix().invert(WORLD_TO_VIEW);
    }

    public static void capture(LivingEntity entity, ItemStack stack, ItemDisplayContext context, boolean leftHand,
            PoseStack poseStack) {
        if (!(stack.getItem() instanceof HarpoonItem))
            return;

        boolean firstPerson = context.firstPerson();
        if (!firstPerson && context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND)
            return;

        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getItemRenderer().getModel(stack, entity.level(), entity, entity.getId());
        poseStack.pushPose();
        ClientHooks.handleCameraTransforms(poseStack, model, context, leftHand);
        poseStack.translate(-0.5f, -0.5f, -0.5f);
        Vector3f point = poseStack.last().pose().transformPosition(MUZZLE, new Vector3f());
        poseStack.popPose();

        Camera camera = mc.gameRenderer.getMainCamera();
        if (firstPerson)
            point = unproject(point, camera);

        Vec3 position = camera.getPosition().add(point.x, point.y, point.z);
        if (position.distanceTo(entity.getEyePosition()) > FARTHEST_FROM_EYES)
            return;

        CAPTURES.put(entity.getId(), new Capture(position, frame));
    }

    private static Vector3f unproject(Vector3f handView, Camera camera) {
        Vector3f oriented = camera.rotation().transformInverse(handView, new Vector3f());
        Vector4f clip = RenderSystem.getProjectionMatrix().transform(new Vector4f(oriented, 1));
        Vector4f view = WORLD_TO_VIEW.transform(clip);
        Vector3f world = new Vector3f(view.x / view.w, view.y / view.w, view.z / view.w);
        return camera.rotation().transform(world);
    }

    @Nullable
    public static Vec3 of(Entity entity) {
        Capture capture = CAPTURES.get(entity.getId());
        if (capture == null || frame - capture.frame() > OLDEST_FRAME)
            return null;
        return capture.position();
    }
}
