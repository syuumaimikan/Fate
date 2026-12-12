package com.grailwar.client.renderer;

import com.grailwar.GrailWar;
import com.grailwar.entity.master.ShirouEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Standard Minecraft humanoid proportions for Shirou. */
public final class ShirouRenderer extends MobRenderer<ShirouEntity, HumanoidModel<ShirouEntity>> {
    private static final ResourceLocation SKIN = GrailWar.id("textures/skin/shirou.png");

    public ShirouRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(ShirouEntity entity) {
        return SKIN;
    }
}
