package com.grailwar.client.renderer;

import com.grailwar.GrailWar;
import com.grailwar.entity.misc.MahoyoConstruct;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

import javax.annotation.Nullable;

public final class MahoyoConstructRenderer extends GeoEntityRenderer<MahoyoConstruct> {
    public MahoyoConstructRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = 0.32f;
        addRenderLayer(new AutoGlowingGeoLayer<>(this) {
            @Override
            protected @Nullable RenderType getRenderType(MahoyoConstruct entity, @Nullable MultiBufferSource buffers) {
                ResourceLocation mask = getTextureResource(entity).withPath(path -> path.replace(".png", "_glowmask.png"));
                return Minecraft.getInstance().getResourceManager().getResource(mask).isPresent() ? super.getRenderType(entity, buffers) : null;
            }
        });
    }

    private static final class Model extends GeoModel<MahoyoConstruct> {
        @Override
        public ResourceLocation getModelResource(MahoyoConstruct entity) {
            String name = entity.form() == MahoyoConstruct.Form.DOLL ? "aoko" : entity.form().id;
            return GrailWar.id("geo/entity/" + name + ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(MahoyoConstruct entity) {
            return GrailWar.id("textures/entity/" + entity.form().id + ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(MahoyoConstruct entity) {
            String name = entity.form() == MahoyoConstruct.Form.DOLL ? "aoko" : "mahoyo_construct";
            return GrailWar.id("animations/entity/" + name + ".animation.json");
        }
    }
}
