package com.grailwar.client.vfx;

import com.grailwar.client.render.Draw;
import com.grailwar.client.render.GWRenderTypes;
import com.grailwar.net.VfxPayload;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWParticles;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.grailwar.client.render.Draw.*;

/** Every world-space effect kind. Field meanings follow {@link VfxKind}. */
public final class Effects {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    @Nullable
    static Effect create(VfxKind kind, VfxPayload p, ClientLevel level) {
        return switch (kind) {
            case CIRCLE -> new Circle(p, level);
            case BEAM -> new Beam(p, level);
            case SHOCKWAVE -> new Shockwave(p, level);
            case SLASH -> new Slash(p, level);
            case DOME -> new Dome(p, level);
            case PILLAR -> new Pillar(p, level);
            case LIGHTNING -> new Lightning(p, level);
            case GATHER -> new Gather(p, level);
            case BURST -> new Burst(p, level);
            case CHAIN -> new Chain(p, level);
            case GROUND_CRACK -> new GroundCrack(p, level);
            case SPIRAL -> new Spiral(p, level);
            case FLARE -> new Flare(p, level);
            case AURA -> new Aura(p, level);
            case SPIKE -> new Spike(p, level);
            default -> null;
        };
    }

    // ===================================================================== base
    public abstract static class Effect {
        final VfxPayload p;
        final Vec3 pos;
        final Vec3 dir;
        final int life;
        int age;
        @Nullable final Entity follow;
        final Vec3 offset;
        final long seed;
        final RandomSource rand;

        Effect(VfxPayload p, ClientLevel level) {
            this.p = p;
            this.pos = new Vec3(p.x(), p.y(), p.z());
            this.dir = new Vec3(p.dx(), p.dy(), p.dz());
            this.life = Math.max(1, p.duration());
            this.follow = p.entity() >= 0 ? level.getEntity(p.entity()) : null;
            this.offset = follow != null ? pos.subtract(follow.position()) : Vec3.ZERO;
            this.seed = Double.doubleToLongBits(p.x() * 31 + p.z() * 17 + p.y()) ^ p.kind() * 9973L ^ System.nanoTime();
            this.rand = RandomSource.create(seed);
        }

        Vec3 origin(float pt) {
            if (follow != null && !follow.isRemoved()) return follow.getPosition(pt).add(offset);
            return pos;
        }

        float time(float pt) {
            return age + pt;
        }

        float t(float pt) {
            return Mth.clamp((age + pt) / life, 0, 1);
        }

        Vec3 normal() {
            return dir.lengthSqr() < 1e-6 ? UP : dir.normalize();
        }

        void tick(ClientLevel level) {}

        void render(VfxManager.Ctx ctx, float pt) {}
    }

    // ===================================================================== CIRCLE
    static final class Circle extends Effect {
        final float phase;

        Circle(VfxPayload p, ClientLevel l) {
            super(p, l);
            phase = rand.nextFloat() * 360;
        }

        @Override
        void tick(ClientLevel level) {
            if (age % 3 == 0 && p.a() > 1.2f) {
                Vec3 n = normal();
                Vec3 c = origin(1).add(n.scale(p.c() * age));
                Vec3 d = VfxMath.onArc(n, rand.nextFloat() * 360).scale(p.a() * (0.6 + rand.nextDouble() * 0.4));
                VfxManager.spawn(level, VfxManager.options(Vfx.P_GLOW, argb(p.color2(), 0.8f), 0.08f + p.a() * 0.015f, 18), c.add(d), n.scale(0.03));
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float fin = p.d() > 0 ? Mth.clamp(time / p.d(), 0, 1) : 1;
            float alpha = easeOut(fin) * Mth.clamp((1 - t) / 0.25f, 0, 1);
            if (alpha <= 0.003f) return;
            Vec3 n = normal();
            Vec3 c = origin(pt).add(n.scale(p.c() * time)).add(n.scale(0.01));
            float r = p.a() * (0.7f + 0.3f * easeOut(fin));
            int tex = Mth.clamp(p.variant(), 0, GWRenderTypes.CIRCLES.length - 1);
            Matrix4f m = ctx.m();
            Vec3[] e = rotated(n, phase + time * p.b());
            VertexConsumer vc = ctx.add(GWRenderTypes.CIRCLES[tex]);
            quad(vc, m, c, e[0].scale(r), e[1].scale(r), argb(p.color(), alpha));
            Vec3[] e2 = rotated(n, -phase * 0.5f - time * p.b() * 0.6f);
            quad(vc, m, c.add(n.scale(0.01)), e2[0].scale(r * 1.06f), e2[1].scale(r * 1.06f), argb(p.color2(), alpha * 0.3f));
            vc = ctx.add(GWRenderTypes.GLOW);
            float pulse = 1 + 0.08f * Mth.sin(time * 0.35f);
            quad(vc, m, c, e[0].scale(r * 1.25f * pulse), e[1].scale(r * 1.25f * pulse), argb(p.color(), alpha * 0.28f));
        }
    }

