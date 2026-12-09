package com.grailwar.client.renderer;

import com.grailwar.block.SummoningCircleBlockEntity;
import com.grailwar.client.render.GWRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

/** The chalk circle: a faint drawing at rest, a roaring wheel of light during the ritual, the catalyst hovering above. */
public class SummoningCircleRenderer implements BlockEntityRenderer<SummoningCircleBlockEntity> {
    public SummoningCircleRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(SummoningCircleBlockEntity be, float pt, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float age = be.clientAge + pt;
        int rt = be.clientRitual;
        float k = rt >= 0 ? Mth.clamp((rt + pt) / SummoningCircleBlockEntity.SUMMON_TICK, 0, 1) : 0;
        boolean active = rt >= 0 && rt < SummoningCircleBlockEntity.SUMMON_TICK;
        int tint = be.tint();
        pose.pushPose();
        pose.translate(0.5, 0.02, 0.5);
        // resting chalk drawing (alpha) with a gentle shimmer (additive)
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(age * (0.15f + k * 6f)));
        float r = 1.5f;
        flat(buffers.getBuffer(GWRenderTypes.alpha(GWRenderTypes.CIRCLES[0])), pose, r, FxDraw.argb(0xE8EEF6, 0.55f));
        float shimmer = 0.18f + 0.08f * Mth.sin(age * 0.07f) + (active ? 0.6f * k + 0.2f : 0);
        flat(buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.CIRCLES[0])), pose, r, FxDraw.argb(active && k > 0.6f ? tint : 0x9FD0FF, shimmer));
        pose.popPose();
        if (active) {
            pose.pushPose();
            pose.translate(0, 0.01, 0);
            pose.mulPose(Axis.YP.rotationDegrees(-age * (1 + k * 8)));
            flat(buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.CIRCLES[2])), pose, r * 0.75f, FxDraw.argb(0xBFE4FF, 0.5f + 0.5f * k));
            pose.popPose();
            float glow = 0.3f + 0.7f * k;
            flat(buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.GLOW)), pose, r * (1.6f + k), FxDraw.argb(k > 0.6f ? tint : 0x8FC8FF, glow * 0.6f));
        }
        pose.popPose();

        // catalyst
        if (!be.catalyst().isEmpty()) {
            float rise = active ? k * 1.2f : 0;
            float dissolve = active && k > 0.85f ? 1 - (k - 0.85f) / 0.15f : 1;
            if (dissolve > 0.02f) {
                pose.pushPose();
                pose.translate(0.5, 0.75 + rise + Mth.sin(age * 0.08f) * 0.06f, 0.5);
                pose.mulPose(Axis.YP.rotationDegrees(age * (2 + k * 14)));
                float s = 0.55f * dissolve;
                pose.scale(s, s, s);
                Minecraft.getInstance().getItemRenderer().renderStatic(be.catalyst(), ItemDisplayContext.FIXED, 0xF000F0, OverlayTexture.NO_OVERLAY,
                        pose, buffers, be.getLevel(), (int) be.getBlockPos().asLong());
                pose.popPose();
                pose.pushPose();
                pose.translate(0.5, 0.75 + rise, 0.5);
                pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
                FxDraw.quadXY(buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.GLOW)), pose, 0.5f + k, 0.5f + k, FxDraw.argb(0xFFE7A0, 0.35f + 0.5f * k));
                pose.popPose();
            }
        }
    }

    private static void flat(VertexConsumer vc, PoseStack pose, float r, int color) {
        Matrix4f m = pose.last().pose();
        vc.addVertex(m, -r, 0, -r).setUv(0, 0).setColor(color);
        vc.addVertex(m, -r, 0, r).setUv(0, 1).setColor(color);
        vc.addVertex(m, r, 0, r).setUv(1, 1).setColor(color);
        vc.addVertex(m, r, 0, -r).setUv(1, 0).setColor(color);
    }

    @Override
    public boolean shouldRenderOffScreen(SummoningCircleBlockEntity be) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(SummoningCircleBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(2, 3, 2);
    }
}
