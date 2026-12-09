package com.grailwar.client.renderer;

import com.grailwar.GrailWar;
import com.grailwar.entity.misc.PhantomEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

import javax.annotation.Nullable;

/** Heroic phantoms: per-variant GeckoLib model, drawn as tinted, translucent, self-lit apparitions. */
public class PhantomRenderer extends GeoEntityRenderer<PhantomEntity> {
    public PhantomRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model());
        shadowRadius = 0.0f;
        // an additive second pass in the phantom's colour: the apparition glows from within
        addRenderLayer(new GeoRenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, PhantomEntity e, BakedGeoModel model, RenderType rt, MultiBufferSource buffers,
                               VertexConsumer buffer, float pt, int light, int overlay) {
                float k = e.fade(pt) * 0.4f;
                if (k <= 0.01f) return;
                int c = e.color();
                int argb = 0xFF000000 | ((int) (((c >> 16) & 0xFF) * k) << 16) | ((int) (((c >> 8) & 0xFF) * k) << 8) | (int) ((c & 0xFF) * k);
                RenderType glow = RenderType.eyes(getTextureResource(e));
                getRenderer().reRender(model, pose, buffers, e, glow, buffers.getBuffer(glow), pt, 0xF000F0, overlay, argb);
            }
        });
    }

    static final class Model extends GeoModel<PhantomEntity> {
        private static String name(PhantomEntity e) {
            int v = e.variant();
            return PhantomEntity.MODELS[v >= 0 && v < PhantomEntity.MODELS.length ? v : 0];
        }

        @Override
        public ResourceLocation getModelResource(PhantomEntity e) {
            return GrailWar.id("geo/entity/" + name(e) + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(PhantomEntity e) {
            return GrailWar.id("textures/entity/" + name(e) + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(PhantomEntity e) {
            return GrailWar.id("animations/entity/" + name(e) + ".animation.json");
        }
    }

    @Override
    public void render(PhantomEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        if (e.fade(pt) <= 0.01f) return;
        super.render(e, yaw, pt, pose, buffers, 0xF000F0);
    }

    @Override
    public Color getRenderColor(PhantomEntity e, float pt, int light) {
        int c = e.color();
        // tint toward the phantom's colour, keeping some of the painted detail
        int r = 90 + (((c >> 16) & 0xFF) * 165 / 255), g = 90 + (((c >> 8) & 0xFF) * 165 / 255), b = 90 + ((c & 0xFF) * 165 / 255);
        return Color.ofARGB((int) (170 * e.fade(pt)), r, g, b);
    }

    @Override
    public RenderType getRenderType(PhantomEntity e, ResourceLocation tex, @Nullable MultiBufferSource buffers, float pt) {
        return RenderType.entityTranslucentEmissive(tex);
    }
}