    static Vec3[] rotated(Vec3 n, float deg) {
        Vec3 e1 = VfxMath.onArc(n, deg);
        Vec3 e2 = n.cross(e1).normalize();
        return new Vec3[]{e1, e2};
    }

    // ===================================================================== BEAM
    static final class Beam extends Effect {
        final double len;
        final Vec3 axis;

        Beam(VfxPayload p, ClientLevel l) {
            super(p, l);
            len = Math.max(0.01, dir.length());
            axis = dir.scale(1 / len);
        }

        float grow(float time) {
            return p.b() > 0 ? easeOut(time / p.b()) : 1;
        }

        @Override
        void tick(ClientLevel level) {
            float g = grow(age);
            int n = Mth.clamp((int) (len * g / 3), 1, 30);
            float w = Math.max(0.1f, p.a());
            Vec3 o = origin(1);
            for (int i = 0; i < n; i++) {
                Vec3 at = o.add(axis.scale(rand.nextDouble() * len * g));
                Vec3 out = VfxManager.randomDir(rand).subtract(axis.scale(VfxManager.randomDir(rand).dot(axis))).normalize();
                Vec3 sp = at.add(out.scale(w * 0.6));
                VfxManager.spawn(level, VfxManager.options(Vfx.P_SPARK, p.color(), 0.08f + w * 0.06f, 14), sp, out.scale(0.08 + w * 0.06).add(axis.scale(0.05)));
                if (p.variant() == 1 && rand.nextInt(3) == 0) {
                    VfxManager.spawn(level, GWParticles.SMOKE.get().opt(0xC0200608, w * 1.2f, 30, -0.01f, 0.9f, FxOptions.GROW | FxOptions.NO_COLLIDE | FxOptions.FADE_IN),
                            sp, out.scale(0.12));
                }
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float fadeIn = Mth.clamp(time / 3, 0, 1);
            float fade = Mth.clamp((1 - t) / 0.3f, 0, 1);
            float w = p.a() * (0.25f + 0.75f * fadeIn) * (0.55f + 0.45f * fade)
                    * (1 + 0.07f * Mth.sin(time * 1.9f) + 0.04f * Mth.sin(time * 5.3f));
            if (w <= 0.001f || fade <= 0) return;
            Vec3 a = origin(pt);
            double cur = len * grow(time);
            Vec3 b = a.add(axis.scale(cur));
            float vRep = (float) (cur / Math.max(0.2, w * 2.5));
            float scroll = -time * Math.max(0.2f, p.c()) * 0.06f;
            Matrix4f m = ctx.m();
            int col = p.color(), core = p.color2();
            if (p.variant() == 1) {
                VertexConsumer dv = ctx.alpha(GWRenderTypes.BEAM);
                int dark = withAlpha(0x14020A, 0.6f * fade);
                ribbon(dv, m, a, b, w * 1.7f, w * 1.9f, scroll * 0.6f, scroll * 0.6f + vRep * 0.6f, dark, dark);
            }
            VertexConsumer vc = ctx.add(GWRenderTypes.BEAM);
            ribbon(vc, m, a, b, w * 2.8f, w * 3.2f, scroll * 0.5f, scroll * 0.5f + vRep * 0.4f, argb(col, 0.28f * fade), argb(col, 0.2f * fade));
            ribbon(vc, m, a, b, w, w * 1.1f, scroll, scroll + vRep, argb(col, fade), argb(col, 0.85f * fade));
            ribbon(vc, m, a, b, w * 0.38f, w * 0.42f, scroll * 1.6f, scroll * 1.6f + vRep, argb(core, fade), argb(core, 0.9f * fade));
            if (p.d() > 0) {
                Vec3[] bs = VfxMath.basis(axis);
                for (int s = 0; s < 2; s++) {
                    Vec3 prev = null;
                    float step = 0.6f;
                    for (float dd = 0; dd <= cur; dd += step) {
                        double ang = s * Math.PI + dd * p.d() * 0.35 - time * 0.45;
                        double rr = w * (0.8 + 0.15 * Math.sin(dd * 0.7 + time));
                        Vec3 q = a.add(axis.scale(dd)).add(bs[0].scale(Math.cos(ang) * rr)).add(bs[1].scale(Math.sin(ang) * rr));
                        if (prev != null) ribbon(vc, m, prev, q, w * 0.16f, w * 0.16f, 0, 1, argb(core, 0.55f * fade), argb(core, 0.55f * fade));
                        prev = q;
                    }
                }
            }
            vc = ctx.add(GWRenderTypes.FLARE);
            billboard(vc, m, a, w * 2.4f * (1 + 0.1f * Mth.sin(time * 0.9f)), time * 0.02f, argb(col, fade));
            billboard(vc, m, b, w * 2.0f, -time * 0.03f, argb(core, fade * 0.9f));
            vc = ctx.add(GWRenderTypes.GLOW);
            billboard(vc, m, a, w * 4.5f, 0, argb(col, 0.35f * fade));
        }
    }

