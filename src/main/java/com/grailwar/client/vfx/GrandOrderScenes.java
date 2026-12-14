package com.grailwar.client.vfx;

import com.grailwar.client.render.GWRenderTypes;
import com.grailwar.net.VfxPayload;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import static com.grailwar.client.render.Draw.*;

/**
 * Signature set pieces of the Fate/Grand Order heroes: Lilith's shears, Metatron's true form, the Chaldeas model
 * Olga Marie holds, Noah's ark and the covenant rainbow, Vortigern's pit, the bell and sword of Avalon, and Morgan's
 * unreachable Camelot with its holy spears. All original geometry, drawn in world space.
 */
final class GrandOrderScenes {
    private GrandOrderScenes() {}

    private static final Vec3 UP = new Vec3(0, 1, 0);

    private static Vec3 flat(Vec3 d) {
        Vec3 f = new Vec3(d.x, 0, d.z);
        return f.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : f.normalize();
    }

    private static Vec3 right(Vec3 f) {
        return new Vec3(-f.z, 0, f.x);
    }

    /** A flat strip from a to b, its width laid along {@code across}; u runs across, v along. */
    private static void strip(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 across, float w0, float w1, int c0, int c1) {
        Vec3 s0 = across.scale(w0 * 0.5), s1 = across.scale(w1 * 0.5);
        v(vc, m, a.subtract(s0), 0, 0, c0);
        v(vc, m, a.add(s0), 1, 0, c0);
        v(vc, m, b.add(s1), 1, 1, c1);
        v(vc, m, b.subtract(s1), 0, 1, c1);
    }

    /** A flat filled triangle sampled from the bright middle of the texture. */
    private static void tri(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 c, int ca, int cb, int cc) {
        v(vc, m, a, 0.5f, 0.5f, ca);
        v(vc, m, b, 0.5f, 0.5f, cb);
        v(vc, m, c, 0.5f, 0.5f, cc);
        v(vc, m, c, 0.5f, 0.5f, cc);
    }

    /** A filled quad sampled from the bright middle of the texture. */
    private static void fill(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int col) {
        v(vc, m, a, 0.5f, 0.5f, col);
        v(vc, m, b, 0.5f, 0.5f, col);
        v(vc, m, c, 0.5f, 0.5f, col);
        v(vc, m, d, 0.5f, 0.5f, col);
    }

    /**
     * Billboards held back and drawn together at the end of an effect. The effects share one immediate buffer, so asking
     * for a second render type ends the first; glow dots and flares therefore wait until the ribbons are done.
     */
    private static final class Sprites {
        private double[] at = new double[48];
        private float[] size = new float[16], rot = new float[16];
        private int[] col = new int[16];
        private int n;

        void add(Vec3 c, float s, float r, int color) {
            if (n == col.length) {
                at = java.util.Arrays.copyOf(at, n * 6);
                size = java.util.Arrays.copyOf(size, n * 2);
                rot = java.util.Arrays.copyOf(rot, n * 2);
                col = java.util.Arrays.copyOf(col, n * 2);
            }
            at[n * 3] = c.x;
            at[n * 3 + 1] = c.y;
            at[n * 3 + 2] = c.z;
            size[n] = s;
            rot[n] = r;
            col[n++] = color;
        }

        void flush(VfxManager.Ctx ctx, net.minecraft.resources.ResourceLocation tex) {
            if (n == 0) return;
            VertexConsumer vc = ctx.add(tex);
            for (int i = 0; i < n; i++) billboard(vc, ctx.m(), new Vec3(at[i * 3], at[i * 3 + 1], at[i * 3 + 2]), size[i], rot[i], col[i]);
            n = 0;
        }
    }

    /** A polyline of camera-facing ribbons. */
    private static void line(VertexConsumer vc, Matrix4f m, Vec3[] pts, float w, int col) {
        for (int i = 0; i + 1 < pts.length; i++) ribbon(vc, m, pts[i], pts[i + 1], w, w, 0, 1, col, col);
    }

    /** A flat feather from base to tip lying across {@code across}: widest a little past the middle, a point at the tip. */
    private static void feather(VertexConsumer vc, Matrix4f m, Vec3 base, Vec3 tip, Vec3 across, float width, int cBase, int cTip) {
        Vec3 mid = base.add(tip.subtract(base).scale(0.62));
        Vec3 h0 = across.scale(width * 0.32), h1 = across.scale(width * 0.5);
        fill(vc, m, base.add(h0), mid.add(h1), mid.subtract(h1), base.subtract(h0), cBase);
        tri(vc, m, mid.add(h1), tip, mid.subtract(h1), cBase, cTip, cBase);
    }

    /** An almond eye along {@code axis}, half-open when {@code open} is 0.5. */
    private static void eye(VertexConsumer glow, Sprites dots, Matrix4f m, Vec3 at, Vec3 axis, float size, float open,
                            int lid, int iris) {
        Vec3 a = at.subtract(axis.scale(size)), b = at.add(axis.scale(size));
        float w = size * 1.6f * open;
        ribbon(glow, m, a, at, 0.01f, w, 0, 0.5f, lid, lid);
        ribbon(glow, m, at, b, w, 0.01f, 0.5f, 1, lid, lid);
        if (open > 0.2f) dots.add(at, size * 0.9f * open, 0, iris);
    }

