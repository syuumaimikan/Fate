package com.grailwar.client.renderer;

import com.grailwar.client.render.GWRenderTypes;
import com.grailwar.entity.proj.ThrownSpearEntity;
import com.grailwar.registry.GWItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

public class ThrownSpearRenderer extends EntityRenderer<ThrownSpearEntity> {
    public ThrownSpearRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(ThrownSpearEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = e.tickCount + pt;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(pt, e.yRotO, e.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(pt, e.xRotO, e.getXRot())));
        pose.mulPose(Axis.ZP.rotationDegrees(age * 40));
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.mulPose(Axis.ZP.rotationDegrees(-45));
        pose.scale(3f, 3f, 3f);
        Minecraft.getInstance().getItemRenderer().renderStatic(GWItems.CRIMSON_SPEAR.get().getDefaultInstance(), ItemDisplayContext.NONE, 0xF000F0,
                OverlayTexture.NO_OVERLAY, pose, buffers, e.level(), e.getId());
        pose.popPose();
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        float pulse = 1 + 0.15f * Mth.sin(age * 1.3f);
        FxDraw.quadXY(buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.GLOW)), pose, 1.6f * pulse, 1.6f * pulse, FxDraw.argb(0xE0182D, 0.8f));
        FxDraw.quadXY(buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.FLARE)), pose, 1.1f, 1.1f, FxDraw.argb(0xFFD0D0, 0.9f));
        pose.popPose();
        super.render(e, yaw, pt, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ThrownSpearEntity e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