    // ===================================================================== SHOCKWAVE
    static final class Shockwave extends Effect {
        Shockwave(VfxPayload p, ClientLevel l) {
            super(p, l);
            if (p.variant() == 1) {
                Vec3 n = normal();
                for (int i = 0; i < 28; i++) {
                    Vec3 d = VfxMath.onArc(n, rand.nextFloat() * 360);
                    Vec3 v = d.scale(0.25 + rand.nextDouble() * 0.35).add(n.scale(0.25 + rand.nextDouble() * 0.45));
                    VfxManager.spawn(l, VfxManager.options(Vfx.P_SHARD, 0xFF8A7D70, 0.12f + rand.nextFloat() * 0.12f, 30), pos.add(d.scale(0.5)), v);
                }
                for (int i = 0; i < 18; i++) {
                    Vec3 d = VfxMath.onArc(n, rand.nextFloat() * 360);
                    VfxManager.spawn(l, VfxManager.options(Vfx.P_SMOKE, 0xB0A09488, 0.9f + rand.nextFloat(), 40), pos.add(d.scale(p.a() * 0.2)), d.scale(0.2 + rand.nextDouble() * 0.2));
                }
            }
        }

        @Override
        void tick(ClientLevel level) {
            if (p.variant() == 1 && age < life / 2 && age % 2 == 0) {
                Vec3 n = normal();
                float r = p.a() * easeOut(age / (float) life);
                for (int i = 0; i < 4; i++) {
                    Vec3 d = VfxMath.onArc(n, rand.nextFloat() * 360);
                    VfxManager.spawn(level, VfxManager.options(Vfx.P_SMOKE, 0x90A09488, 0.6f + rand.nextFloat() * 0.6f, 26), pos.add(d.scale(r)), d.scale(0.05).add(n.scale(0.03)));
                }
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float t = t(pt);
            float r = p.a() * easeOut(t) + 0.2f;
            float alpha = (float) Math.pow(1 - t, 1.6);
            if (alpha <= 0.003f) return;
            Vec3 n = normal();
            Vec3[] e = rotated(n, seed % 360);
            Vec3 c = origin(pt).add(n.scale(0.02));
            Matrix4f m = ctx.m();
            VertexConsumer vc = ctx.add(GWRenderTypes.SHOCKWAVE);
            quad(vc, m, c, e[0].scale(r), e[1].scale(r), argb(p.color(), alpha));
            quad(vc, m, c.add(n.scale(0.02)), e[0].scale(r * 0.82f), e[1].scale(r * 0.82f), argb(p.color(), alpha * 0.45f));
            if (t < 0.25f) {
                vc = ctx.add(GWRenderTypes.GLOW);
                float k = 1 - t / 0.25f;
                quad(vc, m, c, e[0].scale(r * 0.8f), e[1].scale(r * 0.8f), argb(p.color(), k * 0.6f));
            }
        }
    }

    // ===================================================================== SLASH
    static final class Slash extends Effect {
        Slash(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float sweepT = Math.max(1, life * 0.35f);
            float head = easeOut(time / sweepT);
            float fade = t < 0.35f ? 1 : 1 - easeInOut((t - 0.35f) / 0.65f);
            if (fade <= 0.003f || head <= 0) return;
            Vec3 n = normal();
            Vec3 c = origin(pt);
            float rad = p.a() * (1 + 0.06f * t);
            float thick = p.d() > 0 ? p.d() : p.a() * 0.3f;
            int segs = Math.max(12, (int) (Math.abs(p.b()) / 5));
            Matrix4f m = ctx.m();
            VertexConsumer vc = ctx.add(GWRenderTypes.SLASH);
            strip(vc, m, c, n, rad, thick, head, segs, p.color(), fade, 1f);
            strip(vc, m, c, n, rad, thick * 0.38f, head, segs, p.color2(), fade, 1.1f);
            vc = ctx.add(GWRenderTypes.GLOW);
            float hd = p.c() + p.b() * head;
            Vec3 tip = c.add(VfxMath.onArc(n, hd).scale(rad - thick * 0.2f));
            billboard(vc, m, tip, thick * 1.4f, 0, argb(p.color2(), fade * (1 - t)));
        }

        void strip(VertexConsumer vc, Matrix4f m, Vec3 c, Vec3 n, float rad, float thick, float head, int segs, int col, float fade, float bright) {
            for (int i = 0; i < segs; i++) {
                float f0 = head * i / segs, f1 = head * (i + 1) / segs;
                float a0 = p.c() + p.b() * f0, a1 = p.c() + p.b() * f1;
                float th0 = thick * (0.2f + 0.8f * (float) Math.pow(Mth.sin((float) Math.PI * f0), 0.6));
                float th1 = thick * (0.2f + 0.8f * (float) Math.pow(Mth.sin((float) Math.PI * f1), 0.6));
                float tail0 = (float) Math.pow(f0 / head, 0.7), tail1 = (float) Math.pow(f1 / head, 0.7);
                Vec3 d0 = VfxMath.onArc(n, a0), d1 = VfxMath.onArc(n, a1);
                int c0 = argb(col, Math.min(1, fade * tail0 * bright)), c1 = argb(col, Math.min(1, fade * tail1 * bright));
                v(vc, m, c.add(d0.scale(rad)), f0, 0, c0);
                v(vc, m, c.add(d0.scale(rad - th0)), f0, 1, c0);
                v(vc, m, c.add(d1.scale(rad - th1)), f1, 1, c1);
                v(vc, m, c.add(d1.scale(rad)), f1, 0, c1);
            }
        }
    }

