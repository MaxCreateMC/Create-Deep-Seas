package com.maxenonyme.highseas.harpoon;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

public class HarpoonPoseAnimator {

    public static boolean apply(AbstractClientPlayer player, HumanoidModel<?> model, float ageInTicks) {
        HarpoonEntity harpoon = HarpoonEntity.impaling(player);
        if (harpoon != null) {
            float tug = harpoon.struggle() > 0 ? Mth.sin(ageInTicks * 1.7f) * 0.15f : 0;
            grip(model.rightArm, -1, tug);
            grip(model.leftArm, 1, tug);
            return true;
        }

        if (!(player.getMainHandItem().getItem() instanceof HarpoonItem))
            return false;

        float progress = HarpoonClient.reload(player, ageInTicks - player.tickCount);
        if (progress < 0)
            return false;

        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        ModelPart gun = right ? model.rightArm : model.leftArm;
        ModelPart free = right ? model.leftArm : model.rightArm;
        float side = right ? 1 : -1;

        gun.xRot = -1.4f;
        gun.yRot = -side * 0.1f;
        gun.zRot = 0;

        if (progress < 0.4f) {
            float out = progress / 0.4f;
            free.xRot = Mth.lerp(out, -0.3f, -2.9f);
            free.yRot = 0;
            free.zRot = -side * 0.35f * out;
        } else if (progress < 0.45f) {
            free.xRot = -2.9f;
            free.yRot = 0;
            free.zRot = -side * 0.35f;
        } else if (progress < 0.85f) {
            float in = (progress - 0.45f) / 0.4f;
            free.xRot = Mth.lerp(in, -2.9f, -1.5f);
            free.yRot = Mth.lerp(in, 0, side * 0.6f);
            free.zRot = Mth.lerp(in, -side * 0.35f, 0);
        } else {
            float back = (progress - 0.85f) / 0.15f;
            free.xRot = Mth.lerp(back, -1.5f, -0.3f);
            free.yRot = Mth.lerp(back, side * 0.6f, 0);
            free.zRot = 0;
        }
        return true;
    }

    private static void grip(ModelPart arm, float side, float tug) {
        arm.xRot = -1.25f + tug;
        arm.yRot = side * 0.45f;
        arm.zRot = 0;
    }
}
