package com.grailwar.client.renderer;

import com.grailwar.client.render.GWRenderTypes;
import com.grailwar.entity.proj.MagicBoltEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A sphere of condensed prana: soft halo, hot core and a slowly turning rune. */
public class MagicBoltRenderer extends EntityRenderer<MagicBoltEntity> {
    public MagicBoltRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(MagicBoltEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        if (e.isArrow()) {
            var direction = e.getDeltaMovement().normalize();
            if (direction.lengthSqr() > 0.001) {
                pose.pushPose();
                pose.mulPose(new org.joml.Quaternionf().rotationTo(1, 0, 0,
                        (float) direction.x, (float) direction.y, (float) direction.z));
                var vertices = buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.BEAM));
                for (int side = 0; side < 2; side++) {
                    FxDraw.quadXY(vertices, pose, 1.1f, 0.15f, FxDraw.argb(e.color(), 0.95f));
                    FxDraw.quadXY(vertices, pose, 0.85f, 0.055f, e.coreColor());
                    pose.mulPose(Axis.XP.rotationDegrees(90));
                }
                pose.popPose();
            }
            super.render(e, yaw, pt, pose, buffers, light);
            return;
        }
        float age = e.tickCount + pt;
        int c = e.color(), core = e.coreColor();
        float big = e.kind() == MagicBoltEntity.FIRE_RUNE ? 1.3f : 1f;
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        float pulse = 1 + 0.12f * Mth.sin(age * 1.1f);
        FxDraw.quadXY(buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.GLOW)), pose, 0.9f * big * pulse, 0.9f * big * pulse, FxDraw.argb(c, 0.85f));
        pose.mulPose(Axis.ZP.rotationDegrees(age * 6));
        FxDraw.quadXY(buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.CIRCLES[e.kind() == MagicBoltEntity.FIRE_RUNE ? 2 : 1])), pose,
                0.55f * big, 0.55f * big, FxDraw.argb(c, 0.9f));
        FxDraw.quadXY(buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.FLARE)), pose, 0.4f * big, 0.4f * big, FxDraw.argb(core, 1f));
        pose.popPose();
        super.render(e, yaw, pt, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(MagicBoltEntity e) {
        return GWRenderTypes.GLOW;
    }
}
