package com.grailwar.client;

import com.grailwar.vfx.CastPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

/** The casting poses playing on players right now, laid over the arms after vanilla has posed them. */
public final class CastPoses {
    private record Playing(int pose, int start, int life) {}

    private static final Map<Integer, Playing> PLAYING = new HashMap<>();

    private CastPoses() {}

    public static void start(int entityId, int pose, int life) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        Entity e = level.getEntity(entityId);
        if (!(e instanceof Player)) return;
        PLAYING.keySet().removeIf(id -> level.getEntity(id) == null);
        PLAYING.put(entityId, new Playing(pose, e.tickCount, Math.max(2, life)));
    }

    public static void clear() {
        PLAYING.clear();
    }

    /** Called at the end of HumanoidModel.setupAnim: blends the arms towards the pose being played, if any. */
    public static void apply(HumanoidModel<?> m, LivingEntity e, float ageInTicks) {
        if (!(e instanceof Player) || PLAYING.isEmpty()) return;
        Playing p = PLAYING.get(e.getId());
        if (p == null) return;
        float age = ageInTicks - p.start;
        if (age > p.life) {
            PLAYING.remove(e.getId());
            return;
        }
        // the first-person hand is posed with an age of zero: leave it alone
        if (age < 0) return;
        // ease in over two ticks and out over the last four
        float w = Mth.clamp(Math.min(age / 2f, (p.life - age) / 4f), 0f, 1f);
        float f = age / p.life;
        ModelPart r = m.rightArm, l = m.leftArm;
        switch (p.pose) {
            case CastPose.POINT -> {
                // the finger follows the eyes; a little kick as the shot leaves it
                float kick = age < 3 ? 0.35f * (1 - age / 3f) : 0;
                set(r, m.head.xRot - Mth.HALF_PI - kick, m.head.yRot, 0, w);
                set(l, 0.25f, 0.1f, 0.1f, w * 0.6f);
            }
            case CastPose.THROW -> {
                // overhead and back, then flung forward and down
                float x = f < 0.35f ? Mth.lerp(f / 0.35f, 0f, -2.9f)
                        : f < 0.65f ? Mth.lerp((f - 0.35f) / 0.3f, -2.9f, -0.7f) : -0.7f;
                set(r, x, m.head.yRot * 0.5f, 0.1f, w);
                set(l, f < 0.5f ? -0.9f : 0.3f, 0.3f, 0, w * 0.7f);
            }
            case CastPose.CHANT -> {
                float bob = 0.05f * Mth.sin(ageInTicks * 0.3f);
                set(r, -1.35f + bob, -0.32f, 0, w);
                set(l, -1.35f - bob, 0.32f, 0, w);
            }
            case CastPose.RAISE -> {
                // fists drawn to the chest, the circuits lit
                set(r, -1.15f, -0.55f, 0.15f, w);
                set(l, -1.05f, 0.55f, -0.15f, w);
            }
            case CastPose.SLASH -> {
                float s = ageInTicks * 2.4f;
                set(r, -1.0f + 1.1f * Mth.sin(s), 0.6f * Mth.cos(s), 0, w);
                set(l, -0.5f, 0.4f, 0, w * 0.7f);
            }
            case CastPose.STRIKE -> {
                float out = Mth.clamp(age / 2f, 0f, 1f);
                set(r, Mth.lerp(out, -0.4f, -Mth.HALF_PI), -0.15f, 0, w);
                set(l, 0.5f, 0.2f, 0, w);
                m.body.yRot = Mth.lerp(w, m.body.yRot, -0.3f * out);
            }
            case CastPose.EYES -> set(l, -2.05f, 0.55f, -0.1f, w);
            case CastPose.SPREAD -> {
                float rise = Mth.clamp(age / 4f, 0f, 1f);
                set(r, -0.25f, 0, 1.25f * rise, w);
                set(l, -0.25f, 0, -1.25f * rise, w);
            }
            default -> {
            }
        }
    }

    private static void set(ModelPart part, float x, float y, float z, float w) {
        part.xRot = Mth.lerp(w, part.xRot, x);
        part.yRot = Mth.lerp(w, part.yRot, y);
        part.zRot = Mth.lerp(w, part.zRot, z);
    }
}
