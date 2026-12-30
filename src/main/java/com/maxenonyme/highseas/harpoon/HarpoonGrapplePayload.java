package com.maxenonyme.highseas.harpoon;

import com.maxenonyme.highseas.CreateHighSeas;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record HarpoonGrapplePayload(boolean pulling) implements CustomPacketPayload {

    public static final Type<HarpoonGrapplePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateHighSeas.MOD_ID, "harpoon_grapple"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HarpoonGrapplePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, HarpoonGrapplePayload::pulling,
            HarpoonGrapplePayload::new);

    @Override
    public Type<HarpoonGrapplePayload> type() {
        return TYPE;
    }

    public static void handle(HarpoonGrapplePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player))
                return;

            HarpoonEntity harpoon = HarpoonEntity.of(player);
            if (harpoon != null)
                harpoon.grapple(payload.pulling());
        });
    }
}
