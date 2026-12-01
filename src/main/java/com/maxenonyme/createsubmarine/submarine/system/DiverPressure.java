package com.maxenonyme.createsubmarine.submarine.system;

import com.maxenonyme.createsubmarine.CreateSubmarine;
import com.maxenonyme.createsubmarine.submarine.config.SubmarineConfig;
import com.maxenonyme.createsubmarine.submarine.network.CameraShakePayload;
import com.maxenonyme.createsubmarine.submarine.network.ImplosionFxPayload;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3d;

public class DiverPressure {

    private static final ResourceKey<DamageType> PRESSURE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(CreateSubmarine.MOD_ID, "pressure"));
    private static final ResourceKey<DamageType> CRUSHED = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(CreateSubmarine.MOD_ID, "crushed"));

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 5 != 0)
            return;
        if (player.isSpectator())
            return;

        double depth = player.isInWater() ? depthOf(player) : 0;
        double limit = depthLimitOf(player);
        think(player, depth >= limit * 0.9);
        if (depth <= 0)
            return;

        if (limit > SubmarineConfig.BASE_DEPTH_LIMIT.get())
            PacketDistributor.sendToPlayer(player,
                    new ImplosionFxPayload(ImplosionFxPayload.DEPTH, (float) depth, (int) limit));
        if (player.isCreative() || !SubmarineConfig.diverPressure())
            return;
        double over = depth - limit;
        if (over < 0)
            return;

        PacketDistributor.sendToPlayer(player,
                new ImplosionFxPayload(ImplosionFxPayload.SQUEEZE, 1f, 15));
        if (over >= 10)
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 0, true, false, true));
        if (over >= SubmarineConfig.LETHAL_MARGIN.get()) {
            player.hurt(source(player, CRUSHED), Float.MAX_VALUE);
            return;
        }
        int interval = (int) Mth.lerp(over / SubmarineConfig.LETHAL_MARGIN.get(), 20, 10) / 5 * 5;
        if (player.tickCount % interval != 0)
            return;
        player.hurt(source(player, PRESSURE), 0.5f + (float) over / 12);
        PacketDistributor.sendToPlayer(player, new CameraShakePayload(1.5f + (float) over / 20, 8));
    }

    private static double depthOf(ServerPlayer player) {
        SubmarinePressureSystem.LiquidColumn column = SubmarinePressureSystem.measureColumn(player.level(),
                new Vector3d(player.getX(), player.getEyeY(), player.getZ()));
        if (column.surfaceY() == Integer.MIN_VALUE)
            return 0;
        return Math.max(0, (column.surfaceY() + 1 - player.getEyeY()) * column.density());
    }

    private static double depthLimitOf(ServerPlayer player) {
        double base = SubmarineConfig.BASE_DEPTH_LIMIT.get();
        double limit = base;
        for (ItemStack stack : player.getArmorSlots()) {
            if (stack.isEmpty())
                return base;
            limit += ArmorDepth.of(stack);
        }
        return limit;
    }

    private static void think(ServerPlayer player, boolean deep) {
        CompoundTag data = player.getPersistentData();
        if (data.getBoolean("PressureDeep") == deep)
            return;
        data.putBoolean("PressureDeep", deep);
        long now = player.level().getGameTime();
        if (!deep || data.contains("PressureThought") && now - data.getLong("PressureThought") < 6600)
            return;

        data.putLong("PressureThought", now);
        PacketDistributor.sendToPlayer(player,
                new ImplosionFxPayload(ImplosionFxPayload.THOUGHT, 0f, player.getRandom().nextInt(6)));
    }

    private static DamageSource source(ServerPlayer player, ResourceKey<DamageType> type) {
        return new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(type));
    }
}
