package com.grailwar.client.vfx;

import com.grailwar.client.render.Draw;
import net.minecraft.util.RandomSource;
import net.minecraft.core.BlockPos;
import net.minecraft.client.Minecraft;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Block;
import com.grailwar.client.render.GWRenderTypes;
import com.grailwar.net.VfxPayload;
import com.grailwar.vfx.VfxMath;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import static com.grailwar.client.render.Draw.*;

/**
 * Large-scale world effects used by the Noble Phantasm staging: anamorphic flares, the sun wheel, pillars from the
 * sky, shock rings, lifted debris, molten ground, the projection grid, the sweeping fire line, rivers of light,
 * the cross of light and the treasury lattice.
 */
final class PhantasmFx {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private PhantasmFx() {}

    private static Vec3 flat(Vec3 v, Vec3 fallback) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1e-6 ? fallback : f.normalize();
    }

    private static int mix(int a, int b, float t) {
        t = Mth.clamp(t, 0, 1);
        int aa = (a >>> 24), ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int ba = (b >>> 24), br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    /** Six shaded faces of a tumbling block of rock. */
    private static void chunk(VertexConsumer out, Matrix4f m, Vec3 c, double size, double spinA, double spinB, int color) {
        Vec3 x = new Vec3(Math.cos(spinA), Math.sin(spinB) * 0.3, Math.sin(spinA)).normalize().scale(size);
        Vec3 y = new Vec3(-Math.sin(spinA) * Math.sin(spinB), Math.cos(spinB), Math.cos(spinA) * Math.sin(spinB)).normalize();
        y = y.subtract(x.normalize().scale(y.dot(x.normalize()))).normalize().scale(size * 0.8);
        Vec3 z = x.normalize().cross(y.normalize()).scale(size * 0.9);
        Vec3[][] faces = {{x, y, z}, {x.reverse(), y, z.reverse()}, {y, z, x}, {y.reverse(), z, x.reverse()}, {z, x, y}, {z.reverse(), x, y.reverse()}};
        float[] shade = {1f, 0.62f, 1.08f, 0.45f, 0.82f, 0.7f};
        for (int i = 0; i < 6; i++) {
            Vec3 n = faces[i][0], a = faces[i][1], b = faces[i][2];
            int r = Mth.clamp((int) (((color >> 16) & 0xFF) * shade[i]), 0, 255);
            int g = Mth.clamp((int) (((color >> 8) & 0xFF) * shade[i]), 0, 255);
            int bl = Mth.clamp((int) ((color & 0xFF) * shade[i]), 0, 255);
            quad(out, m, c.add(n), a, b, 0xFF000000 | (r << 16) | (g << 8) | bl, 0.1f + i * 0.13f, 0.1f, 0.22f + i * 0.13f, 0.3f);
        }
    }

    // ===================================================================== anamorphic lens streak
    /** pos (follow) · a=length · color=streak tint · color2=core */
    static final class LensStreak extends Effects.Effect {
        LensStreak(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float k = Math.min(Mth.clamp(time / 2.5f, 0, 1), Mth.clamp((life - time) / (life * 0.7f), 0, 1));
            if (k < 0.01f) return;
            Vec3 c = origin(pt);
            float len = p.a() * (0.65f + 0.35f * easeOut(time / 6f));
            Matrix4f m = ctx.m();
            VertexConsumer glow = ctx.top(GWRenderTypes.GLOW);
            quad(glow, m, c, camRight.scale(len), camUp.scale(len * 0.045f), argb(p.color(), k * 0.85f));
            quad(glow, m, c, camRight.scale(len * 0.55f), camUp.scale(len * 0.016f), argb(p.color2(), k));
            quad(glow, m, c, camRight.scale(len * 0.18f), camUp.scale(len * 0.18f), argb(p.color2(), k * 0.9f));
            quad(glow, m, c, camRight.scale(len * 0.02f), camUp.scale(len * 0.32f), argb(p.color(), k * 0.55f));
            // two faint ghosts drifting along the streak
            for (int i = -1; i <= 1; i += 2) {
                Vec3 ghost = c.add(camRight.scale(i * len * 0.42f));
                quad(glow, m, ghost, camRight.scale(len * 0.05f), camUp.scale(len * 0.05f), argb(p.color(), k * 0.35f));
            }
        }
    }

    // ===================================================================== sun wheel
    /** pos=center (follow) · dir=plane normal · a=radius · color=gold · color2=flame */
    static final class SunWheel extends Effects.Effect {
        SunWheel(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float grow = easeOut(time / 16f);
            float fade = Mth.clamp((life - time) / 14f, 0, 1);
            float k = grow * fade;
            if (k < 0.01f) return;
            Vec3 c = origin(pt);
            Vec3[] basis = VfxMath.basis(normal());
            Vec3 e1 = basis[0], e2 = basis[1];
            float r = p.a() * (0.4f + 0.6f * grow);
            double spin = time * 0.022;
            Matrix4f m = ctx.m();
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            int gold = argb(p.color(), k * 0.9f), flame = argb(p.color2(), k * 0.75f), white = argb(0xFFFFF6D8, k);
            ring(light, m, c, e1, e2, r * 0.93f, r, 72, gold, argb(p.color2(), k * 0.3f));
            ring(light, m, c, e1, e2, r * 0.70f, r * 0.75f, 64, white, gold);
            ring(light, m, c, e1, e2, r * 0.22f, r * 0.30f, 48, white, gold);
            for (int i = 0; i < 16; i++) {
                double a = spin + i * Math.PI / 8;
                Vec3 d = e1.scale(Math.cos(a)).add(e2.scale(Math.sin(a)));
                ribbon(light, m, c.add(d.scale(r * 0.27f)), c.add(d.scale(r * 0.93f)), r * 0.035f, r * 0.02f, 0, 1, white, gold);
                // flame tongues beyond the rim, alternating long and short, flickering
                double flick = 0.85 + 0.15 * Math.sin(time * 0.6 + i * 1.7);
                double outer = (i % 2 == 0 ? 1.55 : 1.28) * flick;
                double half = Math.PI / 16 * 0.72;
                Vec3 left = e1.scale(Math.cos(a - half)).add(e2.scale(Math.sin(a - half)));
                Vec3 right = e1.scale(Math.cos(a + half)).add(e2.scale(Math.sin(a + half)));
                Vec3 base = c.add(d.scale(r));
                Vec3 tip = c.add(d.scale(r * outer));
                v(light, m, c.add(left.scale(r)), 0, 0, flame);
                v(light, m, c.add(right.scale(r)), 1, 0, flame);
                v(light, m, tip, 1, 1, argb(p.color2(), 0));
                v(light, m, base, 0, 1, flame);
            }
            // a sun disc at the hub
            VertexConsumer glow = ctx.add(GWRenderTypes.GLOW);
            quad(glow, m, c, e1.scale(r * 0.42f), e2.scale(r * 0.42f), white);
            quad(glow, m, c, e1.scale(r * 1.9f), e2.scale(r * 1.9f), argb(p.color2(), k * 0.35f));
            // swirling golden arcs sweeping around the wheel
            light = ctx.add(GWRenderTypes.BEAM);
            for (int arc = 0; arc < 3; arc++) {
                double start = -spin * 2.4 + arc * Math.PI * 2 / 3;
                double radius = r * (1.15 + arc * 0.16);
                Vec3 prev = null;
                for (int s = 0; s <= 18; s++) {
                    double a = start + s * 0.075;
                    Vec3 pnt = c.add(e1.scale(Math.cos(a) * radius)).add(e2.scale(Math.sin(a) * radius))
                            .add(normal().scale(Math.sin(a * 2 + arc) * r * 0.12));
                    if (prev != null) ribbon(light, m, prev, pnt, r * 0.06f * (s / 18f), r * 0.06f * ((s + 1) / 18f), 0, 1,
                            argb(p.color(), k * 0.2f * s / 18f), argb(0xFFFFF0C0, k * 0.85f * s / 18f));
                    prev = pnt;
                }
            }
        }
    }

    // ===================================================================== pillar from the sky
    /** pos=ground · a=radius · b=height · color=outer · color2=core · variant 0 descending judgement, 1 thin standing */
    static final class SkyPillar extends Effects.Effect {
        SkyPillar(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            boolean thin = p.variant() == 1;
            float descend = thin ? easeOut(time / 10f) : easeOut(time / 5f);
            float fade = Mth.clamp((life - time) / (thin ? 10f : 16f), 0, 1);
            float pulse = 1 + 0.08f * Mth.sin(time * 1.3f);
            float radius = p.a() * pulse * (thin ? 1 : (0.55f + 0.45f * fade));
            float height = p.b() > 0 ? p.b() : 120;
            Vec3 base = origin(pt);
            Vec3 top = base.add(0, height, 0);
            Vec3 bottom = top.add(0, -height * descend, 0);
            Matrix4f m = ctx.m();
            VertexConsumer beam = ctx.add(GWRenderTypes.BEAM);
            float scroll = -time * 0.09f;
            cylinder(beam, m, bottom, top.subtract(bottom), radius * 1.9f, radius * 2.6f, 20, scroll, scroll + 3,
                    argb(p.color(), fade * 0.35f), argb(p.color(), 0), 2);
            cylinder(beam, m, bottom, top.subtract(bottom), radius, radius * 1.2f, 20, scroll * 1.4f, scroll * 1.4f + 4,
                    argb(p.color(), fade * 0.8f), argb(p.color(), fade * 0.25f), 3);
            cylinder(beam, m, bottom, top.subtract(bottom), radius * 0.42f, radius * 0.5f, 16, scroll * 2, scroll * 2 + 5,
                    argb(p.color2(), fade), argb(p.color2(), fade * 0.5f), 2);
            if (thin || descend < 0.98f) return;
            float after = time - 5;
            float spread = easeOut(after / 18f);
            VertexConsumer ground = ctx.add(GWRenderTypes.SHOCKWAVE);
            Vec3 floor = base.add(0, 0.06, 0);
            ring(ground, m, floor, new Vec3(1, 0, 0), new Vec3(0, 0, 1), radius * (1 + spread * 6), radius * (1.6f + spread * 9),
                    64, argb(p.color2(), fade * (1 - spread) * 0.9f), argb(p.color(), 0));
            VertexConsumer rays = ctx.add(GWRenderTypes.BEAM);
            for (int i = 0; i < 28; i++) {
                double a = i * 2.399963 + seed % 7;
                Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
                double len = radius * (3 + (i % 5) * 1.3) * (0.5 + spread);
                ribbon(rays, m, floor.add(d.scale(radius * 0.8)), floor.add(d.scale(len)), radius * 0.22f, 0.02f, 0, 1,
                        argb(p.color2(), fade * 0.9f), argb(p.color(), 0));
            }
            VertexConsumer glow = ctx.top(GWRenderTypes.GLOW);
            quad(glow, m, base.add(0, radius * 0.5, 0), camRight.scale(radius * 5), camUp.scale(radius * 5), argb(p.color2(), fade * 0.6f));
            quad(glow, m, base.add(0, radius * 0.5, 0), camRight.scale(radius * 14), camUp.scale(radius * 0.5), argb(p.color(), fade * 0.7f));
        }
    }

    // ===================================================================== shock rings along an axis
    /** pos=origin · dir=axis (length = reach) · a=max radius · b=ring count · color · color2 */
    static final class MachRings extends Effects.Effect {
        MachRings(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            Vec3 o = origin(pt);
            Vec3 axis = dir.lengthSqr() < 1e-6 ? UP : dir;
            Vec3 n = axis.normalize();
            Vec3[] basis = VfxMath.basis(n);
            int count = Math.max(1, (int) p.b());
            Matrix4f m = ctx.m();
            VertexConsumer out = ctx.add(GWRenderTypes.SHOCKWAVE);
            float span = life * 0.55f;
            for (int i = 0; i < count; i++) {
                float born = i * span / count;
                float local = (time - born) / (life - born);
                if (local <= 0 || local >= 1) continue;
                float grow = easeOut(local);
                float alpha = (1 - local) * (1 - local);
                Vec3 c = o.add(axis.scale((i + 0.5) / count));
                float r = p.a() * (0.25f + 0.75f * grow) * (0.7f + 0.3f * i / count);
                ring(out, m, c, basis[0], basis[1], r * 0.72f, r, 56, argb(p.color2(), alpha * 0.9f), argb(p.color(), 0));
                ring(out, m, c.add(n.scale(-r * 0.12)), basis[0], basis[1], r * 0.9f, r * 1.12f, 56,
                        argb(p.color(), alpha * 0.5f), argb(p.color(), 0));
            }
        }
    }

    // ===================================================================== lifted debris
    /** pos=center · a=radius · b=count · color=rock · color2=underglow */
    static final class DebrisLift extends Effects.Effect {
        DebrisLift(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float fade = Mth.clamp((life - time) / 14f, 0, 1);
            int count = Math.max(4, (int) p.b());
            Vec3 c = origin(pt);
            Matrix4f m = ctx.m();
            VertexConsumer rock = ctx.solid(GWRenderTypes.ROCK);
            for (int i = 0; i < count; i++) {
                double a = i * 2.399963 + (seed & 31);
                double dist = Math.sqrt((i + 0.5) / count) * p.a();
                float start = (i % 9) * 1.1f;
                float rise = Math.max(0, time - start);
                double height = 0.2 + Math.min(rise * (0.12 + (i % 5) * 0.035), 14 + (i % 7) * 2.5);
                double size = (0.1 + (i % 4) * 0.075 + (i % 11 == 0 ? 0.22 : 0)) * (0.35 + 0.65 * fade);
                if (size < 0.04) continue;
                Vec3 at = c.add(Math.cos(a) * dist, height, Math.sin(a) * dist);
                chunk(rock, m, at, size, a + time * 0.05 * (1 + i % 3), time * 0.04 + i, p.color());
            }
            VertexConsumer glow = ctx.add(GWRenderTypes.GLOW);
            for (int i = 0; i < count; i += 2) {
                double a = i * 2.399963 + (seed & 31);
                double dist = Math.sqrt((i + 0.5) / count) * p.a();
                float rise = Math.max(0, time - (i % 9) * 1.1f);
                double height = 0.2 + Math.min(rise * (0.12 + (i % 5) * 0.035), 14 + (i % 7) * 2.5);
                Vec3 at = c.add(Math.cos(a) * dist, height - 0.25, Math.sin(a) * dist);
                billboard(glow, m, at, 0.55f, 0, argb(p.color2(), fade * 0.45f));
            }
        }
    }

    // ===================================================================== Aoko's clock of the Fifth Magic
    /**
     * pos=center · dir=face normal · a=radius · b=backward turns · color=rim · color2=core. A vast dial of light whose
     * hands race backwards and then slow to a stop, ringed by hour marks and a turning band of runes: time itself
     * being wound back for the Blue.
     */
    /**
     * Aoko's Magic Crest waking on her right arm: printed-circuit traces light up from shoulder to hand with pulses
     * racing down them, three glyph rings turn round the forearm and the hand burns with blue.
     */
    static final class MagicCrest extends Effects.Effect {
        MagicCrest(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            if (follow == null || follow.isRemoved()) return;
            float time = time(pt);
            float k = Mth.clamp(time / 3f, 0, 1) * Mth.clamp((life - time) / 6f, 0, 1);
            if (k < 0.01f) return;
            float yaw = Mth.rotLerp(pt, follow.yRotO, follow.getYRot());
            Vec3 f = Vec3.directionFromRotation(0, yaw), r = new Vec3(-f.z, 0, f.x);
            Vec3 base = follow.getPosition(pt);
            double s = p.a() > 0 ? p.a() : 1;
            Vec3 shoulder = base.add(r.scale(0.36 * s)).add(0, 1.42 * s, 0);
            Vec3 hand = p.variant() == 1 ? shoulder.add(0, -0.64 * s, 0).add(f.scale(0.08 * s))
                    : base.add(r.scale(0.31 * s)).add(0, 1.38 * s, 0).add(f.scale(0.66 * s));
            Vec3 axis = hand.subtract(shoulder);
            double len = axis.length();
            if (len < 1e-4) return;
            Vec3 dir = axis.scale(1 / len);
            Vec3[] b = VfxMath.basis(dir);
            Matrix4f m = ctx.m();
            int trace = argb(p.color(), k * 0.9f), hot = argb(p.color2(), k);
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            double rad = 0.135 * s;
            for (int line = 0; line < 6; line++) {
                double a0 = line * Math.PI / 3;
                Vec3 prev = null;
                for (int seg = 0; seg <= 8; seg++) {
                    // each trace steps sideways every other pair of segments, like a printed circuit
                    double a = a0 + ((seg / 2) % 2 == 0 ? 0 : 0.36);
                    Vec3 at = shoulder.add(dir.scale(len * seg / 8.0)).add(b[0].scale(Math.cos(a) * rad)).add(b[1].scale(Math.sin(a) * rad));
                    if (prev != null) ribbon(light, m, prev, at, (float) (0.022 * s), (float) (0.022 * s), 0, 1, trace, trace);
                    prev = at;
                }
            }
            VertexConsumer flare = ctx.add(GWRenderTypes.FLARE);
            for (int i = 0; i < 3; i++) {
                double t = (time * 0.12 + i / 3.0) % 1.0;
                billboard(flare, m, shoulder.add(dir.scale(len * t)), (float) (0.3 * s), 0, argb(p.color2(), k * 0.9f));
            }
            billboard(flare, m, hand, (float) (0.55 * s), time * 0.1f, hot);
            VertexConsumer runes = ctx.add(GWRenderTypes.CIRCLES[2]);
            for (int i = 0; i < 3; i++) {
                Vec3 at = shoulder.add(dir.scale(len * (0.42 + i * 0.24)));
                double spin = time * (0.09 + i * 0.03) * (i % 2 == 0 ? 1 : -1);
                Vec3 e1 = b[0].scale(Math.cos(spin)).add(b[1].scale(Math.sin(spin)));
                Vec3 e2 = dir.cross(e1);
                double sz = (0.22 + i * 0.06) * s;
                quad(runes, m, at, e1.scale(sz), e2.scale(sz), argb(p.color(), k * 0.85f));
            }
            billboard(ctx.add(GWRenderTypes.GLOW), m, hand, (float) (0.9 * s), 0, argb(p.color(), k * 0.6f));
        }
    }

    /**
     * Diddle Diddle, the blue glass cat bell: a jingle bell of glass swinging in the air with its loop, rim and slot
     * catching the light, a ring of sound spreading over the ground at the top of every swing.
     */
    static final class GlassBell extends Effects.Effect {
        GlassBell(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float k = easeOut(Mth.clamp(time / 6f, 0, 1)) * Mth.clamp((life - time) / 10f, 0, 1);
            if (k < 0.01f) return;
            float r = p.a() > 0 ? p.a() : 0.8f;
            Vec3 pivot = origin(pt).add(0, r * 2.2, 0);
            double swing = Math.sin(time * 0.35) * 0.45;
            // the bell hangs from a pivot above and swings about the world z axis
            Vec3 up = new Vec3(Math.sin(swing), Math.cos(swing), 0), ex = new Vec3(Math.cos(swing), -Math.sin(swing), 0), ez = new Vec3(0, 0, 1);
            Vec3 c = pivot.subtract(up.scale(r * 2.2));
            Matrix4f m = ctx.m();
            float whole = Mth.clamp((life - 12 - time) / 2f, 0, 1);
            int glass = argb(p.color(), k * 0.75f * whole), glint = argb(p.color2(), k * whole), faint = argb(p.color(), k * 0.25f * whole);
            VertexConsumer fill = ctx.add(GWRenderTypes.GLOW);
            billboard(fill, m, c, r * 2.8f, 0, argb(p.color(), k * 0.45f * whole));
            billboard(fill, m, c.add(up.scale(r * 0.45)).add(ex.scale(-r * 0.4)), r * 0.7f, 0, argb(p.color2(), k * 0.6f * whole));
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            // the glass sphere as latitude and longitude rings
            for (int lat = 1; lat < 6; lat++) {
                double th = lat * Math.PI / 6;
                Vec3 cc = c.add(up.scale(Math.cos(th) * r));
                float rr = (float) (Math.sin(th) * r);
                ring(light, m, cc, ex, ez, rr * 0.97f, rr, 48, lat == 4 ? glint : glass, lat == 4 ? glint : faint);
            }
            for (int lon = 0; lon < 6; lon++) {
                double ph = lon * Math.PI / 6;
                Vec3 e1 = ex.scale(Math.cos(ph)).add(ez.scale(Math.sin(ph)));
                ring(light, m, c, e1, up, r * 0.98f, r, 48, glass, faint);
            }
            // the slot across the bottom and the loop on top
            ribbon(light, m, c.subtract(up.scale(r * 0.25)).add(ex.scale(-r * 0.75)), c.subtract(up.scale(r * 0.25)).add(ex.scale(r * 0.75)),
                    r * 0.09f, r * 0.09f, 0, 1, glint, glint);
            ribbon(light, m, c.subtract(up.scale(r * 0.25)), c.subtract(up.scale(r * 0.98)), r * 0.07f, r * 0.04f, 0, 1, glint, glass);
            ring(light, m, c.add(up.scale(r * 1.18)), ex, up, r * 0.18f, r * 0.26f, 24, glint, glass);
            ribbon(light, m, c.add(up.scale(r * 1.4)), pivot, r * 0.03f, r * 0.03f, 0, 1, faint, faint);
            // the bell is good for one ringing: in its last moments it bursts into glass
            float shatter = time - (life - 12);
            if (shatter > 0) {
                RandomSource random = RandomSource.create(seed);
                VertexConsumer shards = ctx.add(GWRenderTypes.BEAM);
                for (int i = 0; i < 26; i++) {
                    Vec3 d = new Vec3(random.nextFloat() - 0.5, random.nextFloat() * 0.8 - 0.2, random.nextFloat() - 0.5).normalize();
                    Vec3 at = c.add(d.scale(r * (1 + shatter * 0.35))).add(0, -0.012 * shatter * shatter, 0);
                    Vec3 tail = at.subtract(d.scale(r * 0.35));
                    ribbon(shards, m, tail, at, r * 0.02f, r * 0.08f, 0, 1, argb(p.color(), 0), argb(p.color2(), (1 - shatter / 12f)));
                }
            }
            // a ring of sound over the ground at each swing's peak
            VertexConsumer wave = ctx.add(GWRenderTypes.SHOCKWAVE);
            Vec3 ground = origin(pt).subtract(0, p.b(), 0).add(0, 0.06, 0);
            float period = (float) (Math.PI / 0.35);
            for (int n = 0; n * period <= time; n++) {
                float age = time - n * period;
                if (age > 22) continue;
                float rr = 1 + age * 0.7f;
                ring(wave, m, ground, new Vec3(1, 0, 0), new Vec3(0, 0, 1), rr * 0.8f, rr, 64,
                        argb(p.color(), 0), argb(p.color2(), k * (1 - age / 22f) * 0.8f));
            }
        }
    }

    /**
     * A firework shell bursting: stars fly out over a sphere, slow under drag, droop under gravity with streaks
     * behind them and twinkle out at the end.
     */
    static final class StarShell extends Effects.Effect {
        StarShell(VfxPayload p, ClientLevel level) { super(p, level); }

        private Vec3 star(Vec3 c, Vec3 dir, float speed, float t) {
            float radius = p.a() * speed;
            double spread = radius * (1 - Math.exp(-t / 6.0));
            return c.add(dir.scale(spread)).add(0, -0.0045 * radius * t * t, 0);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            if (time >= life) return;
            Vec3 c = origin(pt);
            Matrix4f m = ctx.m();
            int n = Math.max(24, (int) p.b());
            RandomSource random = RandomSource.create(seed);
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            float fade = 1 - (time / life) * (time / life);
            float width = p.a() * 0.018f;
            for (int i = 0; i < n; i++) {
                // fibonacci sphere with a little jitter so the burst is even but not mechanical
                double y = 1 - 2 * (i + 0.5) / n, rr = Math.sqrt(1 - y * y), phi = i * 2.399963 + random.nextFloat() * 0.3;
                Vec3 dir = new Vec3(Math.cos(phi) * rr, y, Math.sin(phi) * rr);
                float speed = 0.85f + random.nextFloat() * 0.3f;
                float twinkle = time > life * 0.55f ? (Mth.sin(time * 1.9f + i * 1.3f) > 0 ? 1 : 0.25f) : 1;
                float a = fade * twinkle;
                if (a < 0.02f) continue;
                Vec3 head = star(c, dir, speed, time), tail = star(c, dir, speed, Math.max(0, time - 3.5f));
                ribbon(light, m, tail, head, width * 0.3f, width, 0, 1, argb(p.color(), 0), argb(p.color(), a));
                ribbon(light, m, tail.lerp(head, 0.6), head, width * 0.2f, width * 0.55f, 0, 1, argb(p.color2(), 0), argb(p.color2(), a));
            }
            if (time < 6) billboard(ctx.add(GWRenderTypes.FLARE), m, c, p.a() * 0.6f * (1 - time / 6f), 0, argb(p.color2(), 1 - time / 6f));
        }
    }

    /**
     * Flat Snark's bounded field bringing the scrapped rides back as Kickshaws: a phantom Ferris wheel heaves itself up
     * behind the field and turns, and carousel horses on their poles gallop round it, rising and falling, in the green
     * of the false moon.
     */
    static final class KickshawParade extends Effects.Effect {
        KickshawParade(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float rise = easeOut(Mth.clamp(time / 24f, 0, 1));
            float fade = Mth.clamp((life - time) / 14f, 0, 1);
            float k = rise * fade;
            if (k < 0.01f) return;
            Vec3 c = origin(pt);
            float r = p.a();
            Vec3 toward = normal();
            Vec3 flat = new Vec3(toward.x, 0, toward.z);
            flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
            Vec3 side = new Vec3(-flat.z, 0, flat.x);
            Matrix4f m = ctx.m();
            int ghost = argb(p.color(), k * 0.85f), dim = argb(p.color(), k * 0.3f), lamp = argb(p.color2(), k);
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            // the wheel stands on the far side of the field, rising out of the ground
            float wr = r * 0.5f;
            Vec3 hub = c.add(flat.scale(r * 1.05)).add(0, wr + 1 - (1 - rise) * (wr * 2 + 2), 0);
            double turn = time * 0.012;
            ring(light, m, hub, side, UP, wr * 0.97f, wr, 96, ghost, dim);
            ring(light, m, hub, side, UP, wr * 0.62f, wr * 0.64f, 64, dim, ghost);
            Vec3 lastGondola = null;
            for (int i = 0; i < 16; i++) {
                double a = turn + i * Math.PI / 8;
                Vec3 rim = hub.add(side.scale(Math.cos(a) * wr)).add(0, Math.sin(a) * wr, 0);
                ribbon(light, m, hub, rim, wr * 0.012f, wr * 0.012f, 0, 1, dim, ghost);
                Vec3 gondola = rim.add(0, -wr * 0.09, 0);
                ribbon(light, m, rim, gondola, wr * 0.006f, wr * 0.006f, 0, 1, ghost, ghost);
                quad(light, m, gondola, side.scale(wr * 0.05), UP.scale(wr * 0.045), argb(p.color2(), k * 0.5f));
                lastGondola = gondola;
            }
            // the A-frame legs
            for (int sgn : new int[]{-1, 1}) {
                Vec3 foot = c.add(flat.scale(r * 1.05)).add(side.scale(sgn * wr * 0.55)).add(flat.scale(sgn * 0.0));
                ribbon(light, m, foot, hub, wr * 0.02f, wr * 0.015f, 0, 1, dim, ghost);
            }
            // carousel horses galloping round the field on their poles: lit outlines first, then their dark coats
            Vec3[] hips = new Vec3[10], headings = new Vec3[10];
            for (int i = 0; i < 10; i++) {
                double a = time * 0.035 + i * Math.PI / 5;
                Vec3 at = c.add(Math.cos(a) * r * 0.78, 0, Math.sin(a) * r * 0.78);
                headings[i] = new Vec3(-Math.sin(a), 0, Math.cos(a));
                hips[i] = at.add(0, 1.6 + Math.sin(time * 0.25 + i * 1.7) * 0.7, 0);
                ribbon(light, m, at, at.add(0, 4.6, 0), 0.06f, 0.06f, 0, 1, lamp, ghost);
                horse(light, m, hips[i], headings[i], 1.5f, ghost, lamp, time + i * 3);
            }
            VertexConsumer body = ctx.alpha(GWRenderTypes.GLOW);
            int coat = argb(0xFF0E2A1E, k * 0.85f);
            for (int i = 0; i < 10; i++) {
                Vec3 mid = hips[i].add(headings[i].scale(0.55 * 1.5)).add(0, 0.08, 0);
                quad(body, m, mid, headings[i].scale(0.75 * 1.5), UP.scale(0.32 * 1.5), coat, 0.5f, 0.5f, 0.5f, 0.5f);
            }
            if (lastGondola != null) billboard(ctx.add(GWRenderTypes.GLOW), m, hub, wr * 0.5f, 0, argb(p.color2(), k * 0.35f));
        }

        /** A carousel horse's lit outline in profile: back, neck and head, legs mid-gallop, tail. */
        private static void horse(VertexConsumer light, Matrix4f m, Vec3 hip, Vec3 fwd, float s, int rim, int lamp, float t) {
            Vec3 chest = hip.add(fwd.scale(1.1 * s)).add(0, 0.15 * s, 0);
            ribbon(light, m, hip.add(0, 0.3 * s, 0), chest.add(0, 0.3 * s, 0), 0.08f * s, 0.08f * s, 0, 1, rim, rim);
            Vec3 poll = chest.add(fwd.scale(0.35 * s)).add(0, 0.85 * s, 0);
            Vec3 nose = poll.add(fwd.scale(0.55 * s)).add(0, -0.25 * s, 0);
            ribbon(light, m, chest, poll, 0.34f * s, 0.2f * s, 0, 1, rim, rim);
            ribbon(light, m, poll, nose, 0.2f * s, 0.12f * s, 0, 1, rim, lamp);
            double gallop = Math.sin(t * 0.5);
            for (int leg = 0; leg < 4; leg++) {
                Vec3 top = leg < 2 ? chest.add(fwd.scale(-0.1 * s)) : hip.add(fwd.scale(0.05 * s));
                double swing = (leg % 2 == 0 ? 1 : -1) * gallop * 0.45 + (leg < 2 ? 0.4 : -0.35);
                Vec3 knee = top.add(fwd.scale(Math.sin(swing) * 0.45 * s)).add(0, -0.45 * s, 0);
                Vec3 hoof = knee.add(fwd.scale((leg < 2 ? 0.25 : -0.2) * s)).add(0, -0.4 * s, 0);
                ribbon(light, m, top, knee, 0.1f * s, 0.08f * s, 0, 1, rim, rim);
                ribbon(light, m, knee, hoof, 0.07f * s, 0.06f * s, 0, 1, rim, lamp);
            }
            Vec3 tail = hip.add(fwd.scale(-0.25 * s));
            ribbon(light, m, tail, tail.add(fwd.scale(-0.55 * s)).add(0, -0.45 * s, 0), 0.16f * s, 0.05f * s, 0, 1, rim, lamp);
        }
    }

    /**
     * Tsubame Gaeshi: three cuts that exist at the same instant, one falling from above, one sweeping round to close
     * the way out, one slanting across, so there is nowhere left to stand. Each cut lands within a tick of the others,
     * hangs as a hairline of light, then the air along it splits open and fades. Variant 1 is the swallow the cut was
     * devised for, a white bird skimming past in the moonlight.
     */
    static final class TsubameCage extends Effects.Effect {
        TsubameCage(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            if (p.variant() == 1) {
                swallow(ctx, pt);
                return;
            }
            float time = time(pt);
            float fade = Mth.clamp((life - time) / 8f, 0, 1);
            Vec3 c = origin(pt);
            Vec3 toward = normal();
            Vec3 flat = new Vec3(toward.x, 0, toward.z);
            flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
            Vec3 side = new Vec3(-flat.z, 0, flat.x);
            float r = p.a();
            Matrix4f m = ctx.m();
            // the three planes of the cage: vertical, horizontal, slanting
            Vec3[][] planes = {
                    {UP, side},
                    {flat, side},
                    {UP.add(side).normalize(), flat}
            };
            double[] starts = {Math.PI * 0.62, Math.PI * 0.15, Math.PI * 1.1};
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            for (int i = 0; i < 3; i++) {
                Vec3 e1 = planes[i][0], e2 = planes[i][1];
                // every cut sweeps its arc in barely more than a tick
                float sweep = easeOut(Mth.clamp((time - i * 0.35f) / 1.4f, 0, 1));
                double arc = Math.PI * 1.25 * sweep;
                float open = easeOut(Mth.clamp((time - 3) / 10f, 0, 1));
                Vec3 last = null, lastIn = null;
                int segs = 40;
                for (int k = 0; k <= segs; k++) {
                    double a = starts[i] - arc * k / segs;
                    Vec3 d = e1.scale(Math.cos(a)).add(e2.scale(Math.sin(a)));
                    Vec3 at = c.add(d.scale(r));
                    Vec3 in = c.add(d.scale(r * (0.35 + 0.25 * open)));
                    if (last != null) {
                        float head = (float) k / segs;
                        // the hairline of the edge, brightest where the cut has just arrived
                        int edge = argb(p.color2(), fade * (0.55f + 0.45f * head));
                        ribbon(light, m, last, at, 0.07f * (1 - open * 0.6f), 0.07f * (1 - open * 0.6f), 0, 1, edge, edge);
                        // the swept fan behind it, the trace of the blade
                        int trace = argb(p.color(), fade * 0.42f * (1 - open) * head);
                        ribbon(light, m, lastIn.lerp(last, 0.5), in.lerp(at, 0.5), r * 0.32f, r * 0.32f, 0, 1, trace, trace);
                    }
                    last = at;
                    lastIn = in;
                }
            }
            // the instant all three exist at once
            if (time < 4) {
                VertexConsumer glow = ctx.add(GWRenderTypes.FLARE);
                float k = 1 - time / 4f;
                billboard(glow, m, c, r * 2.2f * k + 0.5f, 0, argb(p.color2(), k));
            }
        }

        private void swallow(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float k = Mth.clamp(time / 3f, 0, 1) * Mth.clamp((life - time) / 3f, 0, 1);
            if (k < 0.01f) return;
            Vec3 v = dir;
            Vec3 fwd = normal();
            Vec3 at = origin(pt).add(v.scale(time));
            Vec3 side = fwd.cross(UP);
            side = side.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : side.normalize();
            Vec3 up = side.cross(fwd).normalize();
            Matrix4f m = ctx.m();
            float flap = (float) Math.sin(time * 1.6) * 0.35f;
            int white = argb(p.color2(), k), blue = argb(p.color(), k * 0.6f);
            VertexConsumer body = ctx.add(GWRenderTypes.BEAM);
            // body, swept wings and the forked tail of a swallow, drawn as strokes of light
            ribbon(body, m, at.subtract(fwd.scale(0.35)), at.add(fwd.scale(0.3)), 0.11f, 0.05f, 0, 1, white, white);
            for (int sgn : new int[]{-1, 1}) {
                Vec3 shoulder = at.add(fwd.scale(0.08));
                Vec3 elbow = shoulder.add(side.scale(sgn * 0.42)).add(up.scale(flap)).add(fwd.scale(-0.12));
                Vec3 tip = elbow.add(side.scale(sgn * 0.42)).add(up.scale(flap * 0.6)).add(fwd.scale(-0.4));
                ribbon(body, m, shoulder, elbow, 0.12f, 0.08f, 0, 1, white, white);
                ribbon(body, m, elbow, tip, 0.08f, 0.02f, 0, 1, white, blue);
                Vec3 tail = at.subtract(fwd.scale(0.35));
                ribbon(body, m, tail, tail.subtract(fwd.scale(0.45)).add(side.scale(sgn * 0.16)), 0.05f, 0.01f, 0, 1, white, blue);
            }
            // its wake
            ribbon(body, m, at.subtract(v.scale(Math.min(time, 6))), at.subtract(fwd.scale(0.3)), 0.0f, 0.08f, 0, 1, argb(p.color(), 0), argb(p.color(), k * 0.5f));
        }
    }

    /**
     * Rule Breaker: the zigzag dagger finds the bonds on its victim, every contract and enchantment drawn as a ring of
     * glyphs round them, and at the stab the rings crack and burst into shards of rainbow light.
     */
    static final class RuleBreaker extends Effects.Effect {
        RuleBreaker(VfxPayload p, ClientLevel level) { super(p, level); }

        private static int prism(float hue, float alpha) {
            return argb(Mth.hsvToRgb(hue - (float) Math.floor(hue), 0.65f, 1f) | 0xFF000000, alpha);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float r = p.a();
            Vec3 c = origin(pt);
            Matrix4f m = ctx.m();
            float shatter = Mth.clamp((time - 6) / 14f, 0, 1);
            float whole = 1 - Mth.clamp((time - 6) / 2f, 0, 1);
            float appear = easeOut(Mth.clamp(time / 5f, 0, 1));
            // the bonds themselves: three tilted rings of glyphs round the victim
            if (whole > 0.01f) {
                VertexConsumer glyphs = ctx.add(GWRenderTypes.CIRCLES[2]);
                for (int i = 0; i < 3; i++) {
                    double tilt = 0.5 + i * 0.6;
                    Vec3 e1 = new Vec3(Math.cos(i * 2.1), 0, Math.sin(i * 2.1));
                    Vec3 e2 = UP.scale(Math.cos(tilt)).add(e1.cross(UP).normalize().scale(Math.sin(tilt)));
                    float rr = r * (0.7f + i * 0.18f) * appear;
                    quad(glyphs, m, c.add(0, (i - 1) * 0.35, 0), e1.scale(rr), e2.scale(rr), argb(p.color(), whole * 0.9f));
                }
            }
            // the prismatic cracks running over them, then the shards flying off
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            RandomSource random = RandomSource.create(seed);
            for (int i = 0; i < 18; i++) {
                Vec3 d = new Vec3(random.nextFloat() - 0.5, random.nextFloat() - 0.5, random.nextFloat() - 0.5).normalize();
                float hue = i / 18f + time * 0.02f;
                if (time < 7) {
                    // zigzag cracks, the shape of the dagger itself
                    float grow = Mth.clamp((time - 3) / 3f, 0, 1);
                    Vec3 last = c;
                    for (int k = 1; k <= 4; k++) {
                        Vec3 jag = d.add(d.cross(UP).normalize().scale((k % 2 == 0 ? 1 : -1) * 0.3)).normalize();
                        Vec3 next = c.add(jag.scale(r * 0.25 * k * grow));
                        ribbon(light, m, last, next, 0.06f, 0.06f, 0, 1, prism(hue, 0.9f), prism(hue + 0.1f, 0.9f));
                        last = next;
                    }
                } else {
                    Vec3 at = c.add(d.scale(r * (0.6 + shatter * 2.4))).add(0, -shatter * shatter * 1.2, 0);
                    Vec3 tail = at.subtract(d.scale(r * 0.4 * (1 - shatter)));
                    ribbon(light, m, tail, at, 0.02f, 0.16f * (1 - shatter), 0, 1, prism(hue, 0), prism(hue, 1 - shatter));
                }
            }
            if (time >= 6 && time < 12) {
                float k = 1 - (time - 6) / 6f;
                ring(light, m, c, new Vec3(1, 0, 0), new Vec3(0, 0, 1), r * (1 + (1 - k) * 2.5f), r * (1.1f + (1 - k) * 2.6f), 64,
                        prism(time * 0.05f, k), prism(time * 0.05f + 0.5f, 0));
                billboard(ctx.add(GWRenderTypes.FLARE), m, c, r * 2.5f * k, 0, argb(p.color2(), k));
            }
        }
    }

    static final class ClockDial extends Effects.Effect {
        ClockDial(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float grow = easeOut(time / 14f);
            float fade = Mth.clamp((life - time) / 16f, 0, 1);
            float k = grow * fade;
            if (k < 0.01f) return;
            Vec3 c = origin(pt);
            Vec3[] basis = VfxMath.basis(normal());
            Vec3 e1 = basis[0], e2 = basis[1];
            float r = p.a() * (0.35f + 0.65f * grow);
            Matrix4f m = ctx.m();
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            int rim = argb(p.color(), k * 0.95f), core = argb(p.color2(), k), dim = argb(p.color(), k * 0.25f);
            ring(light, m, c, e1, e2, r * 0.96f, r, 96, core, rim);
            ring(light, m, c, e1, e2, r * 0.88f, r * 0.9f, 96, rim, dim);
            ring(light, m, c, e1, e2, r * 0.18f, r * 0.21f, 48, core, rim);
            // sixty minute marks and twelve long hour marks
            for (int i = 0; i < 60; i++) {
                double a = i * Math.PI / 30;
                Vec3 d = e1.scale(Math.cos(a)).add(e2.scale(Math.sin(a)));
                boolean hour = i % 5 == 0;
                ribbon(light, m, c.add(d.scale(r * (hour ? 0.74f : 0.84f))), c.add(d.scale(r * 0.88f)),
                        r * (hour ? 0.022f : 0.008f), r * (hour ? 0.022f : 0.008f), 0, 1, hour ? core : rim, rim);
            }
            // the hands race backwards and settle: an ease-out on the total sweep
            float turns = Math.max(1, p.b());
            float sweep = (float) (-easeOut(Math.min(1, time / (life * 0.7f))) * turns * Math.PI * 2);
            double minute = Math.PI / 2 + sweep * 12, hourA = Math.PI / 2 + sweep;
            Vec3 dm = e1.scale(Math.cos(minute)).add(e2.scale(Math.sin(minute)));
            Vec3 dh = e1.scale(Math.cos(hourA)).add(e2.scale(Math.sin(hourA)));
            ribbon(light, m, c.subtract(dm.scale(r * 0.08f)), c.add(dm.scale(r * 0.8f)), r * 0.03f, r * 0.012f, 0, 1, core, rim);
            ribbon(light, m, c.subtract(dh.scale(r * 0.06f)), c.add(dh.scale(r * 0.52f)), r * 0.05f, r * 0.02f, 0, 1, core, rim);
            // a band of runes turning against the hands
            VertexConsumer runes = ctx.add(GWRenderTypes.CIRCLES[2]);
            double spin = time * 0.03;
            Vec3 r1 = e1.scale(Math.cos(spin)).add(e2.scale(Math.sin(spin)));
            Vec3 r2 = e1.scale(-Math.sin(spin)).add(e2.scale(Math.cos(spin)));
            quad(runes, m, c, r1.scale(r * 0.7f), r2.scale(r * 0.7f), argb(p.color(), k * 0.8f));
            quad(runes, m, c, r2.scale(r * 1.28f), r1.scale(-r * 1.28f), argb(p.color(), k * 0.35f));
            VertexConsumer glow = ctx.add(GWRenderTypes.GLOW);
            quad(glow, m, c, e1.scale(r * 0.3f), e2.scale(r * 0.3f), core);
            quad(glow, m, c, e1.scale(r * 1.6f), e2.scale(r * 1.6f), argb(p.color(), k * 0.22f));
        }
    }

    // ===================================================================== Touko's trophy crests
    /**
     * pos · entity=wearer · dir=facing · a=span · color=wings · color2=glyphs. The magic crests taken from beaten magi
     * open behind her as two pairs of butterfly wings veined with light, with flower-shaped crests drifting around them.
     */
    static final class CrestWings extends Effects.Effect {
        CrestWings(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float grow = easeOut(time / 12f);
            float fade = Mth.clamp((life - time) / 14f, 0, 1);
            float k = grow * fade;
            if (k < 0.01f) return;
            Vec3 face = normal();
            Vec3 flat = new Vec3(face.x, 0, face.z);
            flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
            Vec3 side = new Vec3(-flat.z, 0, flat.x), up = new Vec3(0, 1, 0);
            Vec3 c = origin(pt).add(0, 1.45, 0).subtract(flat.scale(0.55));
            float span = p.a() * grow;
            Matrix4f m = ctx.m();
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            int wing = argb(p.color(), k * 0.55f), vein = argb(p.color2(), k * 0.95f), edge = argb(p.color(), 0);
            float flap = (float) Math.sin(time * 0.22) * 0.25f;
            for (int s = -1; s <= 1; s += 2) {
                for (int pair = 0; pair < 2; pair++) {
                    // upper wings sweep up and out, lower wings droop; each is a fan of veins with a soft membrane
                    double base = pair == 0 ? 0.55 : -0.5;
                    double len = span * (pair == 0 ? 1.0 : 0.72);
                    Vec3 back = flat.scale(-(0.25 + flap * 0.4));
                    for (int v = 0; v < 7; v++) {
                        double a = base + (v - 3) * 0.16;
                        Vec3 dir = side.scale(s * Math.cos(a)).add(up.scale(Math.sin(a))).add(back).normalize();
                        Vec3 tip = c.add(dir.scale(len * (0.75 + 0.25 * Math.cos((v - 3) * 0.45))));
                        ribbon(light, m, c, tip, 0.05f, 0.015f, 0, 1, vein, argb(p.color2(), k * 0.3f));
                        if (v < 6) {
                            double a2 = base + (v - 2) * 0.16;
                            Vec3 dir2 = side.scale(s * Math.cos(a2)).add(up.scale(Math.sin(a2))).add(back).normalize();
                            Vec3 tip2 = c.add(dir2.scale(len * (0.75 + 0.25 * Math.cos((v - 2) * 0.45))));
                            v(light, m, c, 0, 0, wing);
                            v(light, m, tip, 0, 1, edge);
                            v(light, m, tip2, 1, 1, edge);
                            v(light, m, c, 1, 0, wing);
                        }
                    }
                    // a crest eye on each wing
                    double a = base;
                    Vec3 dir = side.scale(s * Math.cos(a)).add(up.scale(Math.sin(a))).add(back).normalize();
                    Vec3 eye = c.add(dir.scale(len * 0.6));
                    ring(light, m, eye, side, up, (float) len * 0.08f, (float) len * 0.11f, 24, vein, wing);
                }
            }
            // flower crests drifting in a slow orbit: petals first on the beam buffer, then their rune hearts
            Vec3[] flowers = new Vec3[6];
            float sz = span * 0.13f;
            for (int i = 0; i < 6; i++) {
                double a = time * 0.025 + i * Math.PI / 3;
                flowers[i] = c.add(side.scale(Math.cos(a) * span * 1.15)).add(up.scale(Math.sin(a) * span * 0.6 + 0.3))
                        .subtract(flat.scale(0.4));
            }
            for (Vec3 at : flowers) {
                for (int petal = 0; petal < 5; petal++) {
                    double pa = petal * Math.PI * 2 / 5 + time * 0.05;
                    Vec3 pd = side.scale(Math.cos(pa)).add(up.scale(Math.sin(pa)));
                    ribbon(light, m, at, at.add(pd.scale(sz * 1.5)), sz * 0.5f, 0.01f, 0, 1, wing, edge);
                }
            }
            VertexConsumer runes = ctx.add(GWRenderTypes.CIRCLES[2]);
            for (Vec3 at : flowers) quad(runes, m, at, side.scale(sz), up.scale(sz), argb(p.color2(), k * 0.85f));
        }
    }

    // ===================================================================== flying chunks of the real terrain
    /**
     * pos=crater · a=radius · b=launch power · d=chunk count · color, color2, variant = block state ids. Chunks of the
     * blasted blocks are thrown up and out, tumble, bounce once off the ground and shrink away.
     */
    static final class BlockDebris extends Effects.Effect {
        private final BlockState[] states;
        private final Vec3[] start, velocity, spin;
        private final float[] size;
        private final int count;
        private final ClientLevel world;

        BlockDebris(VfxPayload p, ClientLevel level) {
            super(p, level);
            world = level;
            states = new BlockState[]{Block.stateById(p.color()), Block.stateById(p.color2()), Block.stateById(p.variant())};
            count = Mth.clamp((int) p.d(), 4, 80);
            start = new Vec3[count];
            velocity = new Vec3[count];
            spin = new Vec3[count];
            size = new float[count];
            RandomSource r = RandomSource.create(seed);
            float power = Math.max(0.6f, p.b());
            for (int i = 0; i < count; i++) {
                double a = r.nextDouble() * Mth.TWO_PI;
                double dist = Math.sqrt(r.nextDouble()) * p.a() * 0.7;
                start[i] = new Vec3(Math.cos(a) * dist, 0.2 + r.nextDouble() * 0.8, Math.sin(a) * dist);
                double out = (0.12 + r.nextDouble() * 0.32) * power;
                velocity[i] = new Vec3(Math.cos(a) * out, (0.45 + r.nextDouble() * 0.75) * power, Math.sin(a) * out);
                spin[i] = new Vec3(r.nextDouble() - 0.5, r.nextDouble() - 0.5, r.nextDouble() - 0.5).scale(40);
                size[i] = (float) (i % 7 == 0 ? 0.75 + r.nextDouble() * 0.35 : 0.28 + r.nextDouble() * 0.32);
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            Minecraft mc = Minecraft.getInstance();
            BlockRenderDispatcher blocks = mc.getBlockRenderer();
            float time = time(pt);
            Vec3 c = origin(pt);
            PoseStack pose = new PoseStack();
            pose.last().pose().set(ctx.m());
            // the view rotation lives in the pose, so the normals need it too or faces are lit from the wrong side
            pose.last().normal().set(new org.joml.Matrix3f(ctx.m()).normal());
            for (int i = 0; i < count; i++) {
                BlockState state = states[i % 3];
                if (state.isAir() || state.getRenderShape() != RenderShape.MODEL) continue;
                // ballistic arc with one damped bounce off the launch plane
                double g = 0.075;
                Vec3 v = velocity[i];
                double tHit = (v.y + Math.sqrt(v.y * v.y + 2 * g * start[i].y)) / g;
                double x, y, z;
                if (time < tHit) {
                    x = start[i].x + v.x * time;
                    y = start[i].y + v.y * time - 0.5 * g * time * time;
                    z = start[i].z + v.z * time;
                } else {
                    double tb = time - tHit, vy = v.y * 0.32;
                    x = start[i].x + v.x * (tHit + tb * 0.45);
                    y = Math.max(0, vy * tb - 0.5 * g * tb * tb);
                    z = start[i].z + v.z * (tHit + tb * 0.45);
                }
                float shrink = Mth.clamp((life - time) / 16f, 0, 1);
                float s = size[i] * shrink;
                if (s < 0.03f) continue;
                Vec3 at = c.add(x, y, z);
                pose.pushPose();
                pose.translate(at.x - Draw.cam.x, at.y - Draw.cam.y, at.z - Draw.cam.z);
                float roll = time < tHit ? time : (float) (tHit + (time - tHit) * 0.2);
                pose.mulPose(Axis.XP.rotationDegrees((float) spin[i].x * roll));
                pose.mulPose(Axis.YP.rotationDegrees((float) spin[i].y * roll));
                pose.mulPose(Axis.ZP.rotationDegrees((float) spin[i].z * roll));
                pose.scale(s, s, s);
                pose.translate(-0.5, -0.5, -0.5);
                int light = LevelRenderer.getLightColor(world, BlockPos.containing(at));
                blocks.renderSingleBlock(state, pose, ctx.buffers(), light, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
        }
    }

    // ===================================================================== molten ground / scorched field
    /** pos=center · a=radius · color=lava · color2=hot core · variant 0 molten caldera, 1 scorched embers */
    static final class MoltenField extends Effects.Effect {
        MoltenField(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float spread = easeOut(time / 14f);
            float fade = Mth.clamp((life - time) / 24f, 0, 1);
            float r = p.a() * spread;
            if (r < 0.1f || fade < 0.01f) return;
            Vec3 c = origin(pt).add(0, 0.05, 0);
            Matrix4f m = ctx.m();
            Vec3 ex = new Vec3(1, 0, 0), ez = new Vec3(0, 0, 1);
            boolean molten = p.variant() == 0;
            VertexConsumer crust = ctx.alpha(GWRenderTypes.NOISE);
            ring(crust, m, c, ex, ez, 0, r, 48, argb(molten ? 0xFF1A0B08 : 0xFF14100E, fade * 0.82f),
                    argb(0xFF1A0B08, 0));
            VertexConsumer heat = ctx.add(GWRenderTypes.BEAM);
            float flicker = 0.8f + 0.2f * Mth.sin(time * 0.7f);
            ring(heat, m, c.add(0, 0.01, 0), ex, ez, r * 0.86f, r * 1.02f, 64, argb(p.color(), 0), argb(p.color2(), fade * flicker));
            ring(heat, m, c.add(0, 0.02, 0), ex, ez, r * 1.0f, r * 1.12f, 64, argb(p.color2(), fade * 0.8f), argb(p.color(), 0));
            int cracks = molten ? 34 : 22;
            for (int i = 0; i < cracks; i++) {
                double a = i * 2.399963 + (seed & 15);
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                Vec3 side = UP.cross(out);
                Vec3 prev = c.add(out.scale(r * 0.08)).add(0, 0.015, 0);
                int segments = 6;
                for (int s = 1; s <= segments; s++) {
                    double along = r * (0.08 + 0.9 * s / segments) * (0.7 + 0.3 * ((i * 7) % 5) / 4.0);
                    Vec3 next = c.add(out.scale(along)).add(side.scale(Math.sin(i * 3.1 + s * 2.3) * r * 0.04)).add(0, 0.015, 0);
                    float w = (float) (r * 0.022 * (1.2 - s / (double) segments));
                    ribbon(heat, m, prev, next, w * 2.4f, w * 2.0f, 0, 1, argb(p.color(), fade * 0.55f * flicker), argb(p.color(), fade * 0.4f));
                    ribbon(heat, m, prev.add(0, 0.01, 0), next.add(0, 0.01, 0), w * 0.7f, w * 0.5f, 0, 1,
                            argb(p.color2(), fade * flicker), argb(p.color2(), fade * 0.8f));
                    prev = next;
                }
            }
            if (molten) {
                VertexConsumer pools = ctx.add(GWRenderTypes.GLOW);
                for (int i = 0; i < 18; i++) {
                    double a = i * 2.1 + (seed & 7);
                    double d = Math.sqrt((i + 0.5) / 18) * r * 0.85;
                    Vec3 at = c.add(Math.cos(a) * d, 0.03, Math.sin(a) * d);
                    float s = (float) (r * (0.05 + (i % 3) * 0.03)) * (0.85f + 0.15f * Mth.sin(time * 0.4f + i));
                    quad(pools, m, at, ex.scale(s), ez.scale(s), argb(p.color2(), fade * 0.7f));
                }
            }
        }
    }

    // ===================================================================== projection grid
    /** pos=center · dir=facing · a=radius · color=cyan · color2=white */
    static final class BlueprintGrid extends Effects.Effect {
        BlueprintGrid(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float spread = easeOut(time / 22f);
            float fade = Mth.clamp((life - time) / 12f, 0, 1);
            float r = p.a() * spread;
            if (fade < 0.01f) return;
            Vec3 c = origin(pt).add(0, 0.04, 0);
            Matrix4f m = ctx.m();
            VertexConsumer lines = ctx.add(GWRenderTypes.BEAM);
            int line = argb(p.color(), fade * 0.75f);
            float step = 2.0f;
            int n = (int) (p.a() / step);
            for (int i = -n; i <= n; i++) {
                float off = i * step;
                if (Math.abs(off) > r) continue;
                float half = (float) Math.sqrt(Math.max(0, r * r - off * off));
                int col = i % 4 == 0 ? argb(p.color2(), fade * 0.85f) : line;
                float w = i % 4 == 0 ? 0.09f : 0.045f;
                flatLine(lines, m, c.add(-half, 0, off), c.add(half, 0, off), w, col);
                flatLine(lines, m, c.add(off, 0, -half), c.add(off, 0, half), w, col);
            }
            VertexConsumer wave = ctx.add(GWRenderTypes.SHOCKWAVE);
            ring(wave, m, c, new Vec3(1, 0, 0), new Vec3(0, 0, 1), Math.max(0, r - 1.6f), r + 0.4f, 72,
                    argb(p.color(), 0), argb(p.color2(), fade * (1 - spread * 0.6f)));
            if (p.variant() == 1) {
                // variant 1, Touko's sun runes: a glyph carved at every crossing the wave has passed, pulsing
                VertexConsumer runes = ctx.add(GWRenderTypes.CIRCLES[2]);
                Vec3 ex = new Vec3(1, 0, 0), ez = new Vec3(0, 0, 1);
                for (int i = -n; i <= n; i++) {
                    for (int j = -n; j <= n; j++) {
                        double d = Math.sqrt(i * i + j * j) * step;
                        if (d > r) continue;
                        float pulse = 0.55f + 0.45f * (float) Math.sin(time * 0.35 - d * 0.6);
                        float sz = step * 0.42f;
                        quad(runes, m, c.add(i * step, 0.01, j * step), ex.scale(sz), ez.scale(sz), argb(p.color2(), fade * pulse));
                    }
                }
                return;
            }
            // holographic blades rising at grid crossings inside the wave
            VertexConsumer blades = ctx.add(GWRenderTypes.BEAM);
            for (int i = 0; i < 40; i++) {
                double a = i * 2.399963 + (seed & 7);
                double d = Math.sqrt((i + 0.5) / 40) * p.a() * 0.95;
                if (d > r) continue;
                float rise = Mth.clamp((r - (float) d) / 3f, 0, 1);
                Vec3 foot = c.add(Math.cos(a) * d, 0, Math.sin(a) * d);
                double h = (1.2 + (i % 4) * 0.35) * rise;
                Vec3 tip = foot.add(Math.sin(i) * 0.15, h, Math.cos(i) * 0.15);
                ribbon(blades, m, foot, tip, 0.16f, 0.02f, 0, 1, argb(p.color2(), fade * 0.9f), argb(p.color(), fade * 0.3f));
                ribbon(blades, m, foot.add(0, h * 0.22, 0).add(UP.cross(tip.subtract(foot).normalize()).scale(0.001)),
                        foot.add(0, h * 0.22, 0).add(Math.cos(a + 1.57) * 0.32, 0, Math.sin(a + 1.57) * 0.32), 0.06f, 0.06f, 0, 1,
                        argb(p.color2(), fade * 0.7f), argb(p.color2(), fade * 0.7f));
            }
            // wireframe gears turning in the sky behind the caster
            Vec3 face = flat(dir, new Vec3(0, 0, 1));
            Vec3 side = UP.cross(face).normalize();
            float gearK = Mth.clamp((time - 8) / 16f, 0, 1) * fade;
            if (gearK <= 0.01f) return;
            VertexConsumer gears = ctx.add(GWRenderTypes.BEAM);
            for (int g = 0; g < 6; g++) {
                double off = (g - 2.5) * 6.8;
                Vec3 gc = c.subtract(face.scale(16 + (g % 2) * 5)).add(side.scale(off)).add(0, 11 + (g % 3) * 3.5, 0);
                double size = 3.2 + (g % 3) * 1.4;
                double rot = time * 0.02 * (g % 2 == 0 ? 1 : -1) + g;
                gear(gears, m, gc, side, size, rot, argb(p.color(), gearK * 0.85f), argb(p.color2(), gearK));
            }
        }

        private static void flatLine(VertexConsumer out, Matrix4f m, Vec3 a, Vec3 b, float w, int color) {
            Vec3 d = b.subtract(a);
            if (d.lengthSqr() < 1e-6) return;
            Vec3 s = UP.cross(d.normalize()).scale(w * 0.5);
            v(out, m, a.subtract(s), 0, 0, color);
            v(out, m, a.add(s), 1, 0, color);
            v(out, m, b.add(s), 1, 1, color);
            v(out, m, b.subtract(s), 0, 1, color);
        }

        static void gear(VertexConsumer out, Matrix4f m, Vec3 c, Vec3 side, double size, double rot, int color, int rim) {
            int teeth = 12;
            Vec3 up = UP;
            Vec3 prev = null;
            for (int i = 0; i <= teeth * 4; i++) {
                double a = rot + i * Math.PI * 2 / (teeth * 4);
                double r = (i % 4 == 1 || i % 4 == 2) ? size * 1.16 : size;
                Vec3 pnt = c.add(side.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r));
                if (prev != null) ribbon(out, m, prev, pnt, 0.12f, 0.12f, 0, 1, rim, rim);
                prev = pnt;
            }
            prev = null;
            for (int i = 0; i <= 32; i++) {
                double a = i * Math.PI * 2 / 32;
                Vec3 pnt = c.add(side.scale(Math.cos(a) * size * 0.35)).add(up.scale(Math.sin(a) * size * 0.35));
                if (prev != null) ribbon(out, m, prev, pnt, 0.09f, 0.09f, 0, 1, color, color);
                prev = pnt;
            }
            for (int s = 0; s < 6; s++) {
                double a = rot + s * Math.PI / 3;
                Vec3 d = side.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
                ribbon(out, m, c.add(d.scale(size * 0.35)), c.add(d.scale(size * 0.95)), 0.08f, 0.08f, 0, 1, color, color);
            }
        }
    }

    // ===================================================================== sweeping line of fire
    /** pos=center · a=max radius · color=flame · color2=core */
    static final class FireSweep extends Effects.Effect {
        FireSweep(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float t = t(pt);
            float r = p.a() * easeOut(t * 1.25f);
            float fade = Mth.clamp((1 - t) * 3, 0, 1);
            if (r < 0.2f || fade < 0.01f) return;
            Vec3 c = origin(pt);
            Matrix4f m = ctx.m();
            VertexConsumer flame = ctx.add(GWRenderTypes.WIND);
            int segments = 96;
            for (int i = 0; i < segments; i++) {
                double a0 = i * Math.PI * 2 / segments, a1 = (i + 1) * Math.PI * 2 / segments;
                double h0 = 1.6 + 1.4 * Math.abs(Math.sin(a0 * 7 + time * 0.5)) + 0.8 * Math.sin(a0 * 13 - time * 0.9);
                double h1 = 1.6 + 1.4 * Math.abs(Math.sin(a1 * 7 + time * 0.5)) + 0.8 * Math.sin(a1 * 13 - time * 0.9);
                Vec3 b0 = c.add(Math.cos(a0) * r, 0.05, Math.sin(a0) * r), b1 = c.add(Math.cos(a1) * r, 0.05, Math.sin(a1) * r);
                int base = argb(p.color2(), fade), tip = argb(p.color(), 0);
                float u0 = (float) (a0 * 3 - time * 0.05), u1 = (float) (a1 * 3 - time * 0.05);
                v(flame, m, b0, u0, 0, base);
                v(flame, m, b1, u1, 0, base);
                v(flame, m, b1.add(0, h1 * fade, 0), u1, 1, tip);
                v(flame, m, b0.add(0, h0 * fade, 0), u0, 1, tip);
            }
            VertexConsumer scorch = ctx.add(GWRenderTypes.SHOCKWAVE);
            ring(scorch, m, c.add(0, 0.04, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), Math.max(0, r - 2.4f), r, 72,
                    argb(p.color(), 0), argb(p.color(), fade * 0.8f));
        }
    }

    // ===================================================================== river of light
    /** pos=start · dir=end-start · a=width · color=river · color2=tracking trails · variant 0 holy, 1 dark */
    static final class Torrent extends Effects.Effect {
        Torrent(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float reach = easeOut(time / 7f);
            float fade = Mth.clamp((life - time) / 12f, 0, 1);
            float swell = 0.6f + 0.4f * easeOut(time / 4f);
            float width = p.a() * swell * (0.35f + 0.65f * fade);
            if (width < 0.05f) return;
            Vec3 start = origin(pt);
            Vec3 axis = dir.scale(reach);
            Vec3 end = start.add(axis);
            Vec3 n = dir.normalize();
            Vec3[] basis = VfxMath.basis(n);
            Matrix4f m = ctx.m();
            boolean dark = p.variant() == 1;
            float scroll = -time * 0.16f;
            float len = (float) axis.length();
            VertexConsumer beam = ctx.add(GWRenderTypes.BEAM);
            cylinder(beam, m, start, axis, width * 0.45f, width * 1.15f, 24, scroll, scroll + len / 6,
                    argb(p.color(), fade * 0.55f), argb(p.color(), fade * 0.35f), 3);
            cylinder(beam, m, start, axis, width * 0.22f, width * 0.6f, 20, scroll * 1.6f, scroll * 1.6f + len / 4,
                    argb(dark ? p.color() : 0xFFFFF8E0, fade * 0.9f), argb(p.color(), fade * 0.6f), 2);
            if (dark) {
                VertexConsumer smoke = ctx.alpha(GWRenderTypes.NOISE);
                cylinder(smoke, m, start, axis, width * 0.55f, width * 1.35f, 20, scroll, scroll + len / 5,
                        argb(0xFF0A0206, fade * 0.55f), argb(0xFF0A0206, fade * 0.25f), 2);
            }
            // turbulent river currents
            VertexConsumer currents = ctx.add(GWRenderTypes.WIND);
            for (int strand = 0; strand < 6; strand++) {
                Vec3 prev = null;
                for (int s = 0; s <= 24; s++) {
                    double u = s / 24.0;
                    double a = strand * Math.PI / 3 + u * 9 - time * 0.35;
                    double rr = width * (0.55 + 0.25 * Math.sin(u * 14 + strand + time * 0.2)) * (0.6 + u * 0.6);
                    Vec3 pnt = start.add(axis.scale(u)).add(basis[0].scale(Math.cos(a) * rr)).add(basis[1].scale(Math.sin(a) * rr));
                    if (prev != null) ribbon(currents, m, prev, pnt, width * 0.22f, width * 0.22f, (float) u * 3, (float) (u + 1 / 24.0) * 3,
                            argb(p.color(), fade * 0.45f), argb(p.color(), fade * 0.45f));
                    prev = pnt;
                }
            }
            // tracking trails racing ahead of the river
            VertexConsumer trails = ctx.add(GWRenderTypes.BEAM);
            for (int trail = 0; trail < 3; trail++) {
                Vec3 prev = null;
                for (int s = 0; s <= 30; s++) {
                    double u = s / 30.0;
                    double a = trail * Math.PI * 2 / 3 + u * 5 + time * 0.25;
                    double rr = width * 1.45;
                    Vec3 pnt = start.add(axis.scale(u)).add(basis[0].scale(Math.cos(a) * rr)).add(basis[1].scale(Math.sin(a) * rr));
                    if (prev != null) ribbon(trails, m, prev, pnt, 0.18f, 0.18f, 0, 1,
                            argb(p.color2(), fade * 0.8f * (float) u), argb(p.color2(), fade * 0.8f * (float) u));
                    prev = pnt;
                }
            }
            VertexConsumer glow = ctx.top(GWRenderTypes.GLOW);
            quad(glow, m, end, camRight.scale(width * 3.2f), camUp.scale(width * 3.2f), argb(dark ? p.color() : 0xFFFFF4D0, fade * 0.8f));
            quad(glow, m, start, camRight.scale(width * 2.2f), camUp.scale(width * 2.2f), argb(p.color(), fade * 0.7f));
        }
    }

    // ===================================================================== cross of light
    /** pos=center · dir=facing · a=size · color=outer · color2=core */
    static final class CelestialCross extends Effects.Effect {
        CelestialCross(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float grow = easeOut(time / 6f);
            float fade = Mth.clamp((life - time) / 14f, 0, 1);
            if (fade < 0.01f) return;
            Vec3 c = origin(pt);
            Vec3 face = flat(dir, new Vec3(0, 0, 1));
            Vec3 side = UP.cross(face).normalize();
            float s = p.a() * grow;
            Matrix4f m = ctx.m();
            VertexConsumer beam = ctx.add(GWRenderTypes.BEAM);
            ribbon(beam, m, c.add(0, -s * 0.4, 0), c.add(0, s * 1.6, 0), s * 0.16f, s * 0.06f, 0, 1, argb(p.color2(), fade), argb(p.color(), fade * 0.2f));
            ribbon(beam, m, c.add(0, -s * 0.4, 0), c.add(0, s * 1.6, 0), s * 0.42f, s * 0.2f, 0, 1, argb(p.color(), fade * 0.5f), argb(p.color(), 0));
            ribbon(beam, m, c.subtract(side.scale(s)).add(0, s * 0.7, 0), c.add(side.scale(s)).add(0, s * 0.7, 0), s * 0.12f, s * 0.12f, 0, 1,
                    argb(p.color2(), fade), argb(p.color2(), fade));
            ribbon(beam, m, c.subtract(side.scale(s * 1.3)).add(0, s * 0.7, 0), c.add(side.scale(s * 1.3)).add(0, s * 0.7, 0),
                    s * 0.36f, s * 0.36f, 0, 1, argb(p.color(), fade * 0.45f), argb(p.color(), fade * 0.45f));
            VertexConsumer glow = ctx.top(GWRenderTypes.GLOW);
            quad(glow, m, c.add(0, s * 0.7, 0), camRight.scale(s * 0.9f), camUp.scale(s * 0.9f), argb(p.color2(), fade * 0.8f));
        }
    }

    // ===================================================================== treasury lattice
    /** pos=center (follow) · a=size · color=lattice crimson · color2=gold orb · lattice collapses into the orb over life */
    static final class TreasuryLattice extends Effects.Effect {
        TreasuryLattice(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float t = t(pt);
            float time = time(pt);
            float open = easeOut(t / 0.25f);
            float collapse = easeInOut((t - 0.55f) / 0.35f);
            float scale = p.a() * open * (1 - collapse * 0.97f);
            Vec3 c = origin(pt);
            Matrix4f m = ctx.m();
            VertexConsumer lines = ctx.add(GWRenderTypes.BEAM);
            int crimson = argb(p.color(), Math.min(open, 1 - collapse * 0.8f) * 0.9f);
            double spin = time * 0.03;
            int lat = 6, lon = 12;
            for (int i = 1; i < lat; i++) {
                double th = Math.PI * i / lat;
                Vec3 prev = null;
                for (int j = 0; j <= lon; j++) {
                    double ph = spin + j * Math.PI * 2 / lon;
                    Vec3 pnt = c.add(Math.sin(th) * Math.cos(ph) * scale, Math.cos(th) * scale, Math.sin(th) * Math.sin(ph) * scale);
                    if (prev != null) ribbon(lines, m, prev, pnt, 0.07f, 0.07f, 0, 1, crimson, crimson);
                    prev = pnt;
                }
            }
            for (int j = 0; j < lon; j++) {
                double ph = spin + j * Math.PI * 2 / lon;
                Vec3 prev = null;
                for (int i = 0; i <= lat; i++) {
                    double th = Math.PI * i / lat;
                    Vec3 pnt = c.add(Math.sin(th) * Math.cos(ph) * scale, Math.cos(th) * scale, Math.sin(th) * Math.sin(ph) * scale);
                    if (prev != null) ribbon(lines, m, prev, pnt, 0.07f, 0.07f, 0, 1, crimson, crimson);
                    prev = pnt;
                }
            }
            float orb = Mth.clamp((t - 0.45f) / 0.3f, 0, 1) * Mth.clamp((1 - t) / 0.12f, 0, 1);
            if (orb <= 0.01f) return;
            VertexConsumer glow = ctx.top(GWRenderTypes.GLOW);
            float size = (float) (0.5 + 0.9 * orb) * (1 + 0.1f * Mth.sin(time * 1.4f));
            quad(glow, m, c, camRight.scale(size * 2.6f), camUp.scale(size * 2.6f), argb(p.color2(), orb * 0.55f));
            quad(glow, m, c, camRight.scale(size), camUp.scale(size), argb(0xFFFFF8D8, orb));
            quad(glow, m, c, camRight.scale(size * 7), camUp.scale(size * 0.2f), argb(p.color2(), orb * 0.7f));
        }
    }

    // ===================================================================== torii gate
    /** pos=base centre · dir=facing · a=height · color=lacquer · color2=glow; rises out of light, then fades */
    static final class Torii extends Effects.Effect {
        Torii(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float rise = easeOut(time / 12f);
            float fade = Mth.clamp((life - time) / 14f, 0, 1);
            if (rise < 0.01f || fade < 0.01f) return;
            float hgt = p.a() * rise;
            Vec3 base = origin(pt);
            Vec3 face = flat(dir, new Vec3(0, 0, 1));
            Vec3 side = UP.cross(face).normalize();
            Matrix4f m = ctx.m();
            double span = p.a() * 0.62, post = p.a() * 0.055;
            int lacquer = p.color(), black = 0xFF1A1414;
            VertexConsumer solid = ctx.solid(GWRenderTypes.NOISE);
            for (int s = -1; s <= 1; s += 2) {
                Vec3 foot = base.add(side.scale(s * span * 0.5));
                // posts lean inward slightly, as real torii do
                Vec3 lean = side.scale(-s * post * 0.6);
                box(solid, m, foot.add(0, hgt * 0.45, 0).add(lean.scale(0.5)), side.scale(post), UP.scale(hgt * 0.45), face.scale(post), lacquer);
                box(solid, m, foot.add(0, post * 1.2, 0), side.scale(post * 1.35), UP.scale(post * 1.2), face.scale(post * 1.35), black);
            }
            // nuki (lower tie beam) and kasagi (top lintel, black cap over a lacquered beam, ends sweeping up)
            box(solid, m, base.add(0, hgt * 0.74, 0), side.scale(span * 0.62), UP.scale(post * 0.55), face.scale(post * 0.5), lacquer);
            box(solid, m, base.add(0, hgt * 0.93, 0), side.scale(span * 0.7), UP.scale(post * 0.7), face.scale(post * 0.8), lacquer);
            for (int k = -3; k <= 3; k++) {
                double x0 = k / 3.0 * span * 0.82, x1 = (k + (k < 3 ? 1 : 0)) / 3.0 * span * 0.82;
                if (k == 3) continue;
                double lift0 = Math.pow(Math.abs(x0) / (span * 0.82), 2.2) * post * 2.6;
                double lift1 = Math.pow(Math.abs(x1) / (span * 0.82), 2.2) * post * 2.6;
                Vec3 c = base.add(side.scale((x0 + x1) / 2)).add(0, hgt + post * 0.6 + (lift0 + lift1) / 2, 0);
                box(solid, m, c, side.scale((x1 - x0) / 2 + 0.02), UP.scale(post * 0.55), face.scale(post * 1.05), black);
            }
            VertexConsumer glow = ctx.add(GWRenderTypes.BEAM);
            int g = argb(p.color2(), fade * 0.7f);
            ribbon(glow, m, base.add(side.scale(-span * 0.5)), base.add(side.scale(-span * 0.5)).add(0, hgt, 0), (float) post * 5, (float) post * 3, 0, 1, g, argb(p.color2(), 0));
            ribbon(glow, m, base.add(side.scale(span * 0.5)), base.add(side.scale(span * 0.5)).add(0, hgt, 0), (float) post * 5, (float) post * 3, 0, 1, g, argb(p.color2(), 0));
            VertexConsumer halo = ctx.add(GWRenderTypes.GLOW);
            quad(halo, m, base.add(0, hgt * 0.55, 0).subtract(face.scale(0.3)), side.scale(span * 0.55), UP.scale(hgt * 0.5), argb(p.color2(), fade * 0.35f));
        }

        private static void box(VertexConsumer out, Matrix4f m, Vec3 c, Vec3 x, Vec3 y, Vec3 z, int color) {
            Vec3[][] faces = {{x, y, z}, {x.reverse(), y, z.reverse()}, {y, z, x}, {y.reverse(), z, x.reverse()}, {z, x, y}, {z.reverse(), x, y.reverse()}};
            float[] shade = {0.86f, 0.7f, 1f, 0.5f, 0.92f, 0.78f};
            for (int i = 0; i < 6; i++) {
                int r = Mth.clamp((int) (((color >> 16) & 0xFF) * shade[i]), 0, 255);
                int gg = Mth.clamp((int) (((color >> 8) & 0xFF) * shade[i]), 0, 255);
                int b = Mth.clamp((int) ((color & 0xFF) * shade[i]), 0, 255);
                quad(out, m, c.add(faces[i][0]), faces[i][1], faces[i][2], 0xFF000000 | (r << 16) | (gg << 8) | b, 0.4f, 0.4f, 0.46f, 0.46f);
            }
        }
    }

    static int dim(int color, float k) {
        return mix(color & 0x00FFFFFF, color, k);
    }
}
