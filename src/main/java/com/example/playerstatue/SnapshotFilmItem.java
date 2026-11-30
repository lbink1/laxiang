package com.example.playerstatue;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class SnapshotFilmItem extends Item {
    public SnapshotFilmItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof Player targetPlayer) {
            if (!player.level().isClientSide) {
                capturePlayer(stack, player, targetPlayer);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        return super.interactLivingEntity(stack, player, target, hand);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                capturePlayer(stack, player, player);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return super.use(level, player, hand);
    }

    private void capturePlayer(ItemStack stack, Player photographer, Player target) {
        StatueData data = StatueData.captureFromPlayer(target);
        stack.set(PlayerStatueMod.STATUE_DATA.get(), data);
        photographer.level().playSound(null, photographer.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 1.0F, 1.5F);
        photographer.displayClientMessage(
                Component.translatable("message.playerstatue.captured", target.getName()).withStyle(ChatFormatting.GREEN),
                true
        );
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        StatueData data = stack.get(PlayerStatueMod.STATUE_DATA.get());

        if (data == null) {
            if (!level.isClientSide && context.getPlayer() != null) {
                context.getPlayer().displayClientMessage(
                        Component.translatable("message.playerstatue.empty").withStyle(ChatFormatting.YELLOW),
                        true
                );
            }
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide) {
            BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
            Vec3 spawnPos = Vec3.atBottomCenterOf(pos);

            PlayerStatueEntity statue = new PlayerStatueEntity(PlayerStatueMod.PLAYER_STATUE.get(), level);
            float yaw = Mth.wrapDegrees(context.getRotation() + 180.0F);
            statue.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, yaw, 0.0F);
            statue.applyStatueData(data, yaw);

            level.addFreshEntity(statue);
            level.playSound(null, pos, SoundEvents.ARMOR_STAND_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);

            if (context.getPlayer() != null && !context.getPlayer().getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(PlayerStatueMod.STATUE_DATA.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        StatueData data = stack.get(PlayerStatueMod.STATUE_DATA.get());
        if (data != null) {
            String name = data.profile().name().orElse("Unknown");
            tooltipComponents.add(Component.translatable("tooltip.playerstatue.recorded", name).withStyle(ChatFormatting.AQUA));
            tooltipComponents.add(Component.translatable("tooltip.playerstatue.place_hint").withStyle(ChatFormatting.GRAY));
        } else {
            tooltipComponents.add(Component.translatable("tooltip.playerstatue.empty_hint").withStyle(ChatFormatting.GRAY));
        }
    }
}
