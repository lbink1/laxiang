package com.example.playerstatue;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;

import java.util.ArrayList;
import java.util.List;

public record StatueData(
        ResolvableProfile profile,
        float headYawOffset,
        float headPitch,
        float limbSwing,
        float limbSwingAmount,
        boolean crouching,
        List<ItemStack> equipment
) {
    public static final Codec<StatueData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResolvableProfile.CODEC.fieldOf("profile").forGetter(StatueData::profile),
            Codec.FLOAT.fieldOf("head_yaw_offset").forGetter(StatueData::headYawOffset),
            Codec.FLOAT.fieldOf("head_pitch").forGetter(StatueData::headPitch),
            Codec.FLOAT.fieldOf("limb_swing").forGetter(StatueData::limbSwing),
            Codec.FLOAT.fieldOf("limb_swing_amount").forGetter(StatueData::limbSwingAmount),
            Codec.BOOL.fieldOf("crouching").forGetter(StatueData::crouching),
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("equipment").forGetter(StatueData::equipment)
    ).apply(instance, StatueData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, StatueData> STREAM_CODEC = StreamCodec.composite(
            ResolvableProfile.STREAM_CODEC, StatueData::profile,
            ByteBufCodecs.FLOAT, StatueData::headYawOffset,
            ByteBufCodecs.FLOAT, StatueData::headPitch,
            ByteBufCodecs.FLOAT, StatueData::limbSwing,
            ByteBufCodecs.FLOAT, StatueData::limbSwingAmount,
            ByteBufCodecs.BOOL, StatueData::crouching,
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list()), StatueData::equipment,
            StatueData::new
    );

    public static StatueData captureFromPlayer(Player target) {
        List<ItemStack> items = new ArrayList<>(6);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            items.add(target.getItemBySlot(slot).copy());
        }
        float headOffset = target.yHeadRot - target.yBodyRot;
        return new StatueData(
                new ResolvableProfile(target.getGameProfile()),
                headOffset,
                target.getXRot(),
                target.walkAnimation.position(),
                target.walkAnimation.speed(),
                target.isCrouching(),
                items
        );
    }
}
