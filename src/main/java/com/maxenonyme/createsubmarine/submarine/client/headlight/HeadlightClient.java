package com.maxenonyme.createsubmarine.submarine.client.headlight;

import com.maxenonyme.createsubmarine.submarine.block.entity.HeadlightBlockEntity;
import net.minecraft.client.Minecraft;

public class HeadlightClient {

    public static void open(HeadlightBlockEntity headlight) {
        Minecraft.getInstance().setScreen(new HeadlightScreen(headlight));
    }
}