    // ===================================================================== Lilith
    /**
     * pos=target centre · dir=Lilith to target · a=blade length · color=edge · color2=steel. A pair of shears taller
     * than a man opens around the victim, trembles, and snaps shut; the cut flashes as an X.
     */
    static final class LilithShears extends Effects.Effect {
        LilithShears(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = time / life;
            float k = easeOut(time / 5f) * Mth.clamp((life - time) / 8f, 0, 1);
            if (k < 0.01f) return;
            Matrix4f m = ctx.m();
            Sprites flares = new Sprites();
            Vec3 f = flat(normal()), side = right(f);
            float len = p.a();
            Vec3 target = origin(pt);
            Vec3 pivot = target.subtract(f.scale(len * 0.38));
            float snap = 0.52f, close = 0.07f;
            double wide = Math.toRadians(46);
            double open = t < snap - close
                    ? wide * easeOut(t / (snap - close)) + Math.sin(time * 1.9) * 0.035
                    : wide * Mth.clamp((snap - t) / close, 0, 1);
            int body = argb(p.color2(), k * 0.92f), edge = argb(p.color(), k), white = argb(0xFFFFF4FA, k);
            // the steel first, then the glow: one render type at a time in the shared buffer
            VertexConsumer steel = ctx.alpha(GWRenderTypes.BEAM);
            for (int s = -1; s <= 1; s += 2) {
                Vec3[] b = blade(pivot, f, side, open, s, len);
                fill(steel, m, pivot, b[1], b[2], b[3], body);
                tri(steel, m, b[3], b[2], b[0], body, body, body);
            }
            VertexConsumer glow = ctx.add(GWRenderTypes.BEAM);
            for (int s = -1; s <= 1; s += 2) {
                Vec3[] b = blade(pivot, f, side, open, s, len);
                Vec3 tip = b[0], back = b[1], spineMid = b[2], bd = b[4], perp = b[5];
                ribbon(glow, m, pivot, tip, 0.55f, 0.08f, 0, 1, edge, white);
                ribbon(glow, m, back, spineMid, 0.08f, 0.05f, 0, 1, argb(p.color(), k * 0.35f), argb(p.color(), k * 0.2f));
                ribbon(glow, m, spineMid, tip, 0.05f, 0.02f, 0, 1, argb(p.color(), k * 0.2f), edge);
                // ring handle behind the pivot
                Vec3 grip = pivot.subtract(bd.scale(len * 0.2)).add(perp.scale(-len * 0.06));
                ring(glow, m, grip, bd, perp, len * 0.07f, len * 0.095f, 24, argb(p.color(), k * 0.85f), argb(p.color(), k * 0.3f));
            }
            flares.add(pivot, len * 0.07f, time * 0.2f, argb(0xFFFFC0E0, k));
            // the cut: an X of light on the victim the instant the blades meet
            if (t > snap - 0.02f) {
                float q = Mth.clamp((t - snap + 0.02f) / 0.2f, 0, 1);
                float a = (1 - q) * k;
                for (int s = -1; s <= 1; s += 2) {
                    Vec3 d = side.scale(0.7).add(UP.scale(s * 0.7)).normalize().scale(len * (0.35 + q * 0.5));
                    ribbon(glow, m, target.subtract(d), target.add(d), 0.4f * (1 - q) + 0.05f, 0.4f * (1 - q) + 0.05f, 0, 1,
                            argb(0xFFFFF4FA, a), argb(p.color(), a));
                }
                flares.add(target, len * 0.35f * (1 - q * 0.5f), 0, argb(p.color(), a));
            }
            flares.flush(ctx, GWRenderTypes.FLARE);
        }
    }

    /** One blade of the shears: tip, back of the pivot, spine middle, edge middle, blade direction, blade normal. */
    private static Vec3[] blade(Vec3 pivot, Vec3 f, Vec3 side, double open, int s, float len) {
        Vec3 bd = f.scale(Math.cos(open)).add(UP.scale(s * Math.sin(open))).normalize();
        Vec3 perp = side.cross(bd).normalize();
        if (perp.dot(UP) * s > 0) perp = perp.scale(-1);
        Vec3 tip = pivot.add(bd.scale(len));
        Vec3 back = pivot.subtract(perp.scale(len * 0.13));
        // the blade: inner edge pivot to tip, spine curving back to meet it at the point
        Vec3 spineMid = pivot.add(bd.scale(len * 0.55)).subtract(perp.scale(len * 0.08));
        return new Vec3[]{tip, back, spineMid, pivot.add(bd.scale(len * 0.55)), bd, perp};
    }

