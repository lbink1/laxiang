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

    private static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> EQUIPMENT_LIST_CODEC =
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list());

    public static final StreamCodec<RegistryFriendlyByteBuf, StatueData> STREAM_CODEC = StreamCodec.of(
            (buf, data) -> {
                ResolvableProfile.STREAM_CODEC.encode(buf, data.profile());
                buf.writeFloat(data.headYawOffset());
                buf.writeFloat(data.headPitch());
                buf.writeFloat(data.limbSwing());
                buf.writeFloat(data.limbSwingAmount());
                buf.writeBoolean(data.crouching());
                EQUIPMENT_LIST_CODEC.encode(buf, data.equipment());
            },
            buf -> new StatueData(
                    ResolvableProfile.STREAM_CODEC.decode(buf),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readBoolean(),
                    EQUIPMENT_LIST_CODEC.decode(buf)
            )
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
