package com.grailwar.client.renderer;

import com.grailwar.client.render.GWRenderTypes;
import com.grailwar.entity.proj.SpellBoltEntity;
import com.grailwar.registry.GWItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * A player's spells in flight. Curses are dark orbs with a red heart; jewels are the real stone, spinning; blades are
 * the real blade, point first; bullets are hard streaks.
 */
public class SpellBoltRenderer extends EntityRenderer<SpellBoltEntity> {
    private final ItemRenderer items;

    public SpellBoltRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        items = ctx.getItemRenderer();
    }

    @Override
    public void render(SpellBoltEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = e.tickCount + pt;
        int c = e.color();
        switch (e.kind()) {
            case SpellBoltEntity.GANDR, SpellBoltEntity.FINN -> {
                // a black curse with a red heart, ringed in darker smoke
                float s = e.kind() == SpellBoltEntity.FINN ? 1.7f : 1f;
                billboard(pose, buffers, GWRenderTypes.GLOW, 0.75f * s * (1 + 0.1f * Mth.sin(age * 1.4f)), FxDraw.argb(0xFF3040, 0.7f), 0);
                pose.pushPose();
                pose.mulPose(entityRenderDispatcher.cameraOrientation());
                FxDraw.quadXY(buffers.getBuffer(GWRenderTypes.alpha(GWRenderTypes.GLOW)), pose, 0.42f * s, 0.42f * s, 0xF0120206);
                pose.popPose();
                billboard(pose, buffers, GWRenderTypes.FLARE, 0.22f * s, 0xFFFF5060, 0);
            }
            case SpellBoltEntity.JEWEL -> {
                // the real stone, turning end over end, wrapped in its own light
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(age * 18));
                pose.mulPose(Axis.ZP.rotationDegrees(age * 11));
                pose.scale(0.6f, 0.6f, 0.6f);
                items.renderStatic(gem(e.variant()), ItemDisplayContext.GROUND, 0xF000F0, OverlayTexture.NO_OVERLAY, pose, buffers, e.level(), e.getId());
                pose.popPose();
                billboard(pose, buffers, GWRenderTypes.GLOW, 0.6f, FxDraw.argb(c, 0.7f), 0);
                billboard(pose, buffers, GWRenderTypes.FLARE, 0.3f + 0.08f * Mth.sin(age), FxDraw.argb(0xFFFFFF, 0.9f), age * 4);
            }
            case SpellBoltEntity.SWORD, SpellBoltEntity.BROKEN_PHANTASM, SpellBoltEntity.BLACK_KEY -> blade(e, pt, pose, buffers, c);
            case SpellBoltEntity.FALCHION -> falchion(e, pt, pose, buffers);
            case SpellBoltEntity.BULLET, SpellBoltEntity.ORIGIN, SpellBoltEntity.NEEDLE -> {
                float len = e.kind() == SpellBoltEntity.ORIGIN ? 1.4f : e.kind() == SpellBoltEntity.NEEDLE ? 0.9f : 1.1f;
                float w = e.kind() == SpellBoltEntity.ORIGIN ? 0.16f : 0.09f;
                streak(e, pose, buffers, len, w, c, 0xFFFFFFFF);
                billboard(pose, buffers, GWRenderTypes.FLARE, e.kind() == SpellBoltEntity.ORIGIN ? 0.36f : 0.22f, 0xFFFFFFFF, 0);
            }
            case SpellBoltEntity.RUNE -> {
                // a burning rune turning face-on to its flight
                Vec3 d = dir(e);
                pose.pushPose();
                pose.mulPose(new org.joml.Quaternionf().rotationTo(0, 0, 1, (float) d.x, (float) d.y, (float) d.z));
                pose.mulPose(Axis.ZP.rotationDegrees(age * 12));
                FxDraw.quadXY(buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.CIRCLES[2])), pose, 0.55f, 0.55f, FxDraw.argb(c, 0.95f));
                pose.popPose();
                billboard(pose, buffers, GWRenderTypes.GLOW, 0.8f, FxDraw.argb(c, 0.7f), 0);
                billboard(pose, buffers, GWRenderTypes.FLARE, 0.35f, 0xFFFFE6A0, 0);
            }
            case SpellBoltEntity.BIRD -> {
                // a little blackbird with a pale glint
                Vec3 d = dir(e);
                float flap = Mth.sin(age * 1.9f + e.getId()) * 0.3f;
                pose.pushPose();
                pose.mulPose(Axis.YP.rotation(-(float) Math.atan2(d.z, d.x)));
                pose.mulPose(Axis.ZP.rotation((float) Math.asin(Mth.clamp(d.y, -1, 1))));
                pose.scale(1.6f, 1.6f, 1.6f);
                var vc = buffers.getBuffer(GWRenderTypes.solid(GWRenderTypes.GLOW));
                org.joml.Matrix4f m = pose.last().pose();
                int black = 0xFF14141C, sheen = 0xFF2A3350;
                quad(vc, m, 0.22f, 0, 0, -0.24f, 0, 0.06f, -0.24f, 0, -0.06f, -0.24f, 0, -0.06f, black, sheen);
                quad(vc, m, 0.22f, 0, 0, -0.24f, 0.05f, 0, -0.24f, -0.05f, 0, -0.24f, -0.05f, 0, black, black);
                for (int side : new int[]{-1, 1}) {
                    quad(vc, m, 0.1f, 0.01f, 0, -0.08f, 0.01f, 0, -0.18f, flap, side * 0.4f, 0.04f, flap * 0.8f, side * 0.42f, black, sheen);
                }
                pose.popPose();
                billboard(pose, buffers, GWRenderTypes.GLOW, 0.5f, FxDraw.argb(0x7BCDF1, 0.2f), 0);
            }
            default -> billboard(pose, buffers, GWRenderTypes.GLOW, 0.5f, FxDraw.argb(c, 0.8f), 0);
        }
        super.render(e, yaw, pt, pose, buffers, light);
    }

    /** Kanshou and Bakuya spin flat through the air like thrown discs. */
    private void falchion(SpellBoltEntity e, float pt, PoseStack pose, MultiBufferSource buffers) {
        ItemStack stack = new ItemStack(e.variant() == 2 ? GWItems.BAKUYA.get() : GWItems.KANSHOU.get());
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees((e.tickCount + pt) * 52f * (e.variant() == 2 ? -1 : 1)));
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.scale(1.3f, 1.3f, 1.3f);
        items.renderStatic(stack, ItemDisplayContext.NONE, 0xF000F0, OverlayTexture.NO_OVERLAY, pose, buffers, e.level(), e.getId());
        pose.popPose();
    }

    /** Projected swords and Black Keys are the blade itself, point first, with a light streak behind. */
    private void blade(SpellBoltEntity e, float pt, PoseStack pose, MultiBufferSource buffers, int c) {
        Vec3 d = dir(e);
        ItemStack stack = switch (e.kind()) {
            case SpellBoltEntity.BLACK_KEY -> new ItemStack(GWItems.BLACK_KEY.get());
            default -> new ItemStack(GWItems.PROJECTED_BLADE.get());
        };
        float size = e.kind() == SpellBoltEntity.BLACK_KEY ? 1.1f : e.kind() == SpellBoltEntity.BROKEN_PHANTASM ? 1.6f : 1.4f;
        pose.pushPose();
        // a flat sword item points up-right (+x,+y) at 45 degrees: turn it so that line runs along the flight
        pose.mulPose(new org.joml.Quaternionf().rotationTo(0, 1, 0, (float) d.x, (float) d.y, (float) d.z));
        pose.mulPose(Axis.YP.rotationDegrees(e.getId() * 37 % 360));
        pose.mulPose(Axis.ZP.rotationDegrees(45));
        pose.scale(size, size, size);
        items.renderStatic(stack, ItemDisplayContext.NONE, 0xF000F0, OverlayTexture.NO_OVERLAY, pose, buffers, e.level(), e.getId());
        pose.popPose();
        streak(e, pose, buffers, e.kind() == SpellBoltEntity.BROKEN_PHANTASM ? 2.2f : 1.4f, 0.08f, c, 0xFFFFFFFF);
        if (e.kind() == SpellBoltEntity.BROKEN_PHANTASM) {
            float age = e.tickCount + pt;
            billboard(pose, buffers, GWRenderTypes.GLOW, 1.0f + 0.15f * Mth.sin(age * 2), FxDraw.argb(0x6AB0FF, 0.6f), 0);
        }
    }

    private void streak(SpellBoltEntity e, PoseStack pose, MultiBufferSource buffers, float len, float width, int color, int core) {
        Vec3 d = dir(e);
        pose.pushPose();
        pose.mulPose(new org.joml.Quaternionf().rotationTo(1, 0, 0, (float) d.x, (float) d.y, (float) d.z));
        pose.translate(-len * 0.5f, 0, 0);
        var vc = buffers.getBuffer(GWRenderTypes.additive(GWRenderTypes.BEAM));
        for (int side = 0; side < 2; side++) {
            FxDraw.quadXY(vc, pose, len * 0.5f, width, FxDraw.argb(color, 0.9f));
            FxDraw.quadXY(vc, pose, len * 0.42f, width * 0.35f, core);
            pose.mulPose(Axis.XP.rotationDegrees(90));
        }
        pose.popPose();
    }

    private void billboard(PoseStack pose, MultiBufferSource buffers, ResourceLocation tex, float half, int color, float spin) {
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        if (spin != 0) pose.mulPose(Axis.ZP.rotationDegrees(spin));
        FxDraw.quadXY(buffers.getBuffer(GWRenderTypes.additive(tex)), pose, half, half, color);
        pose.popPose();
    }

    private static Vec3 dir(SpellBoltEntity e) {
        Vec3 v = e.getDeltaMovement();
        return v.lengthSqr() < 1e-5 ? new Vec3(1, 0, 0) : v.normalize();
    }

    private static ItemStack gem(int variant) {
        return new ItemStack(switch (variant) {
            case SpellBoltEntity.GEM_DIAMOND -> Items.DIAMOND;
            case SpellBoltEntity.GEM_EMERALD -> Items.EMERALD;
            case SpellBoltEntity.GEM_AMETHYST -> Items.AMETHYST_SHARD;
            case SpellBoltEntity.GEM_LAPIS -> Items.LAPIS_LAZULI;
            case SpellBoltEntity.GEM_RUBY -> Items.REDSTONE;
            default -> Items.QUARTZ;
        });
    }

    private static void quad(com.mojang.blaze3d.vertex.VertexConsumer vc, org.joml.Matrix4f m, float x0, float y0, float z0,
                             float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, int c0, int c1) {
        vc.addVertex(m, x0, y0, z0).setUv(0.5f, 0.5f).setColor(c0);
        vc.addVertex(m, x1, y1, z1).setUv(0.5f, 0.5f).setColor(c0);
        vc.addVertex(m, x2, y2, z2).setUv(0.5f, 0.5f).setColor(c1);
        vc.addVertex(m, x3, y3, z3).setUv(0.5f, 0.5f).setColor(c1);
    }

    @Override
    public ResourceLocation getTextureLocation(SpellBoltEntity e) {
        return GWRenderTypes.GLOW;
    }
}
