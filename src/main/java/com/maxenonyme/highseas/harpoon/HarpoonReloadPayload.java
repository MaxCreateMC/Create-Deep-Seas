package com.maxenonyme.highseas.harpoon;

import com.maxenonyme.highseas.CreateHighSeas;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record HarpoonReloadPayload(int playerId, boolean fired) implements CustomPacketPayload {

    public static final Type<HarpoonReloadPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateHighSeas.MOD_ID, "harpoon_reload"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HarpoonReloadPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HarpoonReloadPayload::playerId,
            ByteBufCodecs.BOOL, HarpoonReloadPayload::fired,
            HarpoonReloadPayload::new);

    @Override
    public Type<HarpoonReloadPayload> type() {
        return TYPE;
    }

    public static void handle(HarpoonReloadPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> HarpoonClient.reloaded(payload.playerId(), payload.fired()));
    }
}
