package com.grailwar.client.renderer;

import com.grailwar.GrailWar;
import com.grailwar.entity.misc.SpartoiEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import javax.annotation.Nullable;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class SpartoiRenderer extends GeoEntityRenderer<SpartoiEntity> {
    public SpartoiRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new DefaultedEntityGeoModel<SpartoiEntity>(GrailWar.id("spartoi"), true) {
            @Override
            public ResourceLocation getModelResource(SpartoiEntity entity) {
                return entity.isHetairoi() ? GrailWar.id("geo/entity/hetairoi.geo.json") : super.getModelResource(entity);
            }

            @Override
            public ResourceLocation getTextureResource(SpartoiEntity entity) {
                return entity.isHetairoi() ? GrailWar.id("textures/entity/hetairoi.png") : super.getTextureResource(entity);
            }
        });
        addRenderLayer(new AutoGlowingGeoLayer<SpartoiEntity>(this) {
            @Override
            protected @Nullable RenderType getRenderType(SpartoiEntity entity, @Nullable MultiBufferSource buffers) {
                return entity.isHetairoi() ? null : super.getRenderType(entity, buffers);
            }
        });
        shadowRadius = 0.45f;
    }
}
