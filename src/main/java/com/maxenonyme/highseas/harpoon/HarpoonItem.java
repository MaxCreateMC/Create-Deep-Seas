package com.maxenonyme.highseas.harpoon;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class HarpoonItem extends Item {

    private static final int CREATE_YELLOW = 0xEBC255;
    private static final String KEY = "item.create_high_seas.harpoon.tooltip.";

    public HarpoonItem(Properties properties) {
        super(properties);
    }

    public static void fire(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof HarpoonItem) || player.getCooldowns().isOnCooldown(stack.getItem()))
            return;
        if (HarpoonEntity.of(player) != null)
            return;

        HarpoonEntity harpoon = new HarpoonEntity(player, player.level());
        harpoon.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, HarpoonEntity.SPEED, 0.5f);
        player.level().addFreshEntity(harpoon);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new HarpoonReloadPayload(player.getId(), true));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_SHOOT,
                SoundSource.PLAYERS, 1.0f, 0.7f);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_THROW,
                SoundSource.PLAYERS, 0.8f, 1.2f);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        HarpoonEntity harpoon = HarpoonEntity.of(player);
        if (harpoon == null)
            return InteractionResultHolder.pass(stack);

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide)
                harpoon.discard();
            return InteractionResultHolder.success(stack);
        }

        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        HarpoonEntity harpoon = HarpoonEntity.of(entity);
        if (harpoon == null) {
            entity.releaseUsingItem();
            return;
        }

        if (!level.isClientSide)
            harpoon.reel();
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (Screen.hasShiftDown()) {
            tooltip.add(Component.empty());
            addLines(tooltip, KEY + "summary", CREATE_YELLOW);
            for (int i = 1; i <= 4; i++) {
                tooltip.add(Component.empty());
                addLines(tooltip, KEY + "condition" + i, ChatFormatting.GRAY.getColor());
                addLines(tooltip, KEY + "behaviour" + i, CREATE_YELLOW);
            }
        } else {
            tooltip.add(Component.translatable("create_submarine.tooltip.holdForInfo",
                    Component.translatable("create_submarine.tooltip.keyShift").withStyle(ChatFormatting.GRAY))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }

        super.appendHoverText(stack, context, tooltip, flag);
    }

    private static void addLines(List<Component> tooltip, String key, int color) {
        for (String line : Component.translatable(key).getString().split("\n"))
            tooltip.add(Component.literal(line).withStyle(style -> style.withColor(color)));
    }
}
