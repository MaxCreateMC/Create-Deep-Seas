package com.maxenonyme.createsubmarine.submarine.client.renderer;

import com.maxenonyme.createsubmarine.submarine.compartment.CompartmentTracker;
import dev.ryanhcode.sable.sublevel.water_occlusion.WaterOcclusionContainer;
import dev.ryanhcode.sable.sublevel.water_occlusion.WaterOcclusionRegion;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class CameraPocket {

    private static Level regionLevel, sealedLevel;
    private static WaterOcclusionRegion region;
    private static UUID sealedSub;

    public static void newFrame() {
        regionLevel = null;
        sealedLevel = null;
        region = null;
        sealedSub = null;
    }

    public static WaterOcclusionRegion region(Level level) {
        if (level != regionLevel) {
            WaterOcclusionContainer<?> container = WaterOcclusionContainer.getContainer(level);
            region = container == null ? null : container.getOccludingRegion(cameraPos());
            regionLevel = level;
        }

        return region;
    }

    public static UUID sealedSub(Level level) {
        if (level != sealedLevel) {
            sealedSub = CompartmentTracker.findSealedSublevelExact(level, cameraPos());
            sealedLevel = level;
        }

        return sealedSub;
    }

    private static Vec3 cameraPos() {
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
    }
}