    // ===================================================================== DOME
    static final class Dome extends Effect {
        Dome(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            if (age % 2 == 0) {
                Vec3 d = VfxManager.randomDir(rand);
                if (d.y < 0) d = new Vec3(d.x, -d.y, d.z);
                int col = p.variant() == 1 ? 0xFFFF3050 : p.color();
                VfxManager.spawn(level, VfxManager.options(p.variant() == 1 ? Vfx.P_EMBER : Vfx.P_RUNE, col, 0.15f, 30), origin(1).add(d.scale(p.a())), d.scale(-0.02));
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float env = envelope(t, Math.min(0.5f, 8f / life), Math.min(0.5f, 10f / life));
            if (env <= 0.003f) return;
            float r = p.a() * (0.6f + 0.4f * easeOut(Mth.clamp(time / 8f, 0, 1)));
            Vec3 c = origin(pt);
            Matrix4f m = ctx.m();
            if (p.variant() == 1) {
                VertexConsumer vc = ctx.alpha(GWRenderTypes.NOISE);
                sphere(vc, m, c, r * 0.995f, time, 0x4A050A, env * 0.45f, 2, 1, 0.02f, false);
                vc = ctx.add(GWRenderTypes.HEX);
                sphere(vc, m, c, r, time, 0xFF2040, env * 0.7f, 8, 4, 0.01f, true);
            } else {
                VertexConsumer vc = ctx.add(GWRenderTypes.HEX);
                sphere(vc, m, c, r, time, p.color(), env, 8, 4, 0.01f, true);
                vc = ctx.add(GWRenderTypes.NOISE);
                sphere(vc, m, c, r * 1.01f, time * 2, p.color2(), env * 0.25f, 2, 1, -0.02f, true);
            }
        }

        static void sphere(VertexConsumer vc, Matrix4f m, Vec3 c, float r, float time, int col, float alpha, float uRep, float vRep, float scroll, boolean rim) {
            int lat = 14, lon = 32;
            for (int i = 0; i < lat; i++) {
                double t0 = Math.PI * i / lat, t1 = Math.PI * (i + 1) / lat;
                for (int j = 0; j < lon; j++) {
                    double p0 = 2 * Math.PI * j / lon, p1 = 2 * Math.PI * (j + 1) / lon;
                    Vec3 n00 = sph(t0, p0), n01 = sph(t0, p1), n11 = sph(t1, p1), n10 = sph(t1, p0);
                    float u0 = j / (float) lon * uRep + time * scroll, u1 = (j + 1) / (float) lon * uRep + time * scroll;
                    float v0 = i / (float) lat * vRep, v1 = (i + 1) / (float) lat * vRep;
                    sv(vc, m, c, r, n00, u0, v0, col, alpha, rim);
                    sv(vc, m, c, r, n10, u0, v1, col, alpha, rim);
                    sv(vc, m, c, r, n11, u1, v1, col, alpha, rim);
                    sv(vc, m, c, r, n01, u1, v0, col, alpha, rim);
                }
            }
        }

        static Vec3 sph(double th, double ph) {
            return new Vec3(Math.sin(th) * Math.cos(ph), Math.cos(th), Math.sin(th) * Math.sin(ph));
        }

        static void sv(VertexConsumer vc, Matrix4f m, Vec3 c, float r, Vec3 n, float u, float vv, int col, float alpha, boolean rim) {
            Vec3 p = c.add(n.scale(r));
            float a = alpha;
            if (rim) {
                Vec3 toCam = cam.subtract(p).normalize();
                float d = (float) Math.abs(n.dot(toCam));
                a *= 0.12f + 0.88f * (1 - d) * (1 - d);
            }
            v(vc, m, p, u, vv, argb(col | 0xFF000000, a));
        }
    }

