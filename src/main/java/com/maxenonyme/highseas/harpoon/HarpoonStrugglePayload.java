package com.maxenonyme.highseas.harpoon;

import com.maxenonyme.highseas.CreateHighSeas;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record HarpoonStrugglePayload() implements CustomPacketPayload {
    public static final HarpoonStrugglePayload INSTANCE = new HarpoonStrugglePayload();
    public static final Type<HarpoonStrugglePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateHighSeas.MOD_ID, "harpoon_struggle"));
    public static final StreamCodec<FriendlyByteBuf, HarpoonStrugglePayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final HarpoonStrugglePayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player)
                HarpoonEntity.struggle(player);
        });
    }
}
