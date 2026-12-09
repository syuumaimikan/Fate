package com.grailwar.client.vfx;

import com.grailwar.client.render.Draw;
import com.grailwar.client.render.GWRenderTypes;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.Iterator;

/**
 * Weapon trails: renderers push (base, tip) samples of a blade every frame while a servant attacks;
 * the last few ticks of samples are stitched into a fading ribbon.
 */
public final class TrailManager {
    private static final float MAX_AGE = 4.5f;
    private static final Int2ObjectMap<Trail> TRAILS = new Int2ObjectOpenHashMap<>();

    record Sample(Vec3 base, Vec3 tip, float time) {}

    static final class Trail {
        final ArrayDeque<Sample> samples = new ArrayDeque<>();
        int color = 0xFFFFFFFF, core = 0xFFFFFFFF;
        float lastTime;
    }

    public static void push(int entityId, Vec3 base, Vec3 tip, float time, int color, int core) {
        Trail t = TRAILS.computeIfAbsent(entityId, k -> new Trail());
        t.color = color;
        t.core = core;
        Sample last = t.samples.peekLast();
        if (last != null) {
            // a blink/teleport would otherwise stretch one huge ribbon between the old and new position
            if (time < last.time || last.tip.distanceToSqr(tip) > 9 || last.base.distanceToSqr(base) > 9) t.samples.clear();
            else if (time - last.time < 0.2f && last.tip.distanceToSqr(tip) < 0.01) return;
        }
        t.samples.addLast(new Sample(base, tip, time));
        t.lastTime = time;
        while (t.samples.size() > 64) t.samples.pollFirst();
    }

    public static boolean isEmpty() {
        return TRAILS.isEmpty();
    }

    public static void clear() {
        TRAILS.clear();
    }

    static void tick(ClientLevel level) {
        float now = level.getGameTime();
        Iterator<Int2ObjectMap.Entry<Trail>> it = TRAILS.int2ObjectEntrySet().iterator();
        while (it.hasNext()) {
            Trail t = it.next().getValue();
            while (!t.samples.isEmpty() && now - t.samples.peekFirst().time > MAX_AGE + 1) t.samples.pollFirst();
            if (t.samples.isEmpty()) it.remove();
        }
    }

    static void render(VfxManager.Ctx ctx, float pt) {
        if (TRAILS.isEmpty()) return;
        net.minecraft.client.multiplayer.ClientLevel level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) return;
        float now = level.getGameTime() + pt;
        Matrix4f m = ctx.m();
        for (Trail t : TRAILS.values()) {
            if (t.samples.size() < 2) continue;
            VertexConsumer vc = ctx.add(GWRenderTypes.SLASH);
            Sample prev = null;
            for (Sample s : t.samples) {
                if (prev != null) {
                    float a0 = 1 - (now - prev.time) / MAX_AGE, a1 = 1 - (now - s.time) / MAX_AGE;
                    if (a1 > 0) {
                        a0 = Math.max(0, a0);
                        int c0 = Draw.argb(t.color, a0 * a0), c1 = Draw.argb(t.color, a1 * a1);
                        Draw.v(vc, m, prev.tip, a0, 0, c0);
                        Draw.v(vc, m, prev.base, a0, 1, c0);
                        Draw.v(vc, m, s.base, a1, 1, c1);
                        Draw.v(vc, m, s.tip, a1, 0, c1);
                        // bright core near the edge
                        Vec3 pb = prev.tip.lerp(prev.base, 0.3), sb = s.tip.lerp(s.base, 0.3);
                        int k0 = Draw.argb(t.core, a0 * a0 * a0), k1 = Draw.argb(t.core, a1 * a1 * a1);
                        Draw.v(vc, m, prev.tip, a0, 0, k0);
                        Draw.v(vc, m, pb, a0, 1, k0);
                        Draw.v(vc, m, sb, a1, 1, k1);
                        Draw.v(vc, m, s.tip, a1, 0, k1);
                    }
                }
                prev = s;
            }
        }
    }

    private TrailManager() {}
}
