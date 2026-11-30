package com.example.playerstatue.client;

import com.example.playerstatue.PlayerStatueEntity;
import com.example.playerstatue.StatueData;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public class PlayerStatueRenderer extends LivingEntityRenderer<PlayerStatueEntity, PlayerModel<PlayerStatueEntity>> {
    private final PlayerModel<PlayerStatueEntity> wideModel;
    private final PlayerModel<PlayerStatueEntity> slimModel;

    public PlayerStatueRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        this.wideModel = this.model;
        this.slimModel = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);

        this.addLayer(new HumanoidArmorLayer<>(
                this,
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()
        ));
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public void render(PlayerStatueEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        PlayerSkin skin = getPlayerSkin(entity);
        this.model = skin.model() == PlayerSkin.Model.SLIM ? this.slimModel : this.wideModel;

        StatueData data = entity.getStatueData();
        if (data != null) {
            this.model.crouching = data.crouching();
            entity.walkAnimation.setSpeed(data.limbSwingAmount());
        }

        super.render(entity, entityYaw, 0.0F, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(PlayerStatueEntity entity) {
        return getPlayerSkin(entity).texture();
    }

    private PlayerSkin getPlayerSkin(PlayerStatueEntity entity) {
        StatueData data = entity.getStatueData();
        if (data != null) {
            return Minecraft.getInstance().getSkinManager().getInsecureSkin(data.profile().gameProfile());
        }
        return DefaultPlayerSkin.get(new UUID(0L, 0L));
    }

    @Override
    protected boolean shouldShowName(PlayerStatueEntity entity) {
        return false;
    }
}
