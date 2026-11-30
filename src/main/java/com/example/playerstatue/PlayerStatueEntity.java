package com.example.playerstatue;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.EnumMap;
import java.util.List;

public class PlayerStatueEntity extends LivingEntity {
    private static final EntityDataAccessor<CompoundTag> DATA_STATUE_TAG =
            SynchedEntityData.defineId(PlayerStatueEntity.class, EntityDataSerializers.COMPOUND_TAG);

    private final EnumMap<EquipmentSlot, ItemStack> equipmentMap = new EnumMap<>(EquipmentSlot.class);
    private StatueData cachedData;

    public PlayerStatueEntity(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STATUE_TAG, new CompoundTag());
    }

    public void applyStatueData(StatueData data, float baseYaw) {
        this.cachedData = data;
        this.setYRot(baseYaw);
        this.yBodyRot = baseYaw;
        this.yBodyRotO = baseYaw;
        this.yHeadRot = baseYaw + data.headYawOffset();
        this.yHeadRotO = this.yHeadRot;
        this.setXRot(data.headPitch());
        this.setShiftKeyDown(data.crouching());

        List<ItemStack> items = data.equipment();
        EquipmentSlot[] slots = EquipmentSlot.values();
        for (int i = 0; i < Math.min(items.size(), slots.length); i++) {
            this.setItemSlot(slots[i], items.get(i).copy());
        }

        CompoundTag tag = new CompoundTag();
        StatueData.CODEC.encodeStart(this.registryAccess().createSerializationContext(NbtOps.INSTANCE), data)
                .result().ifPresent(nbt -> tag.put("StatueData", nbt));
        this.entityData.set(DATA_STATUE_TAG, tag);
    }

    public StatueData getStatueData() {
        if (this.cachedData == null) {
            CompoundTag tag = this.entityData.get(DATA_STATUE_TAG);
            if (tag.contains("StatueData")) {
                StatueData.CODEC.parse(this.registryAccess().createSerializationContext(NbtOps.INSTANCE), tag.get("StatueData"))
                        .result().ifPresent(d -> this.cachedData = d);
            }
        }
        return this.cachedData;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_STATUE_TAG.equals(key)) {
            this.cachedData = null;
            StatueData data = getStatueData();
            if (data != null) {
                this.yHeadRot = this.getYRot() + data.headYawOffset();
                this.yHeadRotO = this.yHeadRot;
                this.setXRot(data.headPitch());
                this.setShiftKeyDown(data.crouching());
                List<ItemStack> items = data.equipment();
                EquipmentSlot[] slots = EquipmentSlot.values();
                for (int i = 0; i < Math.min(items.size(), slots.length); i++) {
                    this.setItemSlot(slots[i], items.get(i).copy());
                }
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        StatueData data = getStatueData();
        if (data != null) {
            this.yBodyRot = this.getYRot();
            this.yBodyRotO = this.getYRot();
            this.yHeadRot = this.getYRot() + data.headYawOffset();
            this.yHeadRotO = this.yHeadRot;
            this.setXRot(data.headPitch());
            this.xRotO = data.headPitch();
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && !this.level().isClientSide) {
            float newYaw = Mth.wrapDegrees(this.getYRot() + 15.0F);
            this.setYRot(newYaw);
            StatueData data = getStatueData();
            if (data != null) {
                applyStatueData(data, newYaw);
            }
            this.playSound(SoundEvents.ARMOR_STAND_HIT, 0.6F, 1.2F);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !this.isRemoved()) {
            if (source.getEntity() instanceof Player) {
                StatueData data = getStatueData();
                if (data != null) {
                    ItemStack drop = new ItemStack(PlayerStatueMod.SNAPSHOT_FILM.get());
                    drop.set(PlayerStatueMod.STATUE_DATA.get(), data);
                    this.spawnAtLocation(drop);
                }
                this.playSound(SoundEvents.ARMOR_STAND_BREAK, 1.0F, 1.0F);
                this.discard();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        StatueData data = getStatueData();
        if (data != null) {
            StatueData.CODEC.encodeStart(this.registryAccess().createSerializationContext(NbtOps.INSTANCE), data)
                    .result().ifPresent(nbt -> compound.put("StatueData", nbt));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("StatueData")) {
            StatueData.CODEC.parse(this.registryAccess().createSerializationContext(NbtOps.INSTANCE), compound.get("StatueData"))
                    .result().ifPresent(d -> applyStatueData(d, this.getYRot()));
        }
    }

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return List.of(
                getItemBySlot(EquipmentSlot.FEET),
                getItemBySlot(EquipmentSlot.LEGS),
                getItemBySlot(EquipmentSlot.CHEST),
                getItemBySlot(EquipmentSlot.HEAD)
        );
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return this.equipmentMap.getOrDefault(slot, ItemStack.EMPTY);
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
        this.equipmentMap.put(slot, stack);
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }
}
