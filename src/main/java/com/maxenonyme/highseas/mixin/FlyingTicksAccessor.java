package com.maxenonyme.highseas.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerGamePacketListenerImpl.class)
public interface FlyingTicksAccessor {
    @Accessor("aboveGroundTickCount")
    void createhighseas$setAboveGroundTickCount(int ticks);
}