    // ===================================================================== PILLAR
    static final class Pillar extends Effect {
        Pillar(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            if (age < life * 0.6f) {
                for (int i = 0; i < 3; i++) {
                    Vec3 d = VfxMath.onArc(UP, rand.nextFloat() * 360).scale(p.a() * (0.4 + rand.nextDouble()));
                    VfxManager.spawn(level, VfxManager.options(Vfx.P_SPARK, p.color(), 0.1f + p.a() * 0.05f, 20),
                            origin(1).add(d).add(0, rand.nextDouble() * p.b() * 0.5, 0), new Vec3(0, 0.3 + rand.nextDouble() * 0.4, 0));
                }
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float grow = easeOut(time / Math.max(1, life * 0.18f));
            float fade = (float) Math.pow(1 - t, 1.3) * Mth.clamp(time / 2, 0, 1);
            if (fade <= 0.003f) return;
            float h = p.b() * grow;
            float r = p.a() * (1 + 0.3f * t);
            Vec3 base = origin(pt);
            Vec3 axis = new Vec3(0, h, 0);
            float scroll = -time * 0.07f;
            float vr = h / Math.max(0.5f, r * 3);
            Matrix4f m = ctx.m();
            VertexConsumer vc = ctx.add(GWRenderTypes.BEAM);
            cylinder(vc, m, base, axis, r * 1.45f, r * 1.1f, 24, scroll * 0.6f, scroll * 0.6f + vr, argb(p.color(), 0.3f * fade), argb(p.color(), 0), 3);
            cylinder(vc, m, base, axis, r, r * 0.85f, 24, scroll, scroll + vr, argb(p.color(), fade), argb(p.color(), 0), 3);
            cylinder(vc, m, base, axis, r * 0.4f, r * 0.3f, 16, scroll * 1.5f, scroll * 1.5f + vr, argb(p.color2(), fade), argb(p.color2(), 0), 2);
            vc = ctx.add(GWRenderTypes.GLOW);
            quad(vc, m, base.add(0, 0.05, 0), new Vec3(r * 3.2, 0, 0), new Vec3(0, 0, r * 3.2), argb(p.color(), 0.55f * fade));
            vc = ctx.add(GWRenderTypes.FLARE);
            billboard(vc, m, base.add(0, 0.4, 0), r * 3f, time * 0.03f, argb(p.color2(), fade));
        }
    }

    // ===================================================================== LIGHTNING
    static final class Lightning extends Effect {
        List<List<Vec3>> paths = new ArrayList<>();
        float flicker = 1;

        Lightning(VfxPayload p, ClientLevel l) {
            super(p, l);
            regen();
        }

        void regen() {
            Random r = new Random(seed + age / 2);
            paths.clear();
            Vec3 a = pos, b = pos.add(dir);
            double len = dir.length();
            List<Vec3> main = new ArrayList<>();
            main.add(a);
            main.add(b);
            displace(main, r, len * 0.12 * Math.max(0.1, p.b()), 5);
            paths.add(main);
            int branches = Mth.clamp(p.variant(), 0, 8);
            for (int i = 0; i < branches; i++) {
                int idx = 1 + r.nextInt(Math.max(1, main.size() - 2));
                Vec3 from = main.get(idx);
                Vec3 d = dir.normalize();
                Vec3 off = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).normalize();
                Vec3 bd = d.add(off.scale(0.9)).normalize().scale(len * (0.15 + r.nextDouble() * 0.25));
                List<Vec3> br = new ArrayList<>();
                br.add(from);
                br.add(from.add(bd));
                displace(br, r, bd.length() * 0.15 * Math.max(0.1, p.b()), 4);
                paths.add(br);
            }
            flicker = 0.6f + r.nextFloat() * 0.4f;
        }

        static void displace(List<Vec3> pts, Random r, double mag, int depth) {
            for (int d = 0; d < depth; d++) {
                List<Vec3> out = new ArrayList<>();
                for (int i = 0; i < pts.size() - 1; i++) {
                    Vec3 a = pts.get(i), b = pts.get(i + 1);
                    Vec3 mid = a.add(b).scale(0.5).add(new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).scale(mag));
                    out.add(a);
                    out.add(mid);
                }
                out.add(pts.get(pts.size() - 1));
                pts.clear();
                pts.addAll(out);
                mag *= 0.5;
            }
        }

        @Override
        void tick(ClientLevel level) {
            if (age % 2 == 0) regen();
            if (age == 0) {
                Vec3 end = pos.add(dir);
                for (int i = 0; i < 10; i++) {
                    VfxManager.spawn(level, VfxManager.options(Vfx.P_SPARK, p.color(), 0.12f, 14), end, VfxManager.randomDir(rand).scale(0.3));
                }
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float t = t(pt);
            float alpha = flicker * Mth.clamp((1 - t) / 0.5f, 0, 1);
            if (alpha <= 0.003f) return;
            float w = Math.max(0.03f, p.a());
            Matrix4f m = ctx.m();
            VertexConsumer vc = ctx.add(GWRenderTypes.BEAM);
            for (int pi = 0; pi < paths.size(); pi++) {
                List<Vec3> path = paths.get(pi);
                float bw = pi == 0 ? w : w * 0.5f;
                for (int i = 0; i < path.size() - 1; i++) {
                    Vec3 a = path.get(i), b = path.get(i + 1);
                    ribbon(vc, m, a, b, bw * 5, bw * 5, 0.5f, 0.5f, argb(p.color(), alpha * 0.22f), argb(p.color(), alpha * 0.22f));
                    ribbon(vc, m, a, b, bw, bw, 0.5f, 0.5f, argb(p.color(), alpha), argb(p.color(), alpha));
                    ribbon(vc, m, a, b, bw * 0.35f, bw * 0.35f, 0.5f, 0.5f, argb(0xFFFFFFFF, alpha), argb(0xFFFFFFFF, alpha));
                }
            }
            vc = ctx.add(GWRenderTypes.GLOW);
            billboard(vc, m, pos.add(dir), w * 14, 0, argb(p.color(), alpha * 0.6f));
        }
    }

