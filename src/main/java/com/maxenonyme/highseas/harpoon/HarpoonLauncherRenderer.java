package com.maxenonyme.highseas.harpoon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.contraptions.pulley.AbstractPulleyRenderer;
import com.simibubi.create.content.kinetics.base.ShaftRenderer;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.simulated_team.simulated.index.SimSpriteShifts;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;

public class HarpoonLauncherRenderer extends ShaftRenderer<HarpoonLauncherBlockEntity> {

    static final float GEAR_TURN = 1.5f;
    static final float COIL_SCROLL = 0.25f;

    public HarpoonLauncherRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(HarpoonLauncherBlockEntity launcher, float partialTicks, PoseStack poseStack,
            MultiBufferSource buffers, int light, int overlay) {
        super.renderSafe(launcher, partialTicks, poseStack, buffers, light, overlay);

        if (VisualizationManager.supportsVisualization(launcher.getLevel()))
            return;

        BlockState state = launcher.getBlockState();
        Quaternionf orientation = HarpoonLauncherBlock.orientation(state);
        float spool = launcher.spool(partialTicks);
        VertexConsumer buffer = buffers.getBuffer(RenderType.solid());

        CachedBuffers.partial(HarpoonClient.GEAR, state)
                .center()
                .rotate(orientation)
                .rotateY(spool * GEAR_TURN)
                .uncenter()
                .light(light)
                .renderInto(poseStack, buffer);

        SuperByteBuffer coil = CachedBuffers.partial(HarpoonClient.ROPE_COIL, state)
                .center()
                .rotate(orientation)
                .uncenter();
        AbstractPulleyRenderer.scrollCoil(coil, SimSpriteShifts.ROPE_WINCH_COIL, spool * COIL_SCROLL, 1)
                .light(light)
                .renderInto(poseStack, buffer);
    }
}
