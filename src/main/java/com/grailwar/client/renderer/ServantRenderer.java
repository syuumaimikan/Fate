package com.grailwar.client.renderer;

import com.grailwar.GrailWar;
import com.grailwar.client.vfx.TrailManager;
import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.resource.GeoGlowingTextureMeta;
import software.bernie.geckolib.util.Color;

import javax.annotation.Nullable;
import java.io.IOException;

/**
 * Renders every servant: GeckoLib model + emissive glowmask, flag-driven bone visibility
 * (unveiled eyes, revealed blades, the key of the vault…) and weapon trails sampled from marker bones.
 */
public class ServantRenderer<T extends ServantEntity> extends GeoEntityRenderer<T> {
    private final ServantType type;
    @Nullable private Vec3 trailBase, trailTip;

    public ServantRenderer(EntityRendererProvider.Context ctx, ServantType type) {
        super(ctx, new ServantGeoModel<>(GrailWar.id(type.id)));
        this.type = type;
        addRenderLayer(new AutoGlowingGeoLayer<>(this) {
            @Override
            protected @Nullable RenderType getRenderType(T entity, @Nullable MultiBufferSource buffers) {
                ResourceLocation texture = getTextureResource(entity);
                var resources = Minecraft.getInstance().getResourceManager();
                ResourceLocation mask = texture.withPath(path -> path.replace(".png", "_glowmask.png"));
                if (resources.getResource(mask).isPresent()) return super.getRenderType(entity, buffers);
                var base = resources.getResource(texture).orElse(null);
                try {
                    if (base != null && base.metadata().getSection(GeoGlowingTextureMeta.DESERIALIZER).isPresent()) {
                        return super.getRenderType(entity, buffers);
                    }
                } catch (IOException ignored) {
                    // The base model can still be drawn if a resource pack's glow metadata cannot be read.
                }
                return null;
            }
        });
        float k = type.modelScale();   // models are built at human scale; giants are scaled up
        shadowRadius = type == ServantType.PALE_RIDER ? 1.2f : 0.5f * (k > 1 ? k * 1.4f : 1f);
        if (k != 1f) withScale(k);
    }

    /** Bones whose visibility depends on the servant's state. */
    protected boolean hidden(T e, String bone) {
        String action = e.clientActionName();
        if (type == ServantType.EMIYA && action.equals("skill2") && (bone.equals("weapon_l") || bone.equals("weapon_r"))) {
            return true;
        }
        if (type == ServantType.HASSAN && action.equals("np") && bone.equals("weapon_r")) return true;
        if (type == ServantType.JACK && e.hasFlag(ServantEntity.F_EMPOWERED) && bone.startsWith("weapon_")) return true;
        if (bone.equals("weapon_r") && type == ServantType.ENKIDU) {
            return !action.startsWith("attack") && !"skill1".equals(action);
        }
        if (bone.equals("weapon_r") && type == ServantType.KARNA && action.equals("np")) {
            return e.clientActionTicks() >= 12 && e.clientActionTicks() < 68;
        }
        if (bone.equals("weapon_r") && type == ServantType.LANCELOT_BERSERKER && action.equals("np")) {
            return e.clientActionTicks() < 9;
        }
        if (bone.equals("weapon_r") && type == ServantType.CU_CHULAINN) {
            // the spear has left the hand: it is in flight until it returns to its master
            return "np".equals(action) && e.clientActionTicks() >= 20 && e.clientActionTicks() < 37;
        }
        if (bone.equals("weapon_r") && type == ServantType.RICHARD) {
            // the gifted sword is in flight, then on its way home
            return "np2".equals(action) && e.clientActionTicks() >= 28 && e.clientActionTicks() < 48;
        }
        if (bone.equals("arrow")) {
            // the nocked arrow only shows while he is drawing
            int t = e.clientActionTicks();
            return switch (action) {
                case "attack1" -> t < 2 || t > 8;
                case "attack2" -> t < 3 || t > 10;
                case "skill1" -> t < 2 || t > 10;
                case "skill2" -> t < 8 || t > 13;
                case "np" -> t < 4 || t > 44;
                default -> true;
            };
        }
        return switch (bone) {
            case "sword_blade" -> !e.hasFlag(ServantEntity.F_REVEALED);
            case "air" -> e.hasFlag(ServantEntity.F_REVEALED);
            case "blindfold" -> e.hasFlag(ServantEntity.F_UNVEILED);
            case "eyes_open" -> !e.hasFlag(ServantEntity.F_UNVEILED);
            case "ea" -> (!"np".equals(action) && !"snowfield_clash".equals(action))
                    || e.clientActionTicks() < ("np".equals(action) ? 18 : 13);
            case "dagger" -> !e.hasFlag(ServantEntity.F_REVEALED);
            case "sheath_blade" -> !action.isEmpty() && !"summon".equals(action);
            default -> false;
        };
    }