    // ===================================================================== Metatron
    /**
     * pos=centre of the angel · dir=facing · a=scale · color=gold · color2=white. The form people imagine as the most
     * exalted angel: seventy-two wings in three rings, every feather full of opening eyes, a halo and crown, the
     * forty-nine gems turning around it and light falling to the ground beneath.
     */
    static final class MetatronSeraph extends Effects.Effect {
        MetatronSeraph(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float grow = easeOut(time / 26f);
            float k = Mth.clamp(time / 6f, 0, 1) * Mth.clamp((life - time) / 16f, 0, 1);
            if (k < 0.01f) return;
            Matrix4f m = ctx.m();
            Sprites flares = new Sprites();
            Vec3 f = flat(normal()), side = right(f), c = origin(pt);
            float R = p.a();
            int gold = p.color(), white = p.color2();
            // a solid veil under each wing first, so the wings read even against a bright gold sky
            VertexConsumer veil = ctx.alpha(GWRenderTypes.BEAM);
            for (int layer = 0; layer < 3; layer++) {
                for (int i = 0; i < 24; i++) {
                    double a = (i + layer / 3.0) * Math.PI * 2 / 24 + Math.sin(time * 0.03 + layer) * 0.05 + time * 0.002 * (layer - 1);
                    float len = R * (0.42f + 0.24f * layer) * grow * (0.88f + 0.12f * (float) Math.sin(i * 1.7 + layer));
                    Vec3 d = side.scale(Math.cos(a)).add(UP.scale(Math.sin(a)));
                    Vec3 base = c.add(d.scale(R * 0.2)).subtract(f.scale(layer * 0.5));
                    Vec3 tip = base.add(d.scale(len)).subtract(f.scale(len * 0.12)).add(UP.scale(len * 0.08));
                    float wa = R * 0.13f * (1 - layer * 0.2f);
                    feather(veil, m, base, tip, d.cross(f).normalize(), wa, argb(0xFF6A420E, k * (0.82f - layer * 0.12f)), argb(0xFFE8C060, k * 0.3f));
                }
            }
            VertexConsumer glow = ctx.add(GWRenderTypes.BEAM);
            Sprites dots = new Sprites();
            for (int layer = 0; layer < 3; layer++) {
                for (int i = 0; i < 24; i++) {
                    double a = (i + layer / 3.0) * Math.PI * 2 / 24 + Math.sin(time * 0.03 + layer) * 0.05 + time * 0.002 * (layer - 1);
                    float len = R * (0.42f + 0.24f * layer) * grow * (0.88f + 0.12f * (float) Math.sin(i * 1.7 + layer));
                    Vec3 d = side.scale(Math.cos(a)).add(UP.scale(Math.sin(a)));
                    Vec3 base = c.add(d.scale(R * 0.2)).subtract(f.scale(layer * 0.5));
                    Vec3 tip = base.add(d.scale(len)).subtract(f.scale(len * 0.12)).add(UP.scale(len * 0.08));
                    float wa = R * 0.13f * (1 - layer * 0.2f);
                    feather(glow, m, base, tip, d.cross(f).normalize(), wa, argb(gold, k * (0.24f - layer * 0.04f)), argb(white, k * 0.08f));
                    ribbon(glow, m, base, tip, 0.9f, 0.2f, 0, 1, argb(white, k * 0.8f), argb(gold, k * 0.35f));
                    for (int e = 1; e <= 3; e++) {
                        Vec3 ep = base.add(tip.subtract(base).scale(e / 4.0));
                        float blink = 0.15f + 0.85f * (float) Math.abs(Math.sin(time * 0.08 + i * 1.3 + e * 2.1 + layer * 0.7));
                        eye(glow, dots, m, ep, d, R * 0.04f * (1.2f - layer * 0.15f), blink * grow,
                                argb(white, k * 0.85f), argb(gold, k));
                    }
                }
            }
            // halo over the head and a crown of light inside it
            Vec3 head = c.add(UP.scale(R * 0.2));
            ring(glow, m, head, side, f, R * 0.16f * grow, R * 0.19f * grow, 48, argb(gold, k), argb(gold, 0));
            ring(glow, m, c, side, UP, R * 0.24f * grow, R * 0.27f * grow, 64, argb(white, k * 0.7f), argb(gold, 0));
            for (int s = 0; s < 7; s++) {
                double a = s * Math.PI * 2 / 7 + time * 0.01;
                Vec3 foot = head.add(side.scale(Math.cos(a) * R * 0.17)).add(f.scale(Math.sin(a) * R * 0.17));
                ribbon(glow, m, foot, foot.add(UP.scale(R * 0.09 * grow)), 0.18f, 0.02f, 0, 1, argb(gold, k), argb(white, k * 0.4f));
            }
            // forty-nine gems in slow orbit
            int[] gem = {0xFFFFE08A, 0xFFFFFFFF, 0xFF8FD3FF, 0xFFFF8A9A};
            for (int g = 0; g < 49; g++) {
                double a = g * Math.PI * 2 / 49 + time * 0.012;
                double rr = R * (0.36 + 0.04 * (g % 3));
                Vec3 at = c.add(side.scale(Math.cos(a) * rr)).add(UP.scale(Math.sin(a) * rr)).add(f.scale(0.3));
                dots.add(at, R * 0.025f * grow, 0, argb(gem[g % 4], k));
            }
            flares.add(c, R * 0.14f * grow, time * 0.01f, argb(white, k));
            // light falling to the ground beneath
            for (int r = 0; r < 9; r++) {
                Vec3 foot = c.add(side.scale((r - 4) * R * 0.09)).subtract(UP.scale(R * 1.4)).add(f.scale(R * 0.25));
                ribbon(glow, m, c, foot, R * 0.05f, R * 0.18f, 0, 1, argb(white, k * 0.22f), argb(gold, 0));
            }
            dots.flush(ctx, GWRenderTypes.GLOW);
            flares.flush(ctx, GWRenderTypes.FLARE);
        }
    }

    // ===================================================================== U-Olga Marie
    /**
     * pos=globe centre · a=radius · color=ocean · color2=lights; variant 1 = it splits open at the end. A model of
     * the planet like Chaldeas: a turning sea under a gold graticule and armillary rings, its cities' lights going
     * out one by one as the simulation of the end runs.
     */
    static final class ChaldeasGlobe extends Effects.Effect {
        private final Vec3[] cities;
        private final float[] goesOut;

