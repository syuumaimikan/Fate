package com.grailwar.client.renderer;

import com.grailwar.client.render.GWRenderTypes;
import com.grailwar.entity.proj.GateWeaponEntity;
import com.grailwar.registry.GWItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** A treasure sliding out of a golden ripple, then streaking toward its target. */
public class GateWeaponRenderer extends EntityRenderer<GateWeaponEntity> {
    public GateWeaponRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    private static ItemStack stack(int i) {
        return switch (i) {
            case 1 -> GWItems.GATE_SPEAR.get().getDefaultInstance();
            case 2 -> GWItems.GATE_AXE.get().getDefaultInstance();
            case 3 -> GWItems.GATE_GREATSWORD.get().getDefaultInstance();
            case 4 -> GWItems.GATE_DAGGER.get().getDefaultInstance();
            case GateWeaponEntity.CALADBOLG -> GWItems.CALADBOLG_II.get().getDefaultInstance();
            default -> GWItems.GATE_SWORD.get().getDefaultInstance();
        };
    }

    @Override
    public boolean shouldRender(GateWeaponEntity e, Frustum f, double x, double y, double z) {
        return e.state() != GateWeaponEntity.FLYING || super.shouldRender(e, f, x, y, z) || e.clientFireTick < 0 || e.tickCount - e.clientFireTick < 10;
    }

    @Override
    public void render(GateWeaponEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = e.tickCount + pt;
        float yRot = Mth.rotLerp(pt, e.yRotO, e.getYRot());
        float xRot = Mth.lerp(pt, e.xRotO, e.getXRot());
        int state = e.state();
        float emerge = state == GateWeaponEntity.EMERGING ? Mth.clamp(age / Math.max(1, e.delay()), 0, 1) : 1;
        // ripple
        float sinceFire = e.clientFireTick >= 0 ? age - e.clientFireTick : 0;
        float rippleA = state == GateWeaponEntity.EMERGING ? Mth.clamp(age / 4f, 0, 1) : Mth.clamp(1 - sinceFire / 10f, 0, 1);
        if (!e.projected() && rippleA > 0.01f && e.gatePos != Vec3.ZERO) {
            pose.pushPose();
            Vec3 lp = e.getPosition(pt);
            Vec3 off = e.gatePos.subtract(lp);
            pose.translate(off.x, off.y, off.z);
            pose.mulPose(Axis.YP.rotationDegrees(yRot));
            pose.mulPose(Axis.XP.rotationDegrees(-xRot));
            pose.mulPose(Axis.ZP.rotationDegrees(age * 9));
            float r = 0.95f * (0.4f + 0.6f * Math.min(1, age / 5f)) * (1 + 0.25f * (1 - rippleA));
            FxDraw.quadXY(buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.GATE)), pose, r, r, FxDraw.argb(0xFFD34D, rippleA));
            FxDraw.quadXY(buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.GLOW)), pose, r * 1.6f, r * 1.6f, FxDraw.argb(0xFFE27A, rippleA * 0.45f));
            pose.popPose();
        }
        // weapon
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yRot));
        pose.mulPose(Axis.XP.rotationDegrees(-xRot));
        float ease = 1 - (1 - emerge) * (1 - emerge);
        pose.translate(0, 0, -1.2f * (1 - ease));
        float scale = switch (e.weapon()) {
            case 3 -> 2.4f;
            case 4 -> 1.2f;
            case GateWeaponEntity.CALADBOLG -> 3.0f;
            default -> 1.8f;
        };
        if (e.projected() && e.weapon() != GateWeaponEntity.CALADBOLG) scale *= 0.55f;
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.mulPose(Axis.ZP.rotationDegrees(-45));
        pose.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack(e.weapon()), ItemDisplayContext.NONE, 0xF000F0, OverlayTexture.NO_OVERLAY,
                pose, buffers, e.level(), e.getId());
        pose.popPose();
        if (state == GateWeaponEntity.FLYING) {
            pose.pushPose();
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            float halo = e.projected() ? 0.56f : 0.9f;
            FxDraw.quadXY(buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.GLOW)), pose, halo, halo, FxDraw.argb(e.lightColor(), 0.55f));
            pose.popPose();
        }
        super.render(e, yaw, pt, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(GateWeaponEntity e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
