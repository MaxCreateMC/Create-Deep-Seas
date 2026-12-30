package com.maxenonyme.createsubmarine.submarine.network;

import com.maxenonyme.createsubmarine.CreateSubmarine;
import com.maxenonyme.createsubmarine.submarine.block.entity.HeadlightBlockEntity;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record HeadlightConfigurePayload(BlockPos pos, int tint, int brightness, int angle, int range)
        implements CustomPacketPayload {
    public static final Type<HeadlightConfigurePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateSubmarine.MOD_ID, "headlight_configure"));

    private static final double REACH = 8.0;

    public static final StreamCodec<FriendlyByteBuf, HeadlightConfigurePayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeBlockPos(p.pos());
                buf.writeVarInt(p.tint());
                buf.writeVarInt(p.brightness());
                buf.writeVarInt(p.angle());
                buf.writeVarInt(p.range());
            },
            buf -> new HeadlightConfigurePayload(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(),
                    buf.readVarInt(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final HeadlightConfigurePayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player))
                return;

            Vec3 at = Sable.HELPER.projectOutOfSubLevel(player.level(), Vec3.atCenterOf(payload.pos()));
            if (player.distanceToSqr(at) > REACH * REACH || !player.level().isLoaded(payload.pos()))
                return;

            if (!(player.level().getBlockEntity(payload.pos()) instanceof HeadlightBlockEntity headlight))
                return;

            headlight.configure(HeadlightBlockEntity.Tint.of(payload.tint()), payload.brightness(), payload.angle(),
                    payload.range());
            headlight.sync();
        });
    }
}
