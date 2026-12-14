package com.grailwar.client.renderer;

import com.grailwar.GrailWar;
import com.grailwar.entity.master.RivalMasterEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** A rival Master in the plain shape of a person, with their own skin; both arms come up while they cast. */
public final class RivalMasterRenderer extends HumanoidMobRenderer<RivalMasterEntity, PlayerModel<RivalMasterEntity>> {
    private static final ResourceLocation[] SKINS = new ResourceLocation[RivalMasterEntity.Rival.values().length];

    static {
        for (RivalMasterEntity.Rival r : RivalMasterEntity.Rival.values()) {
            SKINS[r.ordinal()] = GrailWar.id("textures/entity/rival_master/" + r.id + ".png");
        }
    }

    public RivalMasterRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(RivalMasterEntity entity) {
        return SKINS[entity.rival().ordinal()];
    }

    @Override
    public void render(RivalMasterEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        HumanoidModel.ArmPose arms = entity.casting() ? HumanoidModel.ArmPose.BOW_AND_ARROW : HumanoidModel.ArmPose.EMPTY;
        model.rightArmPose = arms;
        model.leftArmPose = arms;
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    protected void scale(RivalMasterEntity entity, PoseStack pose, float partialTick) {
        float s = entity.rival().scale * 0.9375f;
        pose.scale(s, s, s);
    }
}