        ChaldeasGlobe(VfxPayload p, ClientLevel level) {
            super(p, level);
            RandomSource r = RandomSource.create(77);
            cities = new Vec3[180];
            goesOut = new float[180];
            for (int i = 0; i < 180; i++) {
                int cl = i / 20;
                double th = 0.5 + (cl * 1.37 % 2.2) + r.nextGaussian() * 0.16, ph = cl * 2.1 + r.nextGaussian() * 0.22;
                cities[i] = new Vec3(Math.sin(th) * Math.cos(ph), Math.cos(th), Math.sin(th) * Math.sin(ph)).normalize();
                goesOut[i] = 0.34f + r.nextFloat() * 0.38f;
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = time / life;
            float grow = 0.12f + 0.88f * easeOut(time / 22f);
            float k = Mth.clamp(time / 5f, 0, 1) * Mth.clamp((life - time) / 10f, 0, 1);
            if (k < 0.01f) return;
            Matrix4f m = ctx.m();
            Sprites flares = new Sprites();
            Vec3 c = origin(pt);
            float r = p.a() * grow;
            double spin = time * 0.018;
            Vec3 ex = new Vec3(Math.cos(spin), 0, Math.sin(spin)), ez = new Vec3(-Math.sin(spin), 0, Math.cos(spin));
            if (cam.distanceToSqr(c) > r * r) {
                Effects.Dome.sphere(ctx.add(GWRenderTypes.NOISE), m, c, r, time, p.color(), k * 0.45f, 2, 1, 0.01f, true);
            }
            VertexConsumer glow = ctx.add(GWRenderTypes.BEAM);
            int gold = argb(0xFFFFD27A, k * 0.75f), gold0 = argb(0xFFFFD27A, k * 0.15f);
            for (int lat = -2; lat <= 2; lat++) {
                double a = lat * Math.PI / 6;
                float rr = (float) Math.cos(a) * r;
                ring(glow, m, c.add(0, Math.sin(a) * r, 0), ex, ez, rr - 0.05f, rr + 0.05f, 48, gold, gold);
            }
            for (int lon = 0; lon < 6; lon++) {
                double a = spin + lon * Math.PI / 6;
                ring(glow, m, c, new Vec3(Math.cos(a), 0, Math.sin(a)), UP, r - 0.05f, r + 0.05f, 48, gold, gold);
            }
            // armillary rings at three tilts
            for (int i = 0; i < 3; i++) {
                double tilt = 0.5 + i * 0.6, turn = time * (0.012 + i * 0.006) + i * 2.1;
                Vec3 a1 = new Vec3(Math.cos(turn), 0, Math.sin(turn));
                Vec3 a2 = UP.scale(Math.cos(tilt)).add(new Vec3(-Math.sin(turn), 0, Math.cos(turn)).scale(Math.sin(tilt)));
                float rr = r * (1.22f + i * 0.13f);
                ring(glow, m, c, a1, a2, rr - 0.09f, rr + 0.09f, 72, argb(0xFFFFD27A, k * 0.9f), gold0);
            }
            // the lights of human history, going out
            Sprites dots = new Sprites();
            for (int i = 0; i < cities.length; i++) {
                Vec3 n = cities[i];
                Vec3 rot = new Vec3(n.x * Math.cos(spin) - n.z * Math.sin(spin), n.y, n.x * Math.sin(spin) + n.z * Math.cos(spin));
                float out = goesOut[i];
                float lit = t < out ? 1 : Mth.clamp(1 - (t - out) * 25, 0, 1);
                if (t > out - 0.03f && t < out) lit = 2.2f;
                if (lit <= 0) continue;
                dots.add(c.add(rot.scale(r * 1.01)), r * 0.035f * Math.min(lit, 1.6f), 0, argb(p.color2(), k * Math.min(lit, 1)));
            }
            if (p.variant() == 1 && t > 0.7f) {
                float q = (t - 0.7f) / 0.3f;
                RandomSource rs = RandomSource.create(5);
                VertexConsumer hot = ctx.add(GWRenderTypes.BEAM);
                for (int i = 0; i < 12; i++) {
                    Vec3 start = new Vec3(rs.nextGaussian(), rs.nextGaussian(), rs.nextGaussian()).normalize();
                    Vec3 tangent = start.cross(new Vec3(rs.nextGaussian(), rs.nextGaussian(), rs.nextGaussian())).normalize();
                    Vec3 prev = c.add(start.scale(r * 1.02));
                    int steps = 10;
                    for (int s = 1; s <= steps; s++) {
                        double ang = s / (double) steps * q * 1.4;
                        Vec3 dir = start.scale(Math.cos(ang)).add(tangent.scale(Math.sin(ang)));
                        Vec3 next = c.add(dir.scale(r * 1.02));
                        ribbon(hot, m, prev, next, 0.35f, 0.35f, 0, 1, argb(0xFFFFF2D0, k), argb(p.color2(), k));
                        prev = next;
                    }
                }
                flares.add(c, r * (0.4f + q * 1.6f), time * 0.02f, argb(0xFFFFF2D0, k * q));
            }
            dots.flush(ctx, GWRenderTypes.GLOW);
            flares.flush(ctx, GWRenderTypes.FLARE);
        }
    }

