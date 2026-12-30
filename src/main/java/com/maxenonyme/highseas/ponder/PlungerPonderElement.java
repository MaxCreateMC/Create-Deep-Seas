package com.maxenonyme.highseas.ponder;

import com.maxenonyme.highseas.plunger.CannonPlungerRenderer;
import com.maxenonyme.highseas.plunger.PlungerCannonBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.simulated_team.simulated.ponder.elements.rope.RopeStrandElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.foundation.PonderScene;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

public class PlungerPonderElement extends RopeStrandElement {

    private final BlockPos cannon;
    private final Vec3 mouth;
    private final Direction face;

    public PlungerPonderElement(BlockPos cannon, Vec3 mouth, Vec3 plunger, Direction face) {
        super(mouth, plunger, mouth.distanceTo(plunger), 0);
        this.cannon = cannon;
        this.mouth = mouth;
        this.face = face;
    }

    public void fly(CreateSceneBuilder scene, Vec3 plunger, int ticks) {
        Vec3 knot = plunger.add(Vec3.atLowerCornerOf(face.getNormal()).scale(CannonPlungerRenderer.ROPE_OFFSET));
        modify(ticks)
                .setEnd(knot)
                .setLength(mouth.distanceTo(knot))
                .start(scene);
    }

    @Override
    public void tick(PonderScene scene) {
        super.tick(scene);

        if (scene.getWorld().getBlockEntity(cannon) instanceof PlungerCannonBlockEntity launcher)
            launcher.unspool(pose.start.distance(pose.end));
    }

    @Override
    protected void renderLast(PonderLevel world, MultiBufferSource buffer, GuiGraphics graphics, float fade, float pt) {
        super.renderLast(world, buffer, graphics, fade, pt);

        Vector3d knot = lastPose.end.lerp(pose.end, pt, new Vector3d());
        PoseStack poseStack = graphics.pose();

        poseStack.pushPose();
        poseStack.translate(knot.x, knot.y, knot.z);
        poseStack.mulPose(face.getRotation());
        poseStack.translate(0, -CannonPlungerRenderer.ROPE_OFFSET, 0);
        CannonPlungerRenderer.renderModel(poseStack, buffer, LightTexture.FULL_BRIGHT);
        poseStack.popPose();
    }
}
