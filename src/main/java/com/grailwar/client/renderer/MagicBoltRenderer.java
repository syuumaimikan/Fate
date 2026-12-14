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
        if (e.kind() == MagicBoltEntity.PLOY) {
            renderBlackbird(e, pt, pose, buffers);
            super.render(e, yaw, pt, pose, buffers, light);
            return;
        }
        if (e.kind() == MagicBoltEntity.SNAP || e.kind() == MagicBoltEntity.DRAW) {
            renderBullet(e, pt, pose, buffers);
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

    /**
     * Aoko's bullets: a Snap is a hard blue tracer with a white-hot head; a Draw is a fat round wrapped in a turning
     * rune ring, trailing a longer, wider streak.
     */
    private void renderBullet(MagicBoltEntity e, float pt, PoseStack pose, MultiBufferSource buffers) {
        var direction = e.getDeltaMovement();
        if (direction.lengthSqr() < 1e-4) return;
        direction = direction.normalize();
        boolean draw = e.kind() == MagicBoltEntity.DRAW;
        float age = e.tickCount + pt;
        float len = draw ? 2.4f : 1.5f, width = draw ? 0.42f : 0.17f;
        pose.pushPose();
        pose.mulPose(new org.joml.Quaternionf().rotationTo(1, 0, 0, (float) direction.x, (float) direction.y, (float) direction.z));
        var streak = buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.BEAM));
        pose.pushPose();
        pose.translate(-len * 0.5f + 0.15f, 0, 0);
        for (int side = 0; side < 2; side++) {
            FxDraw.quadXY(streak, pose, len * 0.5f, width, FxDraw.argb(e.color(), 0.95f));
            FxDraw.quadXY(streak, pose, len * 0.42f, width * 0.36f, FxDraw.argb(e.coreColor(), 1f));
            pose.mulPose(Axis.XP.rotationDegrees(90));
        }
        pose.popPose();
        if (draw) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(90));
            pose.mulPose(Axis.ZP.rotationDegrees(age * 14));
            FxDraw.quadXY(buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.CIRCLES[2])), pose, 0.62f, 0.62f, FxDraw.argb(e.color(), 0.9f));
            pose.popPose();
        }
        pose.popPose();
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        float head = draw ? 0.75f : 0.36f;
        FxDraw.quadXY(buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.GLOW)), pose, head * 1.6f, head * 1.6f, FxDraw.argb(e.color(), 0.8f));
        FxDraw.quadXY(buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.FLARE)), pose, head, head, FxDraw.argb(e.coreColor(), 1f));
        pose.popPose();
    }

    /**
     * Alice's Ploy shots are blackbirds out of the nursery rhyme: a black body, beating wings and a fanned tail,
     * with a pale blue glint for an eye and a faint trail so they read against the night.
     */
    private void renderBlackbird(MagicBoltEntity e, float pt, PoseStack pose, MultiBufferSource buffers) {
        var direction = e.getDeltaMovement();
        if (direction.lengthSqr() < 1e-4) direction = new net.minecraft.world.phys.Vec3(1, 0, 0);
        direction = direction.normalize();
        float age = e.tickCount + pt + e.getId() * 3;
        float flap = Mth.sin(age * 1.7f) * 0.26f;
        pose.pushPose();
        float yawRad = (float) Math.atan2(direction.z, direction.x);
        float pitchRad = (float) Math.asin(Mth.clamp(direction.y, -1, 1));
        pose.mulPose(Axis.YP.rotation(-yawRad));
        pose.mulPose(Axis.ZP.rotation(pitchRad));
        pose.scale(2.2f, 2.2f, 2.2f);
        var body = buffers.getBuffer(GWRenderTypes.solid(GWRenderTypes.GLOW));
        org.joml.Matrix4f m = pose.last().pose();
        int black = 0xFF14141C, sheen = 0xFF2A3350;
        // body: a top-view and a side-view diamond, head forward along +x
        tri(body, m, 0.22f, 0, 0, -0.26f, 0, 0.07f, -0.26f, 0, -0.07f, black, sheen);
        tri(body, m, 0.22f, 0, 0, -0.26f, 0.06f, 0, -0.26f, -0.05f, 0, black, black);
        tri(body, m, 0.22f, 0, 0, 0.12f, 0.08f, 0, 0.12f, -0.06f, 0, black, black);
        // wings, beating
        for (int side : new int[]{-1, 1}) {
            quadPts(body, m, 0.12f, 0.01f, 0, -0.08f, 0.01f, 0, -0.2f, flap, side * 0.44f, 0.04f, flap * 0.8f, side * 0.46f, black, sheen);
        }
        // a fanned tail
        quadPts(body, m, -0.24f, 0, 0.03f, -0.24f, 0, -0.03f, -0.44f, -0.02f, -0.13f, -0.44f, -0.02f, 0.13f, black, sheen);
        pose.popPose();
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        FxDraw.quadXY(buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.GLOW)), pose, 0.8f, 0.8f, FxDraw.argb(0x7BCDF1, 0.18f));
        pose.popPose();
        var eye = direction.scale(0.46);
        pose.pushPose();
        pose.translate(eye.x, eye.y + 0.03, eye.z);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        FxDraw.quadXY(buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.FLARE)), pose, 0.13f, 0.13f, 0xFFBFEFFF);
        pose.popPose();
    }

    private static void tri(com.mojang.blaze3d.vertex.VertexConsumer vc, org.joml.Matrix4f m, float x0, float y0, float z0,
                            float x1, float y1, float z1, float x2, float y2, float z2, int c0, int c1) {
        vc.addVertex(m, x0, y0, z0).setUv(0.5f, 0.5f).setColor(c0);
        vc.addVertex(m, x1, y1, z1).setUv(0.5f, 0.5f).setColor(c1);
        vc.addVertex(m, x2, y2, z2).setUv(0.5f, 0.5f).setColor(c1);
        vc.addVertex(m, x2, y2, z2).setUv(0.5f, 0.5f).setColor(c1);
    }

    private static void quadPts(com.mojang.blaze3d.vertex.VertexConsumer vc, org.joml.Matrix4f m, float x0, float y0, float z0,
                                float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, int c0, int c1) {
        vc.addVertex(m, x0, y0, z0).setUv(0.5f, 0.5f).setColor(c0);
        vc.addVertex(m, x1, y1, z1).setUv(0.5f, 0.5f).setColor(c0);
        vc.addVertex(m, x2, y2, z2).setUv(0.5f, 0.5f).setColor(c1);
        vc.addVertex(m, x3, y3, z3).setUv(0.5f, 0.5f).setColor(c1);
    }

    @Override
    public ResourceLocation getTextureLocation(MagicBoltEntity e) {
        return GWRenderTypes.GLOW;
    }
}
