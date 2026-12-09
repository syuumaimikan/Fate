package com.grailwar.client.renderer;

import com.grailwar.GrailWar;
import com.grailwar.entity.misc.SpartoiEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class SpartoiRenderer extends GeoEntityRenderer<SpartoiEntity> {
    public SpartoiRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new DefaultedEntityGeoModel<>(GrailWar.id("spartoi"), true));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        shadowRadius = 0.45f;
    }
}
