package com.grailwar.client.renderer;

import com.grailwar.entity.servant.ServantEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

/**
 * Servant model: the head look is added on top of the animated head pose instead of replacing it,
 * so authored head motion (bows, glances, roars) survives. During actions the animation owns most of the look.
 */
public class ServantGeoModel<T extends ServantEntity> extends DefaultedEntityGeoModel<T> {
    public ServantGeoModel(ResourceLocation id) {
        super(id, false);
    }

    @Override
    public void setCustomAnimations(T animatable, long instanceId, AnimationState<T> state) {
        super.setCustomAnimations(animatable, instanceId, state);
        GeoBone head = getAnimationProcessor().getBone("head");
        if (head == null) return;
        EntityModelData d = state.getData(DataTickets.ENTITY_MODEL_DATA);
        if (d == null) return;
        String action = animatable.clientActionName();
        float k = action.isEmpty() ? 1f : "summon".equals(action) ? 0f : 0.4f;
        head.setRotX(head.getRotX() + Mth.clamp(d.headPitch(), -60, 60) * Mth.DEG_TO_RAD * k);
        head.setRotY(head.getRotY() + Mth.clamp(d.netHeadYaw(), -75, 75) * Mth.DEG_TO_RAD * k);
    }
}