    // ===================================================================== GATHER
    static final class Gather extends Effect {
        Gather(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            Vec3 c = origin(1);
            int n = Math.max(1, (int) (p.b() * 2.5f));
            for (int i = 0; i < n; i++) {
                Vec3 d = VfxManager.randomDir(rand);
                double r = p.a() * (0.7 + rand.nextDouble() * 0.3);
                Vec3 s = c.add(d.scale(r));
                int life = 9 + rand.nextInt(5);
                Vec3 v = c.subtract(s).scale(1.0 / life);
                float size = p.variant() == Vfx.P_WIND ? 0.5f : 0.08f + p.a() * 0.02f;
                FxOptions o = VfxManager.particleType(p.variant()).opt(p.color(), size, life, 0f, 1f,
                        FxOptions.ADDITIVE | FxOptions.EMISSIVE | FxOptions.NO_COLLIDE | FxOptions.FADE_IN | FxOptions.SHRINK);
                level.addParticle(o, true, s.x, s.y, s.z, v.x, v.y, v.z);
            }
        }
    }

    // ===================================================================== BURST
    static final class Burst extends Effect {
        Burst(VfxPayload p, ClientLevel l) {
            super(p, l);
            int n = Mth.clamp((int) p.b(), 1, 300);
            int col = p.color();
            for (int i = 0; i < n; i++) {
                Vec3 d = VfxManager.randomDir(rand);
                double sp = p.a() * (0.3 + rand.nextDouble() * 0.7);
                float size = p.c() * (0.7f + rand.nextFloat() * 0.6f);
                int lt = Math.max(4, (int) (life * (0.6f + rand.nextFloat() * 0.6f)));
                VfxManager.spawn(l, VfxManager.options(p.variant(), col, size, lt), pos.add(d.scale(0.1)), d.scale(sp));
            }
        }

        @Override
        void tick(ClientLevel level) {
            age = life;
        }
    }

    // ===================================================================== CHAIN
    static final class Chain extends Effect {
        @Nullable final Entity target;

        Chain(VfxPayload p, ClientLevel l) {
            super(p, l);
            target = p.entity() >= 0 ? l.getEntity(p.entity()) : null;
        }

        @Override
        Vec3 origin(float pt) {
            return pos;
        }

        Vec3 end(float pt) {
            if (target != null && !target.isRemoved()) return target.getPosition(pt).add(0, target.getBbHeight() * 0.55, 0);
            return pos.add(dir);
        }

        @Override
        void tick(ClientLevel level) {
            if (age % 3 == 0) {
                Vec3 e = end(1);
                Vec3 q = pos.lerp(e, rand.nextDouble());
                VfxManager.spawn(level, VfxManager.options(Vfx.P_SPARK, p.color(), 0.08f, 12), q, VfxManager.randomDir(rand).scale(0.04));
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float ext = easeOut(time / 6f);
            float alpha = Mth.clamp((1 - t) / 0.2f, 0, 1);
            if (alpha <= 0.003f) return;
            Vec3 a = pos, e = end(pt);
            Vec3 full = e.subtract(a);
            double L = full.length() * ext;
            if (L < 0.05) return;
            Vec3 axis = full.normalize();
            Vec3[] bs = VfxMath.basis(axis);
            double link = 0.42;
            int n = (int) (L / link);
            Matrix4f m = ctx.m();
            int col = p.color();
            VertexConsumer vc = ctx.alpha(GWRenderTypes.CHAIN);
            for (int i = 0; i < n; i++) {
                Vec3 c = a.add(axis.scale(i * link + link * 0.5));
                double spin = i % 2 == 0 ? 0 : Math.PI / 2;
                Vec3 side = bs[0].scale(Math.cos(spin)).add(bs[1].scale(Math.sin(spin)));
                quad(vc, m, c, side.scale(0.13), axis.scale(0.27), argb(col | 0xFF000000, alpha));
            }
            vc = ctx.add(GWRenderTypes.BEAM);
            Vec3 b = a.add(axis.scale(L));
            ribbon(vc, m, a, b, 0.45f, 0.45f, 0, (float) L, argb(col, 0.25f * alpha), argb(col, 0.25f * alpha));
            vc = ctx.add(GWRenderTypes.GATE);
            Vec3[] r = rotated(axis, time * 4);
            quad(vc, m, a, r[0].scale(0.75), r[1].scale(0.75), argb(col, alpha));
        }
    }

    // ===================================================================== GROUND_CRACK
    static final class GroundCrack extends Effect {
        final float rot;

