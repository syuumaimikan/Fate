package com.grailwar.client.renderer;

import com.grailwar.GrailWar;
import com.grailwar.entity.misc.PegasusEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class PegasusRenderer extends GeoEntityRenderer<PegasusEntity> {
    public PegasusRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new DefaultedEntityGeoModel<>(GrailWar.id("pegasus"), false));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        shadowRadius = 0.9f;
    }

    @Override
    protected void applyRotations(PegasusEntity e, PoseStack pose, float age, float yaw, float pt, float scale) {
        super.applyRotations(e, pose, age, yaw, pt, scale);
        float pitch = Mth.lerp(pt, e.xRotO, e.getXRot());
        pose.translate(0, 0.8, 0);
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.translate(0, -0.8, 0);
    }
}