    // ===================================================================== Nemo / Noah
    /**
     * pos=start · dir=start to end · a=hull length · color=hull light · color2=water; variant 1 = the covenant rainbow
     * over pos with radius a. The ark is a hull of light over a rolling flood, cabins lit, a golden ram at its bow.
     */
    static final class NoahArk extends Effects.Effect {
        NoahArk(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            if (p.variant() == 1) {
                rainbow(ctx, pt);
                return;
            }
            float time = time(pt);
            float k = Mth.clamp(time / 8f, 0, 1) * Mth.clamp((life - time) / 12f, 0, 1);
            if (k < 0.01f) return;
            Matrix4f m = ctx.m();
            Vec3 travel = dir;
            Vec3 f = flat(travel), side = right(f);
            float L = p.a(), W = L * 0.17f, H = L * 0.11f;
            float q = easeInOut(Mth.clamp(time / (life * 0.82f), 0, 1));
            Vec3 c = origin(pt).add(travel.scale(q)).add(0, Math.sin(time * 0.15) * 0.25, 0);
            double roll = Math.sin(time * 0.11) * 0.04;
            Vec3 up = UP.add(side.scale(roll)).normalize();
            VertexConsumer glow = ctx.add(GWRenderTypes.BEAM);
            VertexConsumer body = ctx.add(GWRenderTypes.BEAM);
            int hull = p.color(), water = p.color2();
            int n = 12;
            Vec3[][] gun = new Vec3[2][n + 1], keel = new Vec3[2][n + 1];
            for (int i = 0; i <= n; i++) {
                double s = i / (double) n * 2 - 1;
                double width = W * Math.sqrt(Math.max(0, 1 - Math.pow(Math.abs(s), 3.5)));
                double lift = Math.pow(Math.abs(s), 3) * H * 0.6;
                Vec3 along = c.add(f.scale(s * L * 0.5));
                for (int sd = 0; sd < 2; sd++) {
                    double sign = sd == 0 ? -1 : 1;
                    gun[sd][i] = along.add(side.scale(sign * width)).add(up.scale(H + lift));
                    keel[sd][i] = along.add(side.scale(sign * width * 0.55)).add(up.scale(lift * 0.8));
                }
            }
            for (int sd = 0; sd < 2; sd++) {
                for (int i = 0; i < n; i++) {
                    fill(body, m, keel[sd][i], keel[sd][i + 1], gun[sd][i + 1], gun[sd][i], argb(hull, k * 0.2f));
                    ribbon(glow, m, gun[sd][i], gun[sd][i + 1], 0.22f, 0.22f, 0, 1, argb(hull, k), argb(hull, k));
                    ribbon(glow, m, keel[sd][i], keel[sd][i + 1], 0.14f, 0.14f, 0, 1, argb(hull, k * 0.6f), argb(hull, k * 0.6f));
                    ribbon(glow, m, keel[sd][i], gun[sd][i], 0.08f, 0.08f, 0, 1, argb(hull, k * 0.45f), argb(hull, k * 0.7f));
                }
            }
            // the house on her deck: three storeys, every window lit
            Vec3 deck = c.add(up.scale(H));
            float hl = L * 0.26f, hw = W * 0.7f;
            Sprites dots = new Sprites();
            for (int storey = 0; storey < 3; storey++) {
                float y0 = storey * H * 0.55f, y1 = y0 + H * 0.5f, inset = storey * 0.12f;
                Vec3[] box = new Vec3[4];
                for (int corner = 0; corner < 4; corner++) {
                    double sx = (corner == 0 || corner == 3) ? -1 : 1, sz = corner < 2 ? -1 : 1;
                    box[corner] = deck.add(f.scale(sx * hl * (1 - inset))).add(side.scale(sz * hw * (1 - inset)));
                }
                for (int e = 0; e < 4; e++) {
                    Vec3 a0 = box[e].add(up.scale(y0)), a1 = box[(e + 1) % 4].add(up.scale(y0));
                    Vec3 b0 = box[e].add(up.scale(y1)), b1 = box[(e + 1) % 4].add(up.scale(y1));
                    fill(body, m, a0, a1, b1, b0, argb(hull, k * 0.16f));
                    ribbon(glow, m, b0, b1, 0.12f, 0.12f, 0, 1, argb(hull, k * 0.9f), argb(hull, k * 0.9f));
                    for (int w = 1; w < 5; w++) {
                        Vec3 win = a0.add(a1.subtract(a0).scale(w / 5.0)).add(up.scale((y1 - y0) * 0.5f));
                        dots.add(win, 0.16f, 0, argb(0xFFFFE6A8, k * (0.7f + 0.3f * (float) Math.sin(time * 0.3 + w + storey))));
                    }
                }
            }
            // the great ram at her bow
            Vec3 bow = c.add(f.scale(L * 0.5)).add(up.scale(H * 0.55));
            Vec3 ramTip = bow.add(f.scale(L * 0.14));
            tri(body, m, bow.add(side.scale(W * 0.3)), bow.subtract(side.scale(W * 0.3)), ramTip, argb(0xFFFFD86A, k * 0.6f), argb(0xFFFFD86A, k * 0.6f), argb(0xFFFFFFFF, k));
            ribbon(glow, m, bow, ramTip, 0.6f, 0.05f, 0, 1, argb(0xFFFFD86A, k), argb(0xFFFFFFFF, k));
            // the flood under her and the wave at her bow
            for (int sd = -1; sd <= 1; sd += 2) {
                for (int w = 0; w < 4; w++) {
                    float phase = (time * 0.06f + w * 0.25f) % 1f;
                    Vec3 a = bow.subtract(up.scale(H * 0.6)).subtract(f.scale(L * phase * 0.9));
                    Vec3 b = a.add(side.scale(sd * (W + phase * W * 3))).subtract(f.scale(L * 0.2));
                    ribbon(glow, m, a, b, 0.5f, 1.2f * (1 - phase), 0, 1, argb(water, k * (1 - phase) * 0.8f), argb(0xFFFFFFFF, 0));
                }
            }
            Vec3 sea = c.subtract(up.scale(0.2));
            ring(glow, m, sea, f, side, 0, L * 0.75f, 48, argb(water, k * 0.35f), argb(water, 0));
            RandomSource rs = RandomSource.create(seed);
            for (int i = 0; i < 40; i++) {
                Vec3 at = c.add(f.scale((rs.nextFloat() - 0.5) * L)).add(side.scale((rs.nextFloat() - 0.5) * W * 3))
                        .add(up.scale(rs.nextFloat() * H * 3));
                float tw = (float) Math.abs(Math.sin(time * 0.25 + i * 1.7));
                dots.add(at, 0.14f + tw * 0.12f, 0, argb(0xFFFFFFFF, k * tw));
            }
            dots.flush(ctx, GWRenderTypes.GLOW);
        }

        private void rainbow(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float k = easeOut(time / 20f) * Mth.clamp((life - time) / 20f, 0, 1);
            if (k < 0.01f) return;
            Matrix4f m = ctx.m();
            Vec3 f = flat(normal()), side = right(f), c = origin(pt);
            int[] bands = {0xFFFF5A5A, 0xFFFFA34A, 0xFFFFE65A, 0xFF6ADB7A, 0xFF5AB8FF, 0xFF6A6AFF, 0xFFB57BFF};
            VertexConsumer glow = ctx.add(GWRenderTypes.BEAM);
            float R = p.a();
            float reveal = easeOut(time / 26f);
            for (int b = 0; b < bands.length; b++) {
                float rr = R * (1 - b * 0.03f);
                int segs = 40;
                Vec3 prev = null;
                for (int s = 0; s <= segs * reveal; s++) {
                    double a = Math.PI * s / segs;
                    Vec3 at = c.add(side.scale(-Math.cos(a) * rr)).add(UP.scale(Math.sin(a) * rr));
                    if (prev != null) ribbon(glow, m, prev, at, R * 0.035f, R * 0.035f, 0, 1, argb(bands[b], k * 0.6f), argb(bands[b], k * 0.6f));
                    prev = at;
                }
            }
        }
    }