        GroundCrack(VfxPayload p, ClientLevel l) {
            super(p, l);
            rot = rand.nextFloat() * 360;
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float env = envelope(t, Math.min(0.4f, 3f / life), 0.35f);
            if (env <= 0.003f) return;
            float r = p.a() * easeOut(Mth.clamp(time / 5f, 0, 1));
            Vec3[] e = rotated(UP, rot);
            Vec3 c = origin(pt).add(0, 0.03, 0);
            Matrix4f m = ctx.m();
            VertexConsumer vc = ctx.alpha(GWRenderTypes.GROUND_CRACK);
            quad(vc, m, c, e[0].scale(r), e[1].scale(r), withAlpha(0x120A08, 0.85f * env));
            vc = ctx.add(GWRenderTypes.GROUND_CRACK);
            float glow = (float) Math.pow(1 - t, 2.2);
            quad(vc, m, c.add(0, 0.01, 0), e[0].scale(r), e[1].scale(r), argb(p.color(), glow * env));
        }
    }

    // ===================================================================== SPIRAL
    static final class Spiral extends Effect {
        Spiral(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            double len = dir.length();
            if (len < 1e-4) return;
            Vec3 axis = dir.scale(1 / len);
            Vec3[] bs = VfxMath.basis(axis);
            Vec3 o = origin(1);
            for (int sub = 0; sub < 3; sub++) {
                float k = (age + sub / 3f) / life;
                for (int s = 0; s < 2; s++) {
                    double ang = 2 * Math.PI * p.b() * k + s * Math.PI;
                    Vec3 q = o.add(axis.scale(len * k)).add(bs[0].scale(Math.cos(ang) * p.a())).add(bs[1].scale(Math.sin(ang) * p.a()));
                    VfxManager.spawn(level, VfxManager.options(p.variant(), p.color(), 0.1f + p.a() * 0.08f, 16), q, axis.scale(0.02));
                }
            }
        }
    }

    // ===================================================================== FLARE
    static final class Flare extends Effect {
        Flare(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float env = envelope(t, Math.min(0.5f, 3f / life), 0.5f);
            if (env <= 0.003f) return;
            float s = p.a() * (0.85f + 0.15f * Mth.sin(time * 0.8f)) * (0.6f + 0.4f * env);
            Vec3 c = origin(pt);
            Matrix4f m = ctx.m();
            VertexConsumer vc = ctx.add(GWRenderTypes.GLOW);
            billboard(vc, m, c, s * 1.9f, 0, argb(p.color(), 0.5f * env));
            vc = ctx.add(GWRenderTypes.FLARE);
            billboard(vc, m, c, s, time * 0.015f, argb(p.color(), env));
            billboard(vc, m, c, s * 0.6f, -time * 0.03f + 0.4f, argb(0xFFFFFFFF, env * 0.8f));
        }
    }

    // ===================================================================== AURA
    static final class Aura extends Effect {
        Aura(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            Entity e = follow;
            Vec3 c = e != null && !e.isRemoved() ? e.position() : pos;
            float h = e != null ? e.getBbHeight() : 1.8f;
            float r = Math.max(0.3f, p.a()) * (e != null ? e.getBbWidth() * 1.2f : 0.7f);
            for (int i = 0; i < 2; i++) {
                double ang = rand.nextDouble() * Math.PI * 2;
                Vec3 q = c.add(Math.cos(ang) * r, rand.nextDouble() * h, Math.sin(ang) * r);
                VfxManager.spawn(level, VfxManager.options(p.variant(), p.color(), 0.12f, 18), q, new Vec3(0, 0.04 + rand.nextDouble() * 0.04, 0));
            }
        }
    }

    @SuppressWarnings("unused")
    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    private Effects() {}

    // ===================================================================== SPIKE
    /** A jagged spike of conjured earth: erupts (overshooting), stands, then sinks back into the ground. */
    static final class Spike extends Effect {
        static final Vec3 LIGHT = new Vec3(0.45, 0.82, 0.36).normalize();
        final int sides;
        final float[] j0, j1;
        final float twist, tipX, tipY, rot;

        Spike(VfxPayload p, ClientLevel l) {
            super(p, l);
            sides = 5 + rand.nextInt(2);
            j0 = new float[sides];
            j1 = new float[sides];
            for (int i = 0; i < sides; i++) {
                j0[i] = 0.8f + rand.nextFloat() * 0.38f;
                j1[i] = 0.75f + rand.nextFloat() * 0.5f;
            }
            twist = (rand.nextFloat() - 0.5f) * 50;
            tipX = (rand.nextFloat() - 0.5f) * 0.25f;
            tipY = (rand.nextFloat() - 0.5f) * 0.25f;
            rot = rand.nextFloat() * 360;
        }

        float rise() {
            return Math.max(1, p.c() > 0 ? p.c() : 3);
        }

