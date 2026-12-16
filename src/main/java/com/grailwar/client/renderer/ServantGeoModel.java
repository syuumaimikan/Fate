package com.grailwar.client.renderer;

import com.grailwar.GrailWar;
import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

/**
 * Look tracking owns its own pivot. Authored poses remain on the child head bone.
 */
public class ServantGeoModel<T extends ServantEntity> extends DefaultedEntityGeoModel<T> {
    private final ResourceLocation voxelModel;
    private Boolean hasVoxels;

    public ServantGeoModel(ResourceLocation id) {
        super(id, false);
        this.voxelModel = id.withPath(p -> "geo/entity/voxel/" + p + ".geo.json");
    }

    /** The model with its hair and outer layer built from voxels, when there is one and it is switched on. */
    @Override
    public ResourceLocation getModelResource(T animatable, @javax.annotation.Nullable software.bernie.geckolib.renderer.GeoRenderer<T> renderer) {
        ResourceLocation flat = super.getModelResource(animatable, renderer);
        if (!com.grailwar.GWConfig.VOXEL_MODELS.get()) return flat;
        if (hasVoxels == null) {
            hasVoxels = net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(voxelModel).isPresent();
        }
        return hasVoxels ? voxelModel : flat;
    }

    @Override
    public ResourceLocation getTextureResource(T animatable) {
        if (animatable.servantType() == ServantType.MORDRED && !animatable.hasFlag(ServantEntity.F_MORDRED_UNHELMED)) {
            return GrailWar.id("textures/entity/mordred_helmet.png");
        }
        if (animatable.servantType() == ServantType.KARNA && animatable.hasFlag(ServantEntity.F_KARNA_ARMOR_LOST)) {
            return GrailWar.id("textures/entity/karna_unarmored.png");
        }
        if (animatable.servantType() == ServantType.AOKO) {
            boolean fifth = animatable.hasFlag(ServantEntity.F_AOKO_SUPER);
            String action = animatable.clientActionName();
            boolean crest = action.equals("skill1") || action.equals("skill3") || action.equals("np") || action.equals("np_starbow") || action.equals("park_shot");
            if (fifth || crest) return GrailWar.id("textures/entity/aoko" + (fifth ? "_fifth" : "") + (crest ? "_crest" : "") + ".png");
        }
        return super.getTextureResource(animatable);
    }

    @Override
    public void setCustomAnimations(T animatable, long instanceId, AnimationState<T> state) {
        super.setCustomAnimations(animatable, instanceId, state);
        var manager = animatable.getAnimatableInstanceCache().<T>getManagerForId(instanceId);
        if (!(animatable.poseMemory instanceof PoseBlend)) animatable.poseMemory = new PoseBlend();
        ((PoseBlend) animatable.poseMemory).apply(getAnimationProcessor().getRegisteredBones(), PoseBlend.playing(manager), manager.getLastUpdateTime());
        GeoBone head = getAnimationProcessor().getBone("head_tracking");
        if (head == null) return;
        EntityModelData d = state.getData(DataTickets.ENTITY_MODEL_DATA);
        if (d == null) return;
        String action = animatable.clientActionName();
        float yaw = Mth.wrapDegrees(d.netHeadYaw());
        float range = state.isMoving() ? 21 : 42;
        float tracking = action.isEmpty() ? 1 : "summon".equals(action) ? 0 : 0.3f;
        // Fade a behind-the-back target out before the yaw crosses the wrap point.
        float weight = tracking * Mth.clamp((130 - Math.abs(yaw)) / 70, 0, 1);
        head.setRotX(Mth.clamp(d.headPitch(), -24, 24) * Mth.DEG_TO_RAD * weight);
        head.setRotY(Mth.clamp(yaw, -range, range) * Mth.DEG_TO_RAD * weight);
    }
}