    @Override
    public void preRender(PoseStack pose, T e, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer,
                          boolean isReRender, float pt, int light, int overlay, int colour) {
        super.preRender(pose, e, model, buffers, buffer, isReRender, pt, light, overlay, colour);
        if (isReRender) return;
        if (type == ServantType.JACK) {
            boolean devil = e.hasFlag(ServantEntity.F_EMPOWERED);
            if (devil) pose.scale(1.42f, 1.42f, 1.42f);
            for (String bone : new String[]{"devil_horns", "devil_shoulders", "devil_claws_r", "devil_claws_l"}) {
                model.getBone(bone).ifPresent(part -> part.setHidden(!devil));
            }
        }
        for (String b : new String[]{"sword_blade", "air", "blindfold", "eyes_open", "ea", "sheath_blade", "dagger", "weapon_r", "weapon_l", "arrow"}) {
            model.getBone(b).ifPresent(bone -> bone.setHidden(hidden(e, b)));
        }
        model.getBone("trail_base").ifPresent(bone -> bone.setTrackingMatrices(true));
        model.getBone("trail_tip").ifPresent(bone -> bone.setTrackingMatrices(true));
        trailBase = trailTip = null;
    }

    @Override
    public void renderRecursively(PoseStack pose, T e, GeoBone bone, RenderType rt, MultiBufferSource buffers, VertexConsumer buffer,
                                  boolean isReRender, float pt, int light, int overlay, int colour) {
        super.renderRecursively(pose, e, bone, rt, buffers, buffer, isReRender, pt, light, overlay, colour);
        if (isReRender || !bone.isTrackingMatrices()) return;
        String n = bone.getName();
        if (n.equals("trail_base") || n.equals("trail_tip")) {
            Vector4f v = bone.getLocalSpaceMatrix().transform(new Vector4f(bone.getPivotX() / 16f, bone.getPivotY() / 16f, bone.getPivotZ() / 16f, 1));
            Vec3 w = e.getPosition(pt).add(v.x, v.y, v.z);
            if (n.equals("trail_base")) trailBase = w;
            else trailTip = w;
        }
    }

    /**
     * Afterimages: while the Servant moves faster than any run (a flash step, a hop, a leap), the places it just passed
     * through are drawn again as fading, glowing copies of the body tinted in its colour.
     */
    private void renderGhosts(T e, float pt, PoseStack pose, MultiBufferSource buffers) {
        if (e.ghosts.isEmpty() || e.hasFlag(ServantEntity.F_STEALTH) || e.deathTime > 0) return;
        double now = e.level().getGameTime() + pt;
        Vec3 here = e.getPosition(pt);
        BakedGeoModel model = getGeoModel().getBakedModel(getGeoModel().getModelResource(e, this));
        RenderType ghost = RenderType.entityTranslucentEmissive(getTextureLocation(e));
        int tint = type.color & 0xFFFFFF;
        int r = (((tint >> 16) & 0xFF) + 255) / 2, g = (((tint >> 8) & 0xFF) + 255) / 2, b = ((tint & 0xFF) + 255) / 2;
        int drawn = 0;
        this.animatable = e;
        try {
            var it = e.ghosts.descendingIterator();
            while (it.hasNext() && drawn < 5) {
                double[] gh = it.next();
                double age = now - gh[4];
                if (age < 0.5 || age > 7) continue;
                float alpha = (float) (0.42 * (1 - age / 7));
                pose.pushPose();
                pose.translate(gh[0] - here.x, gh[1] - here.y, gh[2] - here.z);
                float bodyYaw = net.minecraft.util.Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot);
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(bodyYaw - (float) gh[3]));
                int argb = ((int) (alpha * 255) << 24) | (r << 16) | (g << 8) | b;
                reRender(model, pose, buffers, e, ghost, buffers.getBuffer(ghost), pt, 0xF000F0,
                        net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, argb);
                pose.popPose();
                drawn++;
            }
        } finally {
            this.animatable = null;
        }
    }

    @Override
    public void render(T e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        if (type == ServantType.ENKIDU) {
            int tick = e.clientActionTicks();
            String action = e.clientActionName();
            if ((action.equals("np") && tick >= 28 && tick < 44)
                    || (action.equals("snowfield_clash") && tick >= 38 && tick < 61)) return;
        }
        // possessing in first person: the camera sits inside the servant's head
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player != null && mc.player.getVehicle() == e && mc.options.getCameraType().isFirstPerson()) return;
        super.render(e, yaw, pt, pose, buffers, light);
        String action = e.clientActionName();
        if (trailBase != null && trailTip != null && !action.isEmpty() && !"summon".equals(action) && e.deathTime == 0) {
            int core = e.hasFlag(ServantEntity.F_EMPOWERED) ? 0xFFFF8090 : 0xFFFFFFFF;
            TrailManager.push(e.getId(), trailBase, trailTip, e.level().getGameTime() + pt, trailColor(e), core);
        }
        renderGhosts(e, pt, pose, buffers);
    }

    protected int trailColor(T e) {
        if (type == ServantType.ARTHUR && !e.hasFlag(ServantEntity.F_REVEALED)) return 0xB0D8F0FF;
        return 0xFF000000 | (type.color & 0xFFFFFF);
    }

    @Override
    public Color getRenderColor(T e, float pt, int light) {
        if (type == ServantType.JACK && e.hasFlag(ServantEntity.F_EMPOWERED)) return Color.ofARGB(255, 87, 44, 53);
        if (e.hasFlag(ServantEntity.F_STEALTH)) return Color.ofARGB(80, 255, 255, 255);
        return super.getRenderColor(e, pt, light);
    }

    @Override
    public RenderType getRenderType(T e, ResourceLocation tex, @Nullable MultiBufferSource buffers, float pt) {
        if (e.hasFlag(ServantEntity.F_STEALTH) || e.deathTime > 0) return RenderType.entityTranslucent(tex);
        return super.getRenderType(e, tex, buffers, pt);
    }

    @Override
    protected float getDeathMaxRotation(T e) {
        return 0;
    }
}
