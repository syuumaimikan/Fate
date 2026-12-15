package com.grailwar.client.renderer;

import com.grailwar.GrailWar;
import com.grailwar.entity.npc.MagusBrokerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** The Association's broker: a grey-haired man in a long coat, with spectacles and a case of wares. */
public final class MagusBrokerRenderer extends HumanoidMobRenderer<MagusBrokerEntity, PlayerModel<MagusBrokerEntity>> {
    private static final ResourceLocation SKIN = GrailWar.id("textures/entity/magus_broker.png");

    public MagusBrokerRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(MagusBrokerEntity entity) {
        return SKIN;
    }

    @Override
    protected void scale(MagusBrokerEntity entity, PoseStack pose, float partialTick) {
        pose.scale(0.9375f, 0.9375f, 0.9375f);
    }
}