    // ===================================================================== Oberon
    /**
     * pos=ground centre · a=radius · color=rim glow · color2=moth dust. The dream drops away into a lightless pit:
     * rings slide down into it, the abyss insect's turning teeth line its throat and moths spiral in.
     */
    static final class VortigernAbyss extends Effects.Effect {
        VortigernAbyss(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float open = easeOut(time / 18f);
            float k = Mth.clamp(time / 4f, 0, 1) * Mth.clamp((life - time) / 14f, 0, 1);
            if (k < 0.01f) return;
            Matrix4f m = ctx.m();
            Vec3 c = origin(pt).add(0, 0.06, 0);
            Vec3 ex = new Vec3(1, 0, 0), ez = new Vec3(0, 0, 1);
            float R = p.a() * open;
            VertexConsumer dark = ctx.alpha(GWRenderTypes.BEAM);
            // the pit itself: black at its heart, soft at its lip
            for (int i = 0; i < 48; i++) {
                double a0 = i * Math.PI * 2 / 48, a1 = (i + 1) * Math.PI * 2 / 48;
                Vec3 o0 = c.add(Math.cos(a0) * R, 0, Math.sin(a0) * R), o1 = c.add(Math.cos(a1) * R, 0, Math.sin(a1) * R);
                Vec3 i0 = c.add(Math.cos(a0) * R * 0.85, 0.01, Math.sin(a0) * R * 0.85), i1 = c.add(Math.cos(a1) * R * 0.85, 0.01, Math.sin(a1) * R * 0.85);
                v(dark, m, c.add(0, 0.01, 0), 0.5f, 0.5f, argb(0xFF000000, k * 0.97f));
                v(dark, m, i0, 0.5f, 0.5f, argb(0xFF000000, k * 0.97f));
                v(dark, m, i1, 0.5f, 0.5f, argb(0xFF000000, k * 0.97f));
                v(dark, m, i1, 0.5f, 0.5f, argb(0xFF000000, k * 0.97f));
                fill(dark, m, i0, o0, o1, i1, argb(0xFF000000, k * 0.5f));
            }
            VertexConsumer glow = ctx.add(GWRenderTypes.BEAM);
            ring(glow, m, c.add(0, 0.03, 0), ex, ez, R * 0.97f, R * 1.08f, 96, argb(p.color(), k), argb(p.color(), 0));
            // rings sliding down the throat, giving the drop its depth
            for (int i = 0; i < 7; i++) {
                float ph = (time * 0.025f + i / 7f) % 1f;
                float rr = R * (1 - ph) * 0.95f;
                ring(glow, m, c.add(0, 0.04, 0), ex, ez, rr * 0.97f, rr, 64, argb(p.color(), k * (1 - ph) * 0.6f), argb(p.color(), k * (1 - ph) * 0.25f));
            }
            // three turning rows of teeth, alternate directions
            for (int row = 0; row < 3; row++) {
                int teeth = 34 - row * 8;
                float rr = R * (0.9f - row * 0.24f);
                double turn = time * 0.02 * (row % 2 == 0 ? 1 : -1.4);
                for (int i = 0; i < teeth; i++) {
                    double a0 = i * Math.PI * 2 / teeth + turn, a1 = (i + 1) * Math.PI * 2 / teeth + turn, am = (a0 + a1) / 2 + 0.25;
                    Vec3 b0 = c.add(Math.cos(a0) * rr, 0.05, Math.sin(a0) * rr), b1 = c.add(Math.cos(a1) * rr, 0.05, Math.sin(a1) * rr);
                    Vec3 tip = c.add(Math.cos(am) * rr * 0.78, 0.05, Math.sin(am) * rr * 0.78);
                    int tooth = argb(0xFFE8E2F0, k * 0.55f);
                    ribbon(glow, m, b0, tip, 0.1f, 0.03f, 0, 1, tooth, argb(p.color(), k * 0.3f));
                    ribbon(glow, m, b1, tip, 0.1f, 0.03f, 0, 1, tooth, argb(p.color(), k * 0.3f));
                }
            }
            // moths spiralling in, wings beating, scale dust shed behind them
            Sprites dots = new Sprites();
            for (int i = 0; i < 46; i++) {
                float life01 = (time * 0.006f * (1 + i % 3 * 0.4f) + i / 46f) % 1f;
                double ang = i * 2.4 + time * 0.05 * (1 + i % 4 * 0.3);
                float rr = p.a() * (1.25f - life01 * 1.25f);
                Vec3 at = c.add(Math.cos(ang) * rr, 0.4 + (1 - life01) * 5.5 + Math.sin(time * 0.2 + i) * 0.3, Math.sin(ang) * rr);
                Vec3 head = new Vec3(-Math.sin(ang), 0, Math.cos(ang));
                Vec3 wingSide = head.cross(UP).normalize();
                float flap = (float) Math.sin(time * 1.1 + i * 2.3);
                float size = 0.38f * (1 - life01 * 0.5f);
                int wing = argb(p.color2(), k * (1 - life01 * 0.7f) * 0.8f);
                for (int s = -1; s <= 1; s += 2) {
                    Vec3 w = wingSide.scale(s * size).add(UP.scale(flap * size * 0.7));
                    tri(glow, m, at, at.add(w).add(head.scale(size * 0.6)), at.add(w.scale(0.8)).subtract(head.scale(size * 0.5)), wing, argb(p.color2(), 0), argb(p.color2(), 0));
                }
                dots.add(at.subtract(head.scale(0.5)), 0.06f, 0, argb(p.color2(), k * 0.7f));
            }
            dots.flush(ctx, GWRenderTypes.GLOW);
        }
    }

