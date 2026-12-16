package com.grailwar.client.renderer;

import net.minecraft.util.Mth;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * Carries a body from one motion into the next. GeckoLib drops a finished technique and shows the stance or the stride
 * beneath it at once; here the difference between the pose last seen and the new one is kept and let go over a few
 * ticks, so nothing ever jumps however a motion is cut short.
 */
public final class PoseBlend {
    private static final float TURN = Mth.TWO_PI;

    /** rotation xyz, position xyz: what was last drawn, and how far that was from the motion that took over. */
    private final Map<String, float[]> shown = new HashMap<>();
    private final Map<String, float[]> carried = new HashMap<>();
    private String playing = "";
    private double since, last = -100;
    private float span;

    /** What the controllers are playing, in the order they overlay one another. */
    static <T extends GeoAnimatable> String[] playing(AnimatableManager<T> manager) {
        String[] out = {"", "", ""};
        int i = 0;
        for (AnimationController<T> c : manager.getAnimationControllers().values()) {
            if (i == out.length) break;
            boolean on = c.getAnimationState() != AnimationController.State.STOPPED && c.getCurrentAnimation() != null;
            out[i++] = on ? c.getCurrentAnimation().animation().name() : "";
        }
        return out;
    }

    void apply(Collection<GeoBone> bones, String[] motions, double now) {
        String key = motions[0] + '|' + motions[1] + '|' + motions[2];
        boolean fresh = now - last > 10 || now < last;
        if (fresh) {
            carried.clear();
            playing = key;
        } else if (!key.equals(playing)) {
            // quick into a technique, easy out of it and between one gait and another
            String was = playing.substring(playing.lastIndexOf('|') + 1);
            span = !motions[2].isEmpty() ? (was.isEmpty() ? 2.5f : 3.5f) : !motions[1].isEmpty() ? 2 : was.isEmpty() ? 5 : 6;
            since = last;
            playing = key;
            for (GeoBone bone : bones) {
                float[] old = shown.get(bone.getName());
                if (old == null) continue;
                float[] c = carried.computeIfAbsent(bone.getName(), n -> new float[6]);
                c[0] = turn(old[0] - bone.getRotX());
                c[1] = turn(old[1] - bone.getRotY());
                c[2] = turn(old[2] - bone.getRotZ());
                c[3] = old[3] - bone.getPosX();
                c[4] = old[4] - bone.getPosY();
                c[5] = old[5] - bone.getPosZ();
            }
        }
        last = now;
        float u = span <= 0 ? 1 : (float) Math.min(1, (now - since) / span);
        float k = (1 - u) * (1 - u) * (1 + (motions[2].isEmpty() ? 2 * u : 0.6f * u));
        for (GeoBone bone : bones) {
            if (bone.getName().equals("head_tracking")) continue;
            float[] c = carried.get(bone.getName());
            if (c != null && u < 1) {
                bone.setRotX(bone.getRotX() + c[0] * k);
                bone.setRotY(bone.getRotY() + c[1] * k);
                bone.setRotZ(bone.getRotZ() + c[2] * k);
                bone.setPosX(bone.getPosX() + c[3] * k);
                bone.setPosY(bone.getPosY() + c[4] * k);
                bone.setPosZ(bone.getPosZ() + c[5] * k);
                // the bones are shared by every Servant of the type: leave no mark that they were moved
                bone.resetStateChanges();
            }
            float[] s = shown.computeIfAbsent(bone.getName(), n -> new float[6]);
            s[0] = bone.getRotX();
            s[1] = bone.getRotY();
            s[2] = bone.getRotZ();
            s[3] = bone.getPosX();
            s[4] = bone.getPosY();
            s[5] = bone.getPosZ();
        }
        if (u >= 1) carried.clear();
    }

    /** The short way round. */
    private static float turn(float a) {
        a %= TURN;
        return a > Mth.PI ? a - TURN : a < -Mth.PI ? a + TURN : a;
    }
}