        @Override
        void tick(ClientLevel level) {
            Vec3 o = origin(1);
            float r = p.a();
            if (age == 0) {
                for (int i = 0; i < 6 + (int) (r * 6); i++) {
                    Vec3 d = VfxMath.onArc(UP, rand.nextFloat() * 360).scale(0.08 + rand.nextDouble() * 0.18 * (1 + r));
                    VfxManager.spawn(level, VfxManager.options(Vfx.P_SHARD, p.color(), 0.08f + r * 0.05f, 16 + rand.nextInt(10)), o,
                            d.add(0, 0.25 + rand.nextDouble() * 0.3, 0));
                }
                for (int i = 0; i < 2 + (int) (r * 2); i++) {
                    VfxManager.spawn(level, VfxManager.options(Vfx.P_SMOKE, p.color(), 0.6f + r * 0.6f, 26 + rand.nextInt(14)),
                            o.add((rand.nextDouble() - 0.5) * r, 0.2, (rand.nextDouble() - 0.5) * r),
                            new Vec3((rand.nextDouble() - 0.5) * 0.06, 0.03, (rand.nextDouble() - 0.5) * 0.06));
                }
            }
            int sinkStart = (int) (life * 0.72f);
            if (age >= sinkStart && age % 3 == 0) {
                VfxManager.spawn(level, VfxManager.options(Vfx.P_SMOKE, p.color(), 0.35f + r * 0.4f, 20),
                        o.add((rand.nextDouble() - 0.5) * r, 0.1, (rand.nextDouble() - 0.5) * r), new Vec3(0, 0.02, 0));
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float g = Mth.clamp(time / rise(), 0, 1);
            // erupt with a little overshoot, then settle
            float grow = g < 1 ? 1 - (float) Math.pow(1 - g, 3) * (1 - 2.2f * g * (1 - g)) : 1;
            grow = Math.min(grow * 1.06f, 1.06f) - Math.max(0, grow - 1) * 0.5f;
            float sink = Mth.clamp((t - 0.72f) / 0.28f, 0, 1);
            Vec3 ax = normal();
            float h = p.b() * grow;
            if (h <= 0.01f) return;
            Vec3[] e = rotated(ax, rot);
            Vec3 base = origin(pt).subtract(ax.scale(0.3 + sink * p.b() * 1.05));
            float r = p.a() * (0.55f + 0.45f * Math.min(1, grow));
            Vec3 mid = base.add(ax.scale(h * 0.42));
            Vec3 tip = base.add(ax.scale(h)).add(e[0].scale(tipX * r)).add(e[1].scale(tipY * r));
            Vec3[] r0 = new Vec3[sides], r1 = new Vec3[sides];
            for (int i = 0; i < sides; i++) {
                double a0 = Math.PI * 2 * i / sides;
                double a1 = a0 + Math.toRadians(twist);
                r0[i] = base.add(e[0].scale(Math.cos(a0) * r * j0[i])).add(e[1].scale(Math.sin(a0) * r * j0[i]));
                r1[i] = mid.add(e[0].scale(Math.cos(a1) * r * 0.5 * j1[i])).add(e[1].scale(Math.sin(a1) * r * 0.5 * j1[i]));
            }
            Matrix4f m = ctx.m();
            VertexConsumer vc = ctx.solid(GWRenderTypes.ROCK);
            for (int i = 0; i < sides; i++) {
                int n = (i + 1) % sides;
                float u0 = (float) i / sides * 2, u1 = (float) (i + 1) / sides * 2;
                face(vc, m, r0[i], r0[n], r1[n], r1[i], u0, u1, 0f, 0.6f);
                face(vc, m, r1[i], r1[n], tip, tip, u0, u1, 0.6f, 1.4f);
            }
            // living veins: bright as it erupts, a slow pulse while it stands
            float pulse = 0.35f + 0.15f * Mth.sin(time * 0.35f);
            float glow = Math.max(pulse, 1 - Mth.clamp(time / 12f, 0, 1)) * (1 - sink);
            if (glow > 0.01f && (p.color2() >>> 24) != 0) {
                vc = ctx.add(GWRenderTypes.VEINS);
                for (int i = 0; i < sides; i++) {
                    int n = (i + 1) % sides;
                    float u0 = (float) i / sides * 2, u1 = (float) (i + 1) / sides * 2;
                    int c = argb(p.color2(), glow);
                    quadRaw(vc, m, r0[i], r0[n], r1[n], r1[i], u0, u1, 0f, 0.6f, c);
                    quadRaw(vc, m, r1[i], r1[n], tip, tip, u0, u1, 0.6f, 1.4f, c);
                }
            }
        }

        private void face(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float u1, float v0, float v1) {
            Vec3 n = b.subtract(a).cross((c.equals(d) ? c : d).subtract(a));
            if (n.lengthSqr() < 1e-9) n = c.subtract(a).cross(b.subtract(a));
            n = n.normalize();
            float lit = 0.42f + 0.58f * (float) Math.max(0, Math.abs(n.dot(LIGHT)));
            int col = p.color();
            int rr = (int) (((col >> 16) & 0xFF) * lit), gg = (int) (((col >> 8) & 0xFF) * lit), bb = (int) ((col & 0xFF) * lit);
            quadRaw(vc, m, a, b, c, d, u0, u1, v0, v1, 0xFF000000 | (rr << 16) | (gg << 8) | bb);
        }

        private static void quadRaw(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float u1, float v0, float v1, int col) {
            v(vc, m, a, u0, v0, col);
            v(vc, m, b, u1, v0, col);
            v(vc, m, c, u1, v1, col);
            v(vc, m, d, u0, v1, col);
        }
    }
}