    // ===================================================================== Castoria
    /**
     * pos=ground centre · a=radius · color=gold · color2=blue. A star of hope above, the bell of paradise ringing out
     * in rings of light, flowers opening across the field and the sword of selection standing at the centre.
     */
    static final class AvalonBell extends Effects.Effect {
        AvalonBell(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = time / life;
            float k = Mth.clamp(time / 6f, 0, 1) * Mth.clamp((life - time) / 14f, 0, 1);
            if (k < 0.01f) return;
            Matrix4f m = ctx.m();
            Sprites flares = new Sprites();
            Vec3 c = origin(pt);
            float R = p.a();
            int gold = p.color(), blue = p.color2(), white = 0xFFFFFFFF;
            VertexConsumer glow = ctx.add(GWRenderTypes.BEAM);
            Sprites dots = new Sprites();
            Vec3 ex = new Vec3(1, 0, 0), ez = new Vec3(0, 0, 1);
            // the star of hope
            Vec3 star = c.add(0, R * 0.85, 0);
            float sz = R * 0.45f * easeOut(time / 18f);
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4 + time * 0.01;
                float len = sz * (i % 2 == 0 ? 1f : 0.5f);
                Vec3 d = viewAxis(a).scale(len);
                ribbon(glow, m, star.subtract(d), star.add(d), 0.3f, 0.3f, 0, 1, argb(white, k * 0.2f), argb(white, k * 0.2f));
                ribbon(glow, m, star, star.add(d), sz * 0.08f, 0.02f, 0, 1, argb(white, k), argb(gold, 0));
            }
            flares.add(star, sz * 0.5f, time * 0.02f, argb(white, k));
            // its light comes down and stands up as the sword of selection
            float sword = Mth.clamp((t - 0.18f) / 0.2f, 0, 1);
            if (sword > 0) {
                Vec3 ground = c.add(0, 0.2, 0);
                Vec3 top = ground.add(0, R * 0.55 * easeOut(sword), 0);
                ribbon(glow, m, star, top, 0.6f * (1 - sword) + 0.05f, 0.9f, 0, 1, argb(white, k * (1 - sword) * 0.8f), argb(blue, k * 0.3f));
                ribbon(glow, m, ground, top, 0.9f, 0.08f, 0, 1, argb(white, k), argb(blue, k * 0.9f));
                ribbon(glow, m, ground, top, 2.4f, 0.2f, 0, 1, argb(blue, k * 0.35f), argb(blue, 0));
                Vec3 guard = top.subtract(0, R * 0.55 * easeOut(sword) - 1.4, 0);
                Vec3 across = camRight.scale(1.3);
                ribbon(glow, m, guard.subtract(across), guard.add(across), 0.35f, 0.35f, 0, 1, argb(gold, k), argb(gold, k));
                dots.add(guard.add(0, 0.6, 0), 0.5f, 0, argb(blue, k));
            }
            // the bell: rings of light washing out over the field each time it tolls
            for (int toll = 0; toll < 5; toll++) {
                float start = 0.2f + toll * 0.13f;
                float q = (t - start) / 0.22f;
                if (q <= 0 || q >= 1) continue;
                float rr = R * 1.3f * easeOut(q);
                ring(glow, m, c.add(0, 0.15, 0), ex, ez, rr * 0.92f, rr, 96, argb(gold, k * (1 - q)), argb(white, k * (1 - q) * 0.5f));
                ring(glow, m, c.add(0, 1.6 + q * 2, 0), ex, ez, rr * 0.7f * 0.95f, rr * 0.7f, 64, argb(blue, k * (1 - q) * 0.6f), argb(blue, 0));
            }
            // flowers opening outward from the sword
            int[] petals = {0xFFFFFFFF, 0xFFBFE2FF, 0xFFFFF0B0, 0xFFDCC8FF};
            for (int i = 0; i < 150; i++) {
                double ang = i * 2.39996, dist = Math.sqrt((i + 0.5) / 150.0) * R;
                float bloom = Mth.clamp((t - 0.22f - (float) (dist / R) * 0.3f) / 0.12f, 0, 1);
                if (bloom <= 0) continue;
                Vec3 at = c.add(Math.cos(ang) * dist, 0.1, Math.sin(ang) * dist);
                float ps = 0.22f * easeOut(bloom);
                int col = argb(petals[i % 4], k * 0.85f);
                for (int pp = 0; pp < 5; pp++) {
                    double pa = pp * Math.PI * 2 / 5 + i;
                    Vec3 pd = new Vec3(Math.cos(pa), 0.25, Math.sin(pa));
                    strip(glow, m, at, at.add(pd.scale(ps)), new Vec3(-Math.sin(pa), 0, Math.cos(pa)), ps * 0.6f, ps * 0.2f, col, col);
                }
                dots.add(at.add(0, 0.05, 0), 0.05f, 0, argb(gold, k));
            }
            // petals and motes rising
            RandomSource rs = RandomSource.create(seed);
            for (int i = 0; i < 60; i++) {
                double ang = rs.nextDouble() * Math.PI * 2, dist = rs.nextDouble() * R;
                float rise = (time * 0.02f + rs.nextFloat()) % 1f;
                Vec3 at = c.add(Math.cos(ang) * dist, rise * 7, Math.sin(ang) * dist);
                dots.add(at, 0.1f, 0, argb(i % 2 == 0 ? gold : white, k * (1 - rise)));
            }
            dots.flush(ctx, GWRenderTypes.GLOW);
            flares.flush(ctx, GWRenderTypes.FLARE);
        }

        /** A direction in the camera's view plane at angle a, so the star always faces the viewer. */
        private static Vec3 viewAxis(double a) {
            return camRight.scale(Math.cos(a)).add(camUp.scale(Math.sin(a)));
        }
    }

    // ===================================================================== Morgan
    /**
     * pos=castle base · dir=facing · a=scale · color=stone · color2=glow; variant 1 = a holy spear flying from pos
     * along dir. The white castle she could never enter stands far off in the sky, hazy and unreachable; her
     * spears come down out of it.
     */
    static final class LordlessCamelot extends Effects.Effect {
        LordlessCamelot(VfxPayload p, ClientLevel level) { super(p, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            if (p.variant() == 1) {
                spear(ctx, pt);
                return;
            }
            float time = time(pt);
            float k = easeOut(time / 18f) * Mth.clamp((life - time) / 16f, 0, 1);
            if (k < 0.01f) return;
            Matrix4f m = ctx.m();
            Vec3 f = flat(normal()), side = right(f), base = origin(pt);
            float S = p.a();
            VertexConsumer body = ctx.add(GWRenderTypes.BEAM);
            VertexConsumer glow = ctx.add(GWRenderTypes.BEAM);
            Sprites dots = new Sprites();
            float shimmer = 0.85f + 0.15f * (float) Math.sin(time * 0.37);
            for (int layer = 2; layer >= 0; layer--) {
                float scale = S * (1 + layer * 0.22f);
                Vec3 origin = base.subtract(f.scale(layer * S * 0.25)).add(0, layer * S * 0.04, 0);
                float a = k * shimmer * (layer == 0 ? 1f : 0.35f / layer);
                castle(body, glow, dots, m, origin, side, scale, a, p.color(), p.color2(), layer == 0);
            }
            // mist at its feet
            for (int i = 0; i < 6; i++) {
                Vec3 y = base.add(0, S * (0.02 + i * 0.015), 0).subtract(f.scale(i * 0.5));
                ribbon(glow, m, y.subtract(side.scale(S * 1.2)), y.add(side.scale(S * 1.2)), S * 0.08f, S * 0.08f, 0, 1,
                        argb(p.color(), k * 0.12f), argb(p.color(), k * 0.12f));
            }
            dots.flush(ctx, GWRenderTypes.GLOW);
        }

        /** A white castle in the plane facing the viewer: curtain wall, four towers, the keep and its spire. */
        private static void castle(VertexConsumer body, VertexConsumer glow, Sprites dots, Matrix4f m, Vec3 o, Vec3 side,
                                   float S, float a, int stone, int light, boolean front) {
            float[][] blocks = {
                    // x0, x1, y0, y1 (fractions of S), roof height
                    {-0.95f, 0.95f, 0, 0.26f, 0}, {-1.02f, -0.84f, 0, 0.44f, 0.12f}, {0.84f, 1.02f, 0, 0.44f, 0.12f},
                    {-0.56f, -0.42f, 0, 0.52f, 0.14f}, {0.42f, 0.56f, 0, 0.52f, 0.14f}, {-0.24f, 0.24f, 0, 0.72f, 0},
                    {-0.08f, 0.08f, 0.72f, 0.86f, 0.24f}, {-0.3f, -0.18f, 0.4f, 0.8f, 0.12f}, {0.18f, 0.3f, 0.4f, 0.8f, 0.12f},
            };
            for (float[] b : blocks) {
                Vec3 bl = o.add(side.scale(b[0] * S)).add(0, b[2] * S, 0), br = o.add(side.scale(b[1] * S)).add(0, b[2] * S, 0);
                Vec3 tl = bl.add(0, (b[3] - b[2]) * S, 0), tr = br.add(0, (b[3] - b[2]) * S, 0);
                fill(body, m, bl, br, tr, tl, argb(stone, a * 0.22f));
                ribbon(glow, m, tl, tr, 0.18f, 0.18f, 0, 1, argb(light, a), argb(light, a));
                ribbon(glow, m, bl, tl, 0.14f, 0.14f, 0, 1, argb(light, a * 0.4f), argb(light, a));
                ribbon(glow, m, br, tr, 0.14f, 0.14f, 0, 1, argb(light, a * 0.4f), argb(light, a));
                if (b[4] > 0) {
                    Vec3 peak = tl.add(tr).scale(0.5).add(0, b[4] * S, 0);
                    tri(body, m, tl, tr, peak, argb(stone, a * 0.3f), argb(stone, a * 0.3f), argb(light, a * 0.5f));
                    ribbon(glow, m, tl, peak, 0.14f, 0.05f, 0, 1, argb(light, a), argb(0xFFFFFFFF, a));
                    ribbon(glow, m, tr, peak, 0.14f, 0.05f, 0, 1, argb(light, a), argb(0xFFFFFFFF, a));
                } else if (b[3] - b[2] < 0.3f) {
                    // crenellations along the curtain wall
                    int teeth = 14;
                    for (int i = 0; i < teeth; i += 2) {
                        Vec3 c0 = tl.add(tr.subtract(tl).scale(i / (double) teeth)), c1 = tl.add(tr.subtract(tl).scale((i + 1) / (double) teeth));
                        fill(body, m, c0, c1, c1.add(0, S * 0.04, 0), c0.add(0, S * 0.04, 0), argb(stone, a * 0.3f));
                    }
                }
                if (front) {
                    for (int w = 1; w <= 2; w++) {
                        Vec3 win = bl.add(br.subtract(bl).scale(w / 3.0)).add(0, (b[3] - b[2]) * S * 0.6, 0);
                        dots.add(win, S * 0.012f, 0, argb(0xFFE6F0FF, a * 0.9f));
                    }
                }
            }
        }

        private void spear(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float fly = Mth.clamp(time / (life * 0.32f), 0, 1);
            float q = fly * fly;
            float k = Mth.clamp(time / 3f, 0, 1) * Mth.clamp((life - time) / 10f, 0, 1);
            if (k < 0.01f) return;
            Matrix4f m = ctx.m();
            Sprites flares = new Sprites();
            Vec3 start = origin(pt), travel = dir;
            Vec3 d = travel.normalize();
            Vec3 head = start.add(travel.scale(q));
            float S = p.a();
            Vec3 tail = head.subtract(d.scale(S));
            VertexConsumer glow = ctx.add(GWRenderTypes.BEAM);
            int core = p.color(), aura = p.color2();
            ribbon(glow, m, tail, head.subtract(d.scale(S * 0.22)), 0.2f, 0.26f, 0, 1, argb(core, k * 0.9f), argb(core, k));
            ribbon(glow, m, tail, head, 1.1f, 0.9f, 0, 1, argb(aura, k * 0.35f), argb(aura, k * 0.5f));
            // leaf-shaped head
            Vec3 neck = head.subtract(d.scale(S * 0.22));
            ribbon(glow, m, neck, neck.add(d.scale(S * 0.08)), 0.3f, 0.75f, 0, 0.4f, argb(0xFFFFFFFF, k), argb(core, k));
            ribbon(glow, m, neck.add(d.scale(S * 0.08)), head, 0.75f, 0.02f, 0.4f, 1, argb(core, k), argb(0xFFFFFFFF, k));
            // the rings that turn about its shaft
            Vec3[] bs = com.grailwar.vfx.VfxMath.basis(d);
            for (int i = 0; i < 4; i++) {
                Vec3 at = tail.add(d.scale(S * (0.2 + i * 0.16)));
                double turn = time * 0.4 + i;
                Vec3 e1 = bs[0].scale(Math.cos(turn)).add(bs[1].scale(Math.sin(turn)));
                Vec3 e2 = d.cross(e1);
                ring(glow, m, at, e1, e2, 0.35f, 0.5f, 20, argb(aura, k * 0.8f), argb(core, k * 0.2f));
            }
            // its wake from the sky
            if (fly < 1) ribbon(glow, m, start, tail, 0.05f, 0.5f, 0, 1, argb(aura, 0), argb(aura, k * 0.5f));
            else {
                float after = Mth.clamp((time - life * 0.32f) / 10f, 0, 1);
                flares.add(head, 2.6f * (1 - after) + 0.3f, time * 0.1f, argb(core, k * (1 - after * 0.7f)));
            }
            flares.flush(ctx, GWRenderTypes.FLARE);
        }
    }
}
