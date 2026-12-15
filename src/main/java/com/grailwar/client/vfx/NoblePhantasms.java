package com.grailwar.client.vfx;

import com.grailwar.client.render.GWRenderTypes;
import com.grailwar.net.VfxPayload;
import com.grailwar.vfx.VfxMath;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import static com.grailwar.client.render.Draw.*;

final class NoblePhantasms {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private NoblePhantasms() {}

    /** The yew tree appearing over the struck target in Yew Bow's FGO animation. */
    static final class YewTree extends Effects.Effect {
        private static final int[] FOLIAGE = {0xFF153D2A, 0xFF225B38, 0xFF307849, 0xFF3E8A53};

        YewTree(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float growth = easeOut(time / 15) * Mth.clamp((life - time) / 9, 0, 1);
            if (growth < 0.025f) return;
            float scale = p.a() * growth;
            Vec3 base = pos.add(0, 0.03, 0);
            VertexConsumer tree = ctx.solid(GWRenderTypes.GLOW);
            Matrix4f matrix = ctx.m();
            Vec3 trunkTop = base.add(0, 4.9 * scale, 0);
            prism(tree, matrix, base, trunkTop, 0.42 * scale, 0.14 * scale, 6, 0xFF493522, 0.2);
            for (int i = 0; i < 9; i++) {
                double angle = i * Math.PI * 2 / 9 + 0.2;
                Vec3 radial = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                Vec3 root = base.add(0, (2.3 + (i % 3) * 0.45) * scale, 0);
                Vec3 tip = root.add(radial.scale((1.3 + (i % 2) * 0.45) * scale)).add(0, 1.1 * scale, 0);
                prism(tree, matrix, root, tip, 0.16 * scale, 0.035 * scale, 4, 0xFF4B3724, angle);
            }
            for (int i = 0; i < 52; i++) {
                double angle = i * 2.399963;
                double radius = Math.sqrt((i % 17 + 0.5) / 17.0) * 2.3;
                double height = 4.2 + (i % 5) * 0.35 - radius * 0.22;
                Vec3 center = base.add(Math.cos(angle) * radius * scale, height * scale, Math.sin(angle) * radius * scale);
                double size = (0.35 + i % 4 * 0.08) * scale;
                prism(tree, matrix, center.add(0, -size * 0.45, 0), center.add(0, size * 0.45, 0),
                        size, size * 0.68, 4, FOLIAGE[i % FOLIAGE.length], angle);
            }
        }
    }

    /** Moon and windblown pale reeds framing Battou Kamui. */
    static final class GensaiMoonField extends Effects.Effect {
        GensaiMoonField(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float alpha = Math.min(easeOut(time / 8), Mth.clamp((life - time) / 12, 0, 1));
            if (alpha < 0.02f) return;
            Vec3 forward = new Vec3(dir.x, 0, dir.z).normalize();
            if (forward.lengthSqr() < 0.01) forward = new Vec3(0, 0, 1);
            Vec3 side = UP.cross(forward);
            Vec3 moon = pos.subtract(forward.scale(15)).add(0, 8.5, 0);
            VertexConsumer solid = ctx.solid(GWRenderTypes.GLOW);
            for (int i = 0; i < 48; i++) {
                double a = i * Math.PI / 24, b = (i + 1) * Math.PI / 24;
                Vec3 p0 = moon.add(side.scale(Math.cos(a) * 2.0)).add(0, Math.sin(a) * 2.0, 0);
                Vec3 p1 = moon.add(side.scale(Math.cos(b) * 2.0)).add(0, Math.sin(b) * 2.0, 0);
                face(solid, ctx.m(), moon, p0, p1, moon, 0xFFD8F7FF);
            }
            VertexConsumer glow = ctx.add(GWRenderTypes.BEAM);
            ring(glow, ctx.m(), moon, side, UP, 2.0f, 2.45f, 48, argb(0xFF9CEBFF, alpha * 0.65f), 0x003990DF);
            for (int i = 0; i < 90; i++) {
                double angle = i * 2.399963, distance = 1.8 + Math.sqrt((i + 0.5) / 90) * p.a();
                Vec3 foot = pos.add(Math.cos(angle) * distance, 0.08, Math.sin(angle) * distance);
                double sway = Math.sin(time * 0.12 + i * 0.6) * 0.18;
                Vec3 tip = foot.add(side.scale(0.25 + sway)).add(0, 0.55 + i % 4 * 0.12, 0);
                ribbon(glow, ctx.m(), foot, tip, 0.025f, 0.012f, 0, 1,
                        argb(0xFF80BDE2, alpha * 0.35f), argb(0xFFC7F5FF, alpha * 0.65f));
            }
        }
    }

    /** A sun-like impact and rising column, kept in world space. */
    static final class KarnaSolarImpact extends Effects.Effect {
        KarnaSolarImpact(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float growth = easeOut(time / 7);
            float fade = Mth.clamp((life - time) / 13, 0, 1);
            float radius = p.a() * growth;
            if (radius < 0.05f || fade < 0.01f) return;
            Vec3 center = origin(pt);
            Matrix4f m = ctx.m();
            if (cam.distanceToSqr(center) > radius * radius) {
                VertexConsumer surface = ctx.add(GWRenderTypes.NOISE);
                Effects.Dome.sphere(surface, m, center, radius, time, 0xFFFFA72B,
                        fade * 0.60f, 2, 1, 0.012f, false);
            }
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            Vec3 top = center.add(0, 27 * growth, 0);
            ribbon(light, m, center, top, radius * 0.32f, 0.38f, 0, 1,
                    argb(0xFFFFEBA0, fade * 0.82f), argb(0xFFFF9D32, fade * 0.20f));
            for (int i = 0; i < 7; i++) {
                double angle = i * Math.PI * 2 / 7 + time * 0.012;
                Vec3 direction = new Vec3(Math.cos(angle), 0.05 + (i % 2) * 0.1, Math.sin(angle));
                Vec3 end = center.add(direction.scale((10 + i % 3 * 2) * growth));
                ribbon(light, m, center, end, 0.19f, 0.025f, 0, 1,
                        argb(0xFFFFE8A2, fade * 0.7f), argb(0xFFFF8B22, 0));
            }
            for (int strand = 0; strand < 3; strand++) {
                Vec3 previous = null;
                for (int i = 0; i <= 36; i++) {
                    double u = i / 36.0;
                    double a = u * Math.PI * 4 + strand * Math.PI * 2 / 3 - time * 0.12;
                    double r = (0.35 + radius * (0.6 + u * 0.2)) * (1 - u * 0.35);
                    Vec3 point = center.add(Math.cos(a) * r, u * 18 * growth, Math.sin(a) * r);
                    if (previous != null) ribbon(light, m, previous, point, 0.10f, 0.06f, 0, 1,
                            argb(0xFFFF7C24, fade * 0.48f), argb(0xFFFFD76A, fade * 0.42f));
                    previous = point;
                }
            }
        }
    }

    /** Cracks of molten light and lifted fragments without modifying the world. */
    static final class KarnaSolarGround extends Effects.Effect {
        KarnaSolarGround(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float growth = easeOut(time / 11);
            float fade = Mth.clamp((life - time) / 12, 0, 1);
            VertexConsumer heat = ctx.add(GWRenderTypes.BEAM);
            Matrix4f matrix = ctx.m();
            for (int i = 0; i < 30; i++) {
                double angle = i * 2.399963;
                Vec3 outward = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                Vec3 side = UP.cross(outward);
                double distance = 1.4 + Math.sqrt((i + 0.5) / 30.0) * p.a() * 0.8;
                Vec3 center = pos.add(outward.scale(distance * growth)).add(0, 0.075, 0);
                Vec3 previous = pos.add(outward.scale(0.5 + i % 3 * 0.35)).add(0, 0.08, 0);
                for (int j = 1; j <= 5; j++) {
                    Vec3 next = previous.lerp(center, 1.0 / (6 - j))
                            .add(side.scale(Math.sin(i * 4.2 + j * 7.1) * 0.32));
                    int outer = argb(0xFFFF5925, fade * 0.55f);
                    int inner = argb(0xFFFFD476, fade * 0.95f);
                    ribbon(heat, matrix, previous, next, 0.22f, 0.17f, 0, 1, outer, outer);
                    ribbon(heat, matrix, previous.add(0, 0.01, 0), next.add(0, 0.01, 0), 0.055f, 0.045f, 0, 1, inner, inner);
                    previous = next;
                }
            }
            VertexConsumer rock = ctx.solid(GWRenderTypes.ROCK);
            for (int i = 0; i < 30; i += 3) {
                double angle = i * 2.399963;
                Vec3 outward = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                double distance = 1.4 + Math.sqrt((i + 0.5) / 30.0) * p.a() * 0.8;
                double rise = Math.min(1.5, time * 0.045) * growth;
                Vec3 base = pos.add(outward.scale(distance * growth)).add(0, 0.075 + rise, 0);
                prism(rock, matrix, base, base.add(0, 0.35 + i % 4 * 0.09, 0),
                        0.18 + i % 3 * 0.07, 0.08, 4, 0xFF463731, angle);
            }
        }
    }

    static final class EnkiduGarden extends Effects.Effect {
        private static final int[] LEAVES = {0xFF548B3A, 0xFF7CAF4E, 0xFFA6CB61};
        private static final int[] BLOOMS = {0xFFF4E9BA, 0xFFEAC36A, 0xFFDED0F2};

        EnkiduGarden(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            VertexConsumer shoots = ctx.solid(GWRenderTypes.GLOW);
            float time = time(pt);
            for (int i = 0; i < 23; i++) {
                double a = i * 2.39996;
                float grow = easeOut((time - i * 0.44f) / 17) * Math.min(1, (life - time) / 8);
                if (grow <= 0.025f) continue;
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                Vec3 side = UP.cross(out);
                Vec3 base = pos.add(out.scale((0.20 + Math.sqrt(i / 23.0) * 0.78) * p.a())).add(0, -0.08, 0);
                Vec3 bend = out.scale(0.61 * grow).add(0, (0.9 + (i % 5) * 0.27) * grow, 0);
                Vec3 mid = base.add(bend.scale(0.48)).subtract(out.scale(0.29 * grow));
                Vec3 tip = base.add(bend);
                prism(shoots, ctx.m(), base, mid, 0.058, 0.046, 4, 0xFF3B512D, 0);
                prism(shoots, ctx.m(), mid, tip, 0.046, 0.027, 4, 0xFF6D9144, 0);
                for (int j = 0; j < 3; j++) {
                    Vec3 joint = mid.lerp(tip, j * 0.31);
                    Vec3 leaf = out.scale((j % 2 == 0 ? 0.45 : -0.45) * grow).add(0, 0.25 * grow, 0);
                    Vec3 body = joint.add(leaf.scale(0.54));
                    face(shoots, ctx.m(), joint, body.add(side.scale(0.15 * grow)), joint.add(leaf),
                            body.subtract(side.scale(0.15 * grow)), LEAVES[(i + j) % LEAVES.length]);
                }
                if (i % 3 == 0 && grow > 0.58f) {
                    for (int petal = 0; petal < 5; petal++) {
                        double b = petal * Math.PI * 2 / 5;
                        Vec3 ray = new Vec3(Math.cos(b), 0, Math.sin(b));
                        Vec3 cross = UP.cross(ray).scale(0.095 * grow);
                        Vec3 center = tip.add(ray.scale(0.16 * grow)).add(0, 0.055, 0);
                        quad(shoots, ctx.m(), center, ray.scale(0.115 * grow).add(0, 0.035, 0), cross,
                                BLOOMS[i % BLOOMS.length], 0.5f, 0.5f, 0.5f, 0.5f);
                    }
                }
            }
        }
    }

    /** The held holy sword extends into a blade of light before the release. */
    static final class ExcaliburCharge extends Effects.Effect {
        ExcaliburCharge(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float growth = easeOut(time / 19);
            float fade = Mth.clamp((life - time) / 6, 0, 1);
            Vec3 base = origin(pt);
            Vec3 side = normal().cross(UP).normalize();
            if (side.lengthSqr() < 0.001) side = new Vec3(1, 0, 0);
            Vec3 edge = side.scale(0.36 + growth * 0.20);
            Vec3 shoulder = base.add(0, 8.8 * growth, 0);
            Vec3 tip = base.add(0, 10.2 * growth, 0);
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            Matrix4f m = ctx.m();
            int gold = argb(0xFFFFCD42, fade * 0.66f);
            int core = argb(0xFFFFF8CB, fade * 0.85f);
            face(light, m, base.subtract(edge), base.add(edge), shoulder.add(edge.scale(0.65)), shoulder.subtract(edge.scale(0.65)), gold);
            face(light, m, shoulder.subtract(edge.scale(0.65)), shoulder.add(edge.scale(0.65)), tip, tip, gold);
            ribbon(light, m, base, tip, 0.17f, 0.015f, 0, 1, core, core);
            for (int strand = 0; strand < 3; strand++) {
                Vec3 previous = null;
                for (int i = 0; i <= 32; i++) {
                    double u = i / 32.0;
                    double angle = u * Math.PI * 3 + strand * Math.PI * 2 / 3 - time * 0.10;
                    double radius = (0.65 + 0.35 * Math.sin(u * Math.PI)) * growth;
                    Vec3 point = base.add(0, u * 9.5 * growth, 0).add(side.scale(Math.cos(angle) * radius))
                            .add(normal().scale(Math.sin(angle) * radius));
                    if (previous != null) ribbon(light, m, previous, point, 0.045f, 0.045f, 0, 1,
                            argb(0xFFFFCF54, fade * 0.42f), argb(0xFFFFF5BF, fade * 0.55f));
                    previous = point;
                }
            }
            VertexConsumer glare = ctx.add(GWRenderTypes.FLARE);
            billboard(glare, m, tip, 0.8f * growth, time * 0.04f, argb(0xFFFFEDAE, fade * 0.65f));
        }
    }

    static final class EaDraw extends Effects.Effect {
        EaDraw(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float out = easeOut(time / 11);
            float fade = Math.min(1, (life - time) / 5);
            Vec3 axis = normal();
            Vec3 base = origin(pt).subtract(axis.scale(1.55 * (1 - out)));
            VertexConsumer metal = ctx.solid(GWRenderTypes.GLOW);
            prism(metal, ctx.m(), base.subtract(axis.scale(0.39)), base, 0.12, 0.12, 6, 0xFFAD762A, 0.25);
            prism(metal, ctx.m(), base, base.add(axis.scale(0.14)), 0.35, 0.32, 8, 0xFFC9943B, 0.25);
            Vec3 start = base.add(axis.scale(0.14));
            for (int section = 0; section < 3; section++) {
                Vec3 a = start.add(axis.scale(0.55 * section));
                Vec3 b = a.add(axis.scale(0.51));
                double phase = time * (section % 2 == 0 ? 0.23 : -0.18);
                prism(metal, ctx.m(), a, b, 0.255 - 0.023 * section, 0.25 - 0.023 * section, 8, 0xFF2C1823, phase);
                prism(metal, ctx.m(), b, b.add(axis.scale(0.05)), 0.253 - 0.023 * section,
                        0.253 - 0.023 * section, 8, 0xFFB82737, phase);
            }
            prism(metal, ctx.m(), start.add(axis.scale(1.65)), start.add(axis.scale(1.96)), 0.207, 0.015, 8,
                    0xFF38212B, 0);
            VertexConsumer ember = ctx.add(GWRenderTypes.BEAM);
            Vec3[] basis = VfxMath.basis(axis);
            Vec3 last = start;
            for (int i = 0; i <= 36; i++) {
                double a = time * 0.28 + i * 0.48;
                Vec3 next = start.add(axis.scale(i * 0.047)).add(basis[0].scale(Math.cos(a) * 0.27))
                        .add(basis[1].scale(Math.sin(a) * 0.27));
                if (i > 0) ribbon(ember, ctx.m(), last, next, 0.035f, 0.037f, 0, 1,
                        argb(p.color(), fade), argb(0xFFFF6260, fade));
                last = next;
            }
        }
    }

    /** Red converging pressure around Ea; remains in world space rather than hiding the scene. */
    static final class EaPressure extends Effects.Effect {
        EaPressure(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float fade = Mth.clamp((life - time) / 5, 0, 1) * easeOut(time / 7);
            Vec3 center = origin(pt);
            Vec3 axis = normal();
            Vec3[] basis = VfxMath.basis(axis);
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            for (int strand = 0; strand < 12; strand++) {
                Vec3 previous = null;
                for (int i = 0; i <= 18; i++) {
                    double u = i / 18.0;
                    double angle = strand * Math.PI / 6 + u * 5.0 - time * 0.13 * (strand % 2 == 0 ? 1 : -1);
                    double radius = 0.34 + 3.5 * (1 - u);
                    Vec3 point = center.add(axis.scale(0.1 + u * 1.8))
                            .add(basis[0].scale(Math.cos(angle) * radius))
                            .add(basis[1].scale(Math.sin(angle) * radius));
                    float alpha = fade * (float) (0.12 + 0.46 * u);
                    int color = argb(strand % 3 == 0 ? 0xFFFF6655 : 0xFFD01832, alpha);
                    if (previous != null) ribbon(light, ctx.m(), previous, point, 0.028f, 0.055f, 0, 1, color, color);
                    previous = point;
                }
            }
            for (int i = 0; i < 3; i++) {
                float radius = 0.45f + i * 0.28f + 0.06f * Mth.sin(time * 0.28f + i);
                ring(light, ctx.m(), center.add(axis.scale(0.45 + i * 0.48)), basis[0], basis[1],
                        radius, radius + 0.045f, 32, argb(0xFFFF3D39, fade * 0.6f), argb(0xFFFFA577, fade * 0.25f));
            }
        }
    }

    static final class EnkiduLance extends Effects.Effect {
        EnkiduLance(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float fly = Mth.clamp(time / Math.max(1f, life - 5), 0, 1);
            float alpha = Mth.clamp((life - time) / 5, 0, 1);
            Vec3 tip = point(fly);
            Vec3 axis = tip.subtract(point(Math.max(0, fly - 0.047f))).normalize();
            if (axis.lengthSqr() < 1e-5) return;
            VertexConsumer gold = ctx.add(GWRenderTypes.BEAM);
            Vec3 tail = tip.subtract(axis.scale(2.8));
            ribbon(gold, ctx.m(), tail, tip, 0.52f, 0.045f, 0, 1, argb(p.color(), alpha), argb(p.color2(), alpha));
            Vec3[] basis = VfxMath.basis(axis);
            for (int s = 0; s < 4; s++) {
                Vec3 previous = tip;
                for (int i = 1; i <= 15; i++) {
                    float step = i / 15f;
                    float along = Math.max(0, fly - step * 0.59f);
                    double angle = s * Math.PI / 2 + i * 0.55 - time * 0.19;
                    Vec3 next = point(along).add(basis[0].scale(Math.cos(angle) * (0.15 + step * 0.72)))
                            .add(basis[1].scale(Math.sin(angle) * (0.15 + step * 0.72)));
                    int glow = argb(p.color(), alpha * (1 - step * 0.75f));
                    ribbon(gold, ctx.m(), previous, next, 0.105f, 0.06f, 0, 1, glow, glow);
                    if (i % 2 == 0) ring(gold, ctx.m(), next, basis[i % 4 == 0 ? 0 : 1], axis,
                            0.095f, 0.16f, 8, glow, argb(p.color2(), alpha * 0.8f));
                    previous = next;
                }
            }
        }

        private Vec3 point(float t) {
            return pos.add(dir.scale(t)).add(0, Math.sin(Math.PI * t) * p.a(), 0);
        }
    }

    /**
     * Zabaniya, Delusional Heartbeat: the cursed arm of Shaytan sheds its bindings and stretches all the way to the
     * victim's chest, touches it, and draws back holding a replica of the heart made of ether. The replica beats in
     * time with the real one, a crimson thread still joining them, until the hand closes on it.
     * pos=shoulder dir=shoulder to victim's heart (full length) color=shadow color2=heart.
     */
    static final class Zabaniya extends Effects.Effect {
        Zabaniya(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        /** A double thump every ten ticks, quickening as the hand closes. */
        private static float beat(float time) {
            float period = time < 20 ? 10 : time < 26 ? 7 : 5;
            float phase = time % period;
            return (float) (Math.exp(-phase * phase * 0.9) + 0.6 * Math.exp(-(phase - 2.2) * (phase - 2.2) * 1.2));
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float extend = easeOut(time / 10);
            float retract = easeOut((time - 14) / 12);
            float crush = easeInOut((time - 28) / 3);
            float fade = Mth.clamp((life - time) / 8, 0, 1);
            Vec3 axis = normal();
            double reach = dir.length();
            Vec3 side = axis.cross(UP);
            side = side.lengthSqr() < 1e-5 ? new Vec3(1, 0, 0) : side.normalize();
            Vec3 lift = side.cross(axis).normalize();
            Vec3 victim = pos.add(dir);
            Vec3 palm = pos.add(axis.scale(reach * extend * (1 - 0.82 * retract))).add(lift.scale(retract * 0.55));
            // the arm sags and snakes on its way out, then straightens as it pulls back
            Vec3 elbow = pos.lerp(palm, 0.45).add(side.scale(0.5 * extend * (1 - retract))).add(lift.scale(0.6 * extend));
            float grip = Math.max(0.6f * retract, crush);
            float pulse = beat(time);
            Vec3 heart = palm.add(axis.scale(0.42)).add(lift.scale(0.22));
            boolean holding = time >= 12 && crush < 0.98f;
            double heartSize = (0.42 + 0.09 * pulse) * (1 - crush) * Mth.clamp((time - 12) / 3, 0, 1);

            VertexConsumer arm = ctx.solid(GWRenderTypes.GLOW);
            prism(arm, ctx.m(), pos, elbow, 0.24, 0.2, 8, 0xFF3A161E, 0);
            prism(arm, ctx.m(), elbow, palm, 0.2, 0.15, 8, 0xFF5A2630, 0);
            prism(arm, ctx.m(), palm.subtract(axis.scale(0.14)), palm.add(axis.scale(0.22)), 0.21, 0.24, 8, 0xFF6B3038, 0);
            for (int finger = -2; finger <= 2; finger++) {
                Vec3 base = palm.add(side.scale(finger * 0.11)).add(axis.scale(0.18));
                Vec3 joint = base.add(axis.scale(0.25 + Math.abs(finger) * 0.03)).add(lift.scale(0.2 * grip));
                Vec3 tip = joint.add(axis.scale(0.28 - 0.32 * grip)).add(lift.scale(-0.22 * grip));
                prism(arm, ctx.m(), base, joint, 0.07, 0.056, 5, 0xFF7A3842, 0);
                prism(arm, ctx.m(), joint, tip, 0.056, 0.018, 5, 0xFFB06A66, 0);
            }
            // the bindings that held the arm, torn loose and streaming back towards the shoulder
            for (int strip = 0; strip < 7; strip++) {
                double along = (strip + 0.5) / 7;
                Vec3 root = along < 0.45 ? pos.lerp(elbow, along / 0.45) : elbow.lerp(palm, (along - 0.45) / 0.55);
                Vec3 prev = root;
                double wave = time * 0.55 + strip * 1.9;
                for (int seg = 1; seg <= 4; seg++) {
                    double k = seg / 4.0;
                    Vec3 next = root.subtract(axis.scale(0.55 * k * extend)).add(lift.scale(-0.35 * k))
                            .add(side.scale(Math.sin(wave + seg * 0.9) * 0.22 * k));
                    Vec3 width = side.scale(0.07 * (1 - k * 0.4));
                    int cloth = argb(0xFFCDBFA8, 1 - (float) k * 0.35f) | 0xFF000000;
                    face(arm, ctx.m(), prev.subtract(width), prev.add(width), next.add(width), next.subtract(width), cloth);
                    face(arm, ctx.m(), next.subtract(width), next.add(width), prev.add(width), prev.subtract(width), cloth);
                    prev = next;
                }
            }
            if (holding && heartSize > 0.01) {
                Vec3 across = camRight.scale(heartSize);
                Vec3 down = UP.scale(heartSize);
                face(arm, ctx.m(), heart.subtract(down), heart.add(across.scale(1.05)),
                        heart.add(across.scale(0.72)).add(down.scale(0.66)), heart.add(down.scale(0.27)), 0xFFFF3E53);
                face(arm, ctx.m(), heart.subtract(down), heart.add(down.scale(0.27)),
                        heart.subtract(across.scale(0.72)).add(down.scale(0.66)), heart.subtract(across.scale(1.05)), 0xFFE42142);
            }

            VertexConsumer glow = ctx.add(GWRenderTypes.GLOW);
            // Shaytan's shadow clings to the arm
            for (int i = 0; i <= 8; i++) {
                Vec3 at = i <= 4 ? pos.lerp(elbow, i / 4.0) : elbow.lerp(palm, (i - 4) / 4.0);
                billboard(glow, ctx.m(), at, 0.95f, time * 0.05f + i, argb(p.color(), 0.55f * fade * extend));
            }
            if (holding) {
                billboard(glow, ctx.m(), heart, (float) (heartSize * 6), 0, argb(p.color2(), (0.45f + 0.5f * pulse) * fade));
                // the real heart answers each beat of the replica
                if (time < 28) billboard(glow, ctx.m(), victim, 0.6f + 0.9f * pulse, 0, argb(p.color2(), (0.25f + 0.6f * pulse) * fade));
            }
            if (time >= 10 && time < 14) billboard(glow, ctx.m(), victim, 2.4f, 0, argb(0xFFFFE0E4, 1 - (time - 10) / 4));

            if (holding && time < 29) {
                VertexConsumer thread = ctx.add(GWRenderTypes.BEAM);
                Vec3 last = heart;
                for (int i = 1; i <= 12; i++) {
                    double k = i / 12.0;
                    Vec3 next = heart.lerp(victim, k).add(lift.scale(Math.sin(k * Math.PI) * 0.4));
                    int c = argb(p.color2(), (0.35f + 0.65f * pulse) * fade);
                    ribbon(thread, ctx.m(), last, next, 0.05f, 0.05f, 0, 1, c, c);
                    last = next;
                }
            }
        }
    }

    /** The spiral arrow's broken-phantasm impact blooms into a violet sphere and expanding rings. */
    static final class CaladbolgBlast extends Effects.Effect {
        CaladbolgBlast(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float grow = easeOut(time / 9);
            float fade = Mth.clamp((life - time) / 12, 0, 1);
            float radius = p.a() * grow;
            Vec3 center = origin(pt);
            if (radius < 0.05f || fade < 0.01f) return;
            Matrix4f m = ctx.m();
            if (cam.distanceToSqr(center) > radius * radius) {
                VertexConsumer cloud = ctx.alpha(GWRenderTypes.NOISE);
                Effects.Dome.sphere(cloud, m, center, radius, time, 0xFF9F146D,
                        fade * 0.67f, 2, 1, 0.014f, false);
                VertexConsumer rim = ctx.add(GWRenderTypes.NOISE);
                Effects.Dome.sphere(rim, m, center, radius * 1.012f, time, 0xFFFF43C8,
                        fade * 0.42f, 2, 1, -0.013f, true);
            }
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            for (int i = 0; i < 3; i++) {
                Vec3 plane = new Vec3(Math.cos(i * 1.05), 0.10 * (i - 1), Math.sin(i * 1.05)).normalize();
                Vec3 other = UP.cross(plane).normalize();
                float ringRadius = radius * (1.12f + i * 0.18f);
                Vec3 ringCenter = center.add(0, (i - 1) * radius * 0.16, 0);
                ring(light, m, ringCenter, plane, other, ringRadius - 0.08f, ringRadius + 0.08f,
                        48, argb(0xFFFFA3E9, fade * 0.8f), argb(0xFFED2DB9, fade * 0.34f));
            }
            VertexConsumer glare = ctx.add(GWRenderTypes.FLARE);
            billboard(glare, m, center, radius * 0.48f, time * 0.08f, argb(0xFFFFD1F6, fade * 0.48f));
        }
    }

    static final class CaladbolgDraw extends Effects.Effect {
        CaladbolgDraw(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float draw = easeOut(time / 9) * (1 - easeOut((time - 12) / 2));
            Vec3 axis = normal();
            Vec3 bent = UP.subtract(axis.scale(UP.dot(axis))).normalize();
            if (bent.lengthSqr() < 1e-6) bent = new Vec3(1, 0, 0);
            VertexConsumer bow = ctx.solid(GWRenderTypes.GLOW);
            Vec3 midpoint = pos.subtract(axis.scale(0.27 + draw * 0.61));
            for (int sign : new int[] {-1, 1}) {
                Vec3 elbow = pos.add(bent.scale(sign * 0.50)).subtract(axis.scale(0.12));
                Vec3 outer = pos.add(bent.scale(sign * 0.91)).subtract(axis.scale(0.29 + 0.08 * draw));
                Vec3 tip = outer.add(bent.scale(sign * 0.17)).add(axis.scale(0.14));
                prism(bow, ctx.m(), pos, elbow, 0.068, 0.057, 4, 0xFF303040, 0.24);
                prism(bow, ctx.m(), elbow, outer, 0.057, 0.039, 4, 0xFF201B29, 0.24);
                prism(bow, ctx.m(), outer, tip, 0.039, 0.018, 4, 0xFF483044, 0.24);
                prism(bow, ctx.m(), tip, midpoint, 0.011, 0.011, 4, 0xFFCAD3CF, 0);
            }
            if (time < 13) {
                Vec3 spearhead = midpoint.add(axis.scale(1.49));
                prism(bow, ctx.m(), midpoint, spearhead, 0.053, 0.018, 6, 0xFFC0B6B8, 0.25);
                VertexConsumer edge = ctx.add(GWRenderTypes.BEAM);
                ribbon(edge, ctx.m(), midpoint, spearhead, 0.14f, 0.021f, 0, 1, 0xB7DE453A, 0xFFFAAE94);
                Vec3[] plane = VfxMath.basis(axis);
                for (int strand = 0; strand < 3; strand++) {
                    Vec3 previous = null;
                    for (int i = 0; i <= 20; i++) {
                        double u = i / 20.0;
                        double angle = u * Math.PI * 5 + strand * Math.PI * 2 / 3 - time * 0.30;
                        double radius = 0.14 * (1 - u * 0.7);
                        Vec3 at = midpoint.add(axis.scale(u * 1.49))
                                .add(plane[0].scale(Math.cos(angle) * radius))
                                .add(plane[1].scale(Math.sin(angle) * radius));
                        if (previous != null) ribbon(edge, ctx.m(), previous, at, 0.025f, 0.015f, 0, 1,
                                0xC5F157BB, 0xE8BCEEFF);
                        previous = at;
                    }
                }
            }
        }
    }

    static final class PhotonRay extends Effects.Effect {
        private static final int[] SPECTRUM = {0xFFFF5A69, 0xFFFFB448, 0xFFFAEF76, 0xFF80FFB5, 0xFF60DFFF, 0xFFBA9CFF};

        PhotonRay(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), alpha = envelope(t(pt), 0.07f, 0.6f);
            if (alpha < 0.02f) return;
            boolean dash = p.variant() == 1;
            Vec3 axis = normal(), start = origin(pt);
            Vec3[] plane = VfxMath.basis(axis);
            float length = p.b() * easeOut(time / (dash ? 16 : 9));
            float width = p.a();
            VertexConsumer trail = ctx.add(GWRenderTypes.BEAM);
            Matrix4f m = ctx.m();
            if (!dash) {
                Vec3 crossing = start.add(axis.scale(length * 0.54));
                for (int i = 0; i < 3; i++) {
                    double phase = 0.45 + i * Math.PI / 3 + time * 0.017;
                    Vec3 streak = plane[0].scale(Math.cos(phase)).add(plane[1].scale(Math.sin(phase)))
                            .add(axis.scale((i - 1) * 0.31)).normalize().scale(1.65 * width * easeOut(time / 8));
                    int[] colors = {0xFFF96482, 0xFFFFE16C, 0xFF76ECFF};
                    int dim = argb(colors[i], alpha * 0.17f);
                    int bright = argb(colors[i], alpha * 0.92f);
                    ribbon(trail, m, crossing.subtract(streak), crossing, 0.012f, 0.053f, 0, 1, dim, bright);
                    ribbon(trail, m, crossing, crossing.add(streak), 0.053f, 0.012f, 0, 1, bright, dim);
                }
            }
            for (int band = 0; band < SPECTRUM.length; band++) {
                int bright = argb(SPECTRUM[band], alpha * 0.82f);
                Vec3 previous = start;
                for (int node = 1; node <= 22; node++) {
                    float u = node / 22f;
                    double phase = u * (dash ? 5.4 : 2.38) + band * Math.PI / 3 - time * 0.29;
                    float r = width * (dash ? (0.2f + Mth.sin(u * Mth.PI) * 0.75f) : (0.58f - u * 0.46f));
                    Vec3 at = start.add(axis.scale(length * u)).add(plane[0].scale(Math.cos(phase) * r))
                            .add(plane[1].scale(Math.sin(phase) * r));
                    ribbon(trail, m, previous, at, width * (dash ? 0.19f : 0.20f),
                            width * (dash ? 0.14f : 0.13f), 0, 1, bright, bright);
                    previous = at;
                }
            }
            ribbon(trail, m, start, start.add(axis.scale(length)), width * 0.22f, width * 0.05f,
                    0, 1, argb(0xFF89E9FF, alpha * 0.67f), argb(0xFFE5FAFF, alpha * 0.94f));
            VertexConsumer glare = ctx.add(GWRenderTypes.FLARE);
            billboard(glare, m, start.add(axis.scale(length)), width * (dash ? 1.85f : 1.13f), time * 0.24f,
                    argb(0xFFFFF1E0, alpha * 0.64f));
        }
    }

    static final class SolarSpear extends Effects.Effect {
        SolarSpear(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            boolean flight = p.variant() == 1;
            float deploy = flight ? 1 : easeOut((time - 6) / 20);
            float width = p.a();
            Vec3 axis = normal();
            Vec3 from = origin(pt);
            Vec3 tip = flight ? from.add(axis.scale(Math.min(dir.length(), time * 4))) : from.add(axis.scale(p.b() * deploy));
            Vec3 neck = tip.subtract(axis.scale(p.b() * 0.31));
            Vec3 back = tip.subtract(axis.scale(p.b()));
            Vec3[] circle = VfxMath.basis(axis);
            VertexConsumer facets = ctx.solid(GWRenderTypes.GLOW);
            Matrix4f m = ctx.m();
            if (!flight && time < 21) {
                for (int i = 0; i < 12; i++) {
                    double heading = i * Math.PI / 6 + time * 0.16;
                    Vec3 off = circle[0].scale(Math.cos(heading)).add(circle[1].scale(Math.sin(heading)));
                    Vec3 shard = from.add(off.scale(width * (1.22 - deploy))).add(axis.scale(i % 4 * 0.37));
                    prism(facets, m, shard, shard.add(axis.scale(0.42)), 0.16, 0.024, 4, i % 2 == 0 ? p.color() : 0xFFFF9760, heading);
                }
            }
            if (deploy < 0.025f) return;
            prism(facets, m, back, neck, 0.09 * width, 0.15 * width, 4, 0xFFB54629, time * 0.15);
            prism(facets, m, neck.subtract(axis.scale(0.46)), neck, 0.11 * width, 0.54 * width, 4, p.color(), 0.6);
            prism(facets, m, neck, tip, 0.54 * width, 0.01, 4, 0xFFFFF1B1, 0.6);
            for (int i = 0; i < 4; i++) {
                double angle = i * Math.PI / 2 + 0.59;
                Vec3 side = circle[0].scale(Math.cos(angle)).add(circle[1].scale(Math.sin(angle)));
                Vec3 barb = neck.add(side.scale(width * 0.71)).subtract(axis.scale(0.6));
                prism(facets, m, neck, barb, 0.15 * width, 0.01, 3, p.color2(), angle);
            }
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            if (flight) {
                ribbon(light, m, tip.subtract(axis.scale(p.b() * 2.35)), tip,
                        width * 0.26f, width * 0.71f, 0, 1, 0x10FE5D35, 0xF8FFECA5);
            }
            ring(light, m, neck, circle[0], circle[1], width * 0.59f, width * 1.18f, 36,
                    0x00FFE986, argb(p.color(), 0.72f));
        }
    }

    /** The eight talismans, shrine gates and sacred mirror gather in successive stages. */
    static final class TamamoMirror extends Effects.Effect {
        private static final int MAGENTA = 0xFFFF53E4;
        private static final int BLUE = 0xFF4BD7FF;
        private static final int GOLD = 0xFFFFD27D;

        TamamoMirror(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        @Override
        void render(VfxManager.Ctx ctx, float partialTick) {
            float time = time(partialTick);
            float fade = Mth.clamp((life - time) / 16, 0, 1);
            float talismans = easeOut((time - 4) / 13) * fade;
            float gates = easeOut((time - 24) / 14) * fade;
            float mirror = easeOut((time - 42) / 14) * fade;
            Vec3 center = origin(partialTick);
            Matrix4f matrix = ctx.m();
            VertexConsumer glow = ctx.add(GWRenderTypes.BEAM);
            Vec3 xAxis = new Vec3(1, 0, 0);
            Vec3 zAxis = new Vec3(0, 0, 1);
            for (int i = 0; i < 3; i++) {
                float radius = p.a() * (0.38f + i * 0.2f);
                float pulse = 0.65f + 0.18f * Mth.sin(time * 0.17f - i);
                ring(glow, matrix, center.add(0, 0.05 + i * 0.025, 0), xAxis, zAxis,
                        radius - 0.10f, radius + 0.06f, 48, 0x0649BFEF,
                        argb(BLUE, talismans * pulse));
            }
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4 + time * 0.012;
                Vec3 radial = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                Vec3 side = UP.cross(radial).normalize();
                Vec3 position = center.add(radial.scale(p.a() * 0.52)).add(0, 2.0 + Mth.sin(time * 0.09f + i) * 0.12, 0);
                Vec3 horizontal = side.scale(0.33), vertical = UP.scale(0.74);
                int border = argb(MAGENTA, talismans * 0.92f);
                Vec3 topLeft = position.subtract(horizontal).add(vertical);
                Vec3 topRight = position.add(horizontal).add(vertical);
                Vec3 lowerLeft = position.subtract(horizontal).subtract(vertical);
                Vec3 lowerRight = position.add(horizontal).subtract(vertical);
                face(glow, matrix, topLeft, topRight, lowerRight, lowerLeft, argb(MAGENTA, talismans * 0.16f));
                ribbon(glow, matrix, topLeft, topRight, 0.12f, 0.12f, 0, 1, border, border);
                ribbon(glow, matrix, topRight, lowerRight, 0.12f, 0.12f, 0, 1, border, border);
                ribbon(glow, matrix, lowerRight, lowerLeft, 0.12f, 0.12f, 0, 1, border, border);
                ribbon(glow, matrix, lowerLeft, topLeft, 0.12f, 0.12f, 0, 1, border, border);
                ribbon(glow, matrix, position.add(0, 0.38, 0), position.subtract(0, 0.38, 0),
                        0.035f, 0.035f, 0, 1, border, border);

                Vec3 gate = center.add(radial.scale(p.a() * 0.91));
                float gateHeight = 4.6f * gates;
                Vec3 left = gate.subtract(side.scale(1.22));
                Vec3 right = gate.add(side.scale(1.22));
                int gateColor = argb(MAGENTA, gates * 0.67f);
                ribbon(glow, matrix, left, left.add(0, gateHeight, 0), 0.31f, 0.36f, 0, 1, gateColor, gateColor);
                ribbon(glow, matrix, right, right.add(0, gateHeight, 0), 0.31f, 0.36f, 0, 1, gateColor, gateColor);
                ribbon(glow, matrix, left.add(0, gateHeight, 0).subtract(side.scale(0.3)),
                        right.add(0, gateHeight, 0).add(side.scale(0.3)), 0.34f, 0.34f, 0, 1, gateColor, gateColor);
                ribbon(glow, matrix, left.add(0, gateHeight * 0.70, 0),
                        right.add(0, gateHeight * 0.70, 0), 0.24f, 0.24f, 0, 1, gateColor, gateColor);
            }

            float currents = easeOut((time - 36) / 14) * fade;
            for (int strand = 0; strand < 5; strand++) {
                Vec3 previous = null;
                for (int segment = 0; segment <= 36; segment++) {
                    double angle = segment * Math.PI / 10 + strand * Math.PI * 0.4 + time * 0.08;
                    double radius = p.a() * (0.20 + 0.50 * segment / 36.0);
                    Vec3 point = center.add(Math.cos(angle) * radius, 0.18 + segment * 0.045, Math.sin(angle) * radius);
                    if (previous != null) {
                        int color = argb(strand % 2 == 0 ? BLUE : MAGENTA, currents * 0.50f);
                        ribbon(glow, matrix, previous, point, 0.12f, 0.16f, 0, 1, color, color);
                    }
                    previous = point;
                }
            }
            Vec3 axis = normal();
            Vec3[] plane = VfxMath.basis(axis);
            Vec3 disc = center.add(0, 3.8, 0);
            float radius = 1.30f * mirror;
            ring(glow, matrix, disc, plane[0], plane[1], radius * 0.8f, radius, 40,
                    argb(BLUE, mirror * 0.22f), argb(GOLD, mirror * 0.90f));
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4;
                Vec3 spoke = plane[0].scale(Math.cos(angle)).add(plane[1].scale(Math.sin(angle)));
                Vec3 jewel = disc.add(spoke.scale(radius * 1.18));
                ring(glow, matrix, jewel, plane[0], plane[1], 0.08f * mirror, 0.15f * mirror, 12,
                        0x00100000, argb(GOLD, mirror));
            }
            VertexConsumer flares = ctx.add(GWRenderTypes.GLOW);
            billboard(flares, matrix, disc, radius * 1.45f, 0, argb(0xFFE5FFFF, mirror * 0.66f));
        }
    }

    /** Fragments gather around Heracles as the red light returns to his eyes. */
    static final class HeraclesRevival extends Effects.Effect {
        HeraclesRevival(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float convergence = easeOut(time / 24);
            float fade = Mth.clamp((life - time) / 9, 0, 1);
            Vec3 center = origin(pt);
            Vec3 facing = new Vec3(dir.x, 0, dir.z).normalize();
            if (facing.lengthSqr() < 0.01) facing = new Vec3(0, 0, 1);
            Vec3 side = new Vec3(-facing.z, 0, facing.x);
            VertexConsumer shards = ctx.solid(GWRenderTypes.GLOW);
            for (int i = 0; i < 30; i++) {
                double angle = i * 2.399963 + time * 0.035;
                double spread = 0.45 + (1 - convergence) * (0.8 + (i % 4) * 0.17);
                double height = 0.35 + (i % 9) * (p.a() * 0.075);
                Vec3 part = center.add(Math.cos(angle) * spread, height, Math.sin(angle) * spread);
                double size = (0.055 + (i % 3) * 0.025) * fade;
                prism(shards, ctx.m(), part, part.add(0, size * 2.6, 0), size, size * 0.38, 4,
                        i % 2 == 0 ? 0xFF86817A : 0xFFB4AAA0, angle);
            }
            VertexConsumer glow = ctx.add(GWRenderTypes.GLOW);
            float eyeLight = easeOut((time - 3) / 7) * fade;
            Vec3 eyes = center.add(facing.scale(0.31)).add(0, p.a() * 0.84, 0);
            for (int sign : new int[]{-1, 1}) {
                billboard(glow, ctx.m(), eyes.add(side.scale(sign * 0.16)), 0.18f, 0,
                        argb(0xFFFF3330, eyeLight * 0.95f));
            }
        }
    }

    /** A dark iron stake rises from the ground or descends point-first. */
    static final class VladStake extends Effects.Effect {
        VladStake(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float grow = easeOut(time / 6);
            float retract = Mth.clamp((life - time) / 10, 0, 1);
            float length = p.a() * grow * retract;
            if (length < 0.03f) return;
            Vec3 axis = normal();
            Vec3 base = origin(pt);
            Vec3 tip;
            if (p.variant() == 1) {
                tip = base.add(axis.scale((1 - easeOut(time / 9)) * 12));
                base = tip.add(axis.scale(length));
            } else {
                tip = base.add(axis.scale(length));
            }
            Vec3 shaft = base.lerp(tip, 0.77);
            double width = p.b() > 0 ? p.b() : 0.20;
            VertexConsumer solid = ctx.solid(GWRenderTypes.GLOW);
            prism(solid, ctx.m(), base, shaft, width, width * 0.82, 5, 0xFF25252C, Math.PI / 5);
            prism(solid, ctx.m(), shaft, tip, width * 0.82, 0.006, 5, 0xFF343840, Math.PI / 5);
            Vec3[] basis = VfxMath.basis(axis);
            Vec3 edge = basis[0].scale(width * 0.69).add(basis[1].scale(width * 0.32));
            prism(solid, ctx.m(), base.add(edge), shaft.add(edge.scale(0.82)), 0.018, 0.012, 3, 0xFF687079, 0);
        }
    }

    /** Dark irregular death lines appear on the target before the knife cut. */
    static final class DeathLines extends Effects.Effect {
        DeathLines(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            Vec3 center = origin(pt);
            double width = Math.max(0.45, p.a() * 0.62);
            double height = Math.max(1.0, p.b());
            float reveal = easeOut(time(pt) / 4);
            Matrix4f m = ctx.m();
            VertexConsumer ink = ctx.solid(GWRenderTypes.GLOW);
            for (int faceIndex = 0; faceIndex < 4; faceIndex++) {
                double angle = faceIndex * Math.PI / 2;
                Vec3 normal = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                Vec3 side = new Vec3(-normal.z, 0, normal.x);
                Vec3 front = center.add(normal.scale(width + 0.035));
                for (int line = 0; line < 5; line++) {
                    double slope = (line % 2 == 0 ? 0.68 : -0.54);
                    Vec3 start = front.add(side.scale(-width)).add(0, height * (0.16 + line * 0.14), 0);
                    Vec3 end = front.add(side.scale(width)).add(0, height * (0.16 + line * 0.14 + slope * 0.35), 0);
                    Vec3 mid = start.lerp(end, 0.53).add(0, (line % 2 == 0 ? 0.07 : -0.07) * height, 0);
                    Vec3 current = start.lerp(mid, reveal);
                    prism(ink, m, start, current, 0.018, 0.018, 3, 0xFF15111C, 0);
                    if (reveal > 0.55) prism(ink, m, mid, mid.lerp(end, (reveal - 0.55) / 0.45),
                            0.018, 0.012, 3, 0xFF15111C, 0);
                }
            }
        }
    }

    /** Jeanne raises her gold-edged white standard within the protective light. */
    static final class JeanneBanner extends Effects.Effect {
        JeanneBanner(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), raise = easeOut(time / 15);
            Vec3 forward = new Vec3(dir.x, 0, dir.z).normalize();
            if (forward.lengthSqr() < 0.01) forward = new Vec3(0, 0, 1);
            Vec3 side = new Vec3(-forward.z, 0, forward.x);
            Vec3 base = origin(pt).add(side.scale(0.46)).add(forward.scale(0.3)).add(0, -1.1 * (1 - raise), 0);
            Matrix4f m = ctx.m();
            VertexConsumer solid = ctx.solid(GWRenderTypes.GLOW);
            Vec3 top = base.add(0, 4.6, 0);
            prism(solid, m, base.add(0, 0.3, 0), top, 0.055, 0.055, 6, 0xFF4F4C67, 0);
            prism(solid, m, top, top.add(0, 0.34, 0), 0.13, 0.005, 4, 0xFFE8C56A, 0);
            // Narrow cloth strips ripple independently without hiding the surroundings.
            for (int i = 0; i < 12; i++) {
                double u0 = i / 12.0, u1 = (i + 1) / 12.0;
                Vec3 t0 = bannerPoint(top, side, forward, u0, 0, time, raise);
                Vec3 t1 = bannerPoint(top, side, forward, u1, 0, time, raise);
                Vec3 b0 = bannerPoint(top, side, forward, u0, 1, time, raise);
                Vec3 b1 = bannerPoint(top, side, forward, u1, 1, time, raise);
                int white = i % 2 == 0 ? 0xFFFFFCF0 : 0xFFEDEDF5;
                face(solid, m, t0, t1, b1, b0, white);
                face(solid, m, b0, b1, t1, t0, white);
                prism(solid, m, t0, t1, 0.026, 0.026, 4, 0xFFD7B765, 0);
                prism(solid, m, b0, b1, 0.026, 0.026, 4, 0xFFD7B765, 0);
            }
            // Stylised gold fleur-de-lis on both sides of the white field.
            Vec3 emblem = bannerPoint(top, side, forward, 0.48, 0.53, time, raise);
            for (int sign : new int[]{-1, 1}) {
                Vec3 c = emblem.add(forward.scale(sign * 0.04));
                prism(solid, m, c.add(0, -0.25, 0), c.add(0, 0.30, 0), 0.045, 0.015, 4, 0xFFCCA54D, 0);
                for (int wing : new int[]{-1, 1}) {
                    Vec3 point = c.add(side.scale(wing * 0.22)).add(0, 0.12, 0);
                    prism(solid, m, c.add(0, -0.05, 0), point, 0.045, 0.012, 4, 0xFFCCA54D, 0);
                }
            }
            if (time < 21) return;
            VertexConsumer glow = ctx.add(GWRenderTypes.BEAM);
            float fade = Mth.clamp((life - time) / 14, 0, 1);
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4;
                Vec3 p = origin(pt).add(Math.cos(angle) * 5.5, 0.12, Math.sin(angle) * 5.5);
                ribbon(glow, m, p, p.add(0, 4.7, 0), 0.08f, 0.02f, 0, 1,
                        argb(0xFFFFE7A9, 0.36f * fade), argb(0xFFFFF4D0, 0));
            }
        }

        private Vec3 bannerPoint(Vec3 top, Vec3 side, Vec3 forward, double u, double v, float time, float raise) {
            double flutter = Math.sin(time * 0.12 - u * 4) * 0.15 * u * raise;
            return top.add(side.scale(2.25 * u * raise)).add(forward.scale(flutter)).add(0, -0.24 - 1.45 * v, 0);
        }
    }

    /** The open spellbook used to counter magecraft. */
    static final class AstolfoBook extends Effects.Effect {
        AstolfoBook(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float open = easeOut(time(pt) / 5);
            Vec3 f = new Vec3(dir.x, 0, dir.z).normalize();
            if (f.lengthSqr() < 0.01) f = new Vec3(0, 0, 1);
            Vec3 side = new Vec3(-f.z, 0, f.x);
            Vec3 center = origin(pt).add(0, 1.45, 0).add(f.scale(0.65));
            VertexConsumer solid = ctx.solid(GWRenderTypes.GLOW);
            Matrix4f m = ctx.m();
            Vec3 top = center.add(0, 0.46, 0), bottom = center.add(0, -0.46, 0);
            for (int sign : new int[]{-1, 1}) {
                Vec3 edge = side.scale(sign * 0.55 * open).subtract(f.scale(0.17 * open));
                face(solid, m, top, top.add(edge), bottom.add(edge), bottom, 0xFFF0DDB2);
                Vec3 cover = f.scale(-0.035);
                face(solid, m, top.add(cover), top.add(edge).add(cover), bottom.add(edge).add(cover),
                        bottom.add(cover), 0xFF773A45);
            }
            prism(solid, m, bottom, top, 0.045, 0.045, 5, 0xFFC39A55, 0);
        }
    }

    /** Black and gold hunting horn and the expanding blue acoustic wave. */
    static final class AstolfoHorn extends Effects.Effect {
        AstolfoHorn(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), open = easeOut(time / 8);
            float fade = Mth.clamp((life - time) / 9, 0, 1);
            Vec3 f = new Vec3(dir.x, 0, dir.z).normalize();
            if (f.lengthSqr() < 0.01) f = new Vec3(0, 0, 1);
            Vec3 side = new Vec3(-f.z, 0, f.x);
            Vec3 actor = origin(pt);
            Vec3 center = actor.add(0, 1.4, 0).subtract(f.scale(0.25));
            Matrix4f m = ctx.m();
            VertexConsumer solid = ctx.solid(GWRenderTypes.GLOW);
            Vec3 previous = null;
            for (int i = 0; i <= 32; i++) {
                double a = -Math.PI * 0.43 + i * Math.PI * 1.7 / 32;
                Vec3 point = center.add(side.scale(Math.cos(a) * 0.9 * open))
                        .add(0, Math.sin(a) * 0.9 * open, 0);
                if (previous != null) prism(solid, m, previous, point, 0.12, 0.12, 8, 0xFF201C28, 0);
                previous = point;
            }
            Vec3 mouth = actor.add(0, 1.58, 0).add(f.scale(0.26));
            prism(solid, m, mouth, center.add(side.scale(0.65)).add(0, 0.58, 0), 0.055, 0.10, 6, 0xFFDBB366, 0);
            Vec3 bellBase = center.subtract(side.scale(0.8)).add(f.scale(0.1));
            Vec3 bell = bellBase.add(f.scale(1.6 * open));
            prism(solid, m, bellBase, bell, 0.13, 0.72 * open, 12, 0xFF29232D, 0);
            prism(solid, m, bell.subtract(f.scale(0.12)), bell, 0.65 * open, 0.75 * open, 12, 0xFFE7BE6D, 0);
            if (time < 20) return;
            VertexConsumer wave = ctx.add(GWRenderTypes.BEAM);
            for (int i = 0; i < 5; i++) {
                float u = Mth.clamp((time - 20 - i * 3) / 22, 0, 1);
                if (u <= 0 || u >= 1) continue;
                float radius = 0.8f + 3.3f * u;
                Vec3 ringCenter = bell.add(f.scale(10 * u));
                int bright = argb(0xFFB8F4FF, fade * (1 - u) * 0.75f);
                ring(wave, m, ringCenter, side, UP, radius * 0.86f, radius, 48,
                        argb(0xFF67CBF8, 0), bright);
            }
        }
    }

    /** Seventh Holy Scripture unfolds into a dark mechanical crossbow. */
    static final class CielScripture extends Effects.Effect {
        CielScripture(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float open = easeOut((time - 3) / 18);
            float fade = Mth.clamp((life - time) / 12, 0, 1);
            if (open < 0.01f) return;
            Vec3 forward = new Vec3(dir.x, 0, dir.z).normalize();
            if (forward.lengthSqr() < 0.01) forward = new Vec3(0, 0, 1);
            Vec3 side = new Vec3(-forward.z, 0, forward.x);
            Vec3 center = origin(pt).add(0, 1.7, 0).add(forward.scale(0.55));
            Matrix4f matrix = ctx.m();
            VertexConsumer metal = ctx.solid(GWRenderTypes.GLOW);
            prism(metal, matrix, center.subtract(forward.scale(0.8)), center.add(forward.scale(1.5)),
                    0.22, 0.16, 4, 0xFF3F414C, Math.PI / 4);
            prism(metal, matrix, center.add(forward.scale(0.2)), center.add(forward.scale(0.9)),
                    0.40, 0.30, 5, 0xFF555763, Math.PI / 5);
            for (int sign : new int[]{-1, 1}) {
                Vec3 base = center.add(side.scale(sign * 0.25));
                Vec3 elbow = center.add(side.scale(sign * 1.45 * open)).subtract(forward.scale(0.15)).add(0, 0.55 * open, 0);
                Vec3 tip = center.add(side.scale(sign * 2.8 * open)).subtract(forward.scale(0.85)).add(0, 1.35 * open, 0);
                prism(metal, matrix, base, elbow, 0.23, 0.19, 4, 0xFF4A4C58, Math.PI / 4);
                prism(metal, matrix, elbow, tip, 0.23, 0.025, 4, 0xFF656775, Math.PI / 4);
                for (int prong = 0; prong < 3; prong++) {
                    Vec3 joint = elbow.lerp(tip, 0.25 + prong * 0.22);
                    Vec3 point = joint.subtract(forward.scale(0.52 + prong * 0.15)).add(0, 0.22, 0);
                    prism(metal, matrix, joint, point, 0.12, 0.008, 4, 0xFF747686, 0);
                }
                prism(metal, matrix, tip, center.subtract(forward.scale(1.1)), 0.025, 0.025, 3, 0xFFD4D9E4, 0);
            }
            VertexConsumer glow = ctx.add(GWRenderTypes.BEAM);
            float charge = easeOut((time - 19) / 19) * fade;
            for (int sign : new int[]{-1, 1}) {
                Vec3 base = center.add(side.scale(sign * 0.65));
                Vec3 tip = center.add(side.scale(sign * 3.15 * open)).add(0, 1.8 * open, 0).subtract(forward.scale(0.4));
                Vec3 lower = center.add(side.scale(sign * 1.6 * open)).add(0, 0.55 * open, 0).subtract(forward.scale(0.7));
                face(glow, matrix, base, tip, lower, base, argb(0xFFFF3449, charge * 0.30f));
                ribbon(glow, matrix, base, tip, 0.10f, 0.025f, 0, 1,
                        argb(0xFFFF4255, charge * 0.8f), argb(0xFFFF713F, charge * 0.25f));
            }
            Vec3 muzzle = center.add(forward.scale(1.5));
            ring(glow, matrix, muzzle, side, UP, 0.21f, 0.56f, 32,
                    argb(0xFF6FCFFF, charge * 0.8f), argb(0xFF739EFF, charge * 0.08f));
            VertexConsumer flare = ctx.add(GWRenderTypes.FLARE);
            billboard(flare, matrix, muzzle, 0.7f * charge, time * 0.05f, argb(0xFFE8F8FF, charge * 0.8f));
        }
    }

    /** The moon and blue-white flowers left by Archetype: Earth's Marble Phantasm. */
    static final class ArcueidMoonField extends Effects.Effect {
        ArcueidMoonField(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float t = time(pt);
            float appear = easeOut(t / 25);
            float fade = Mth.clamp((life - t) / 25, 0, 1);
            Vec3 forward = new Vec3(dir.x, 0, dir.z).normalize();
            if (forward.lengthSqr() < 0.01) forward = new Vec3(0, 0, 1);
            Vec3 side = new Vec3(-forward.z, 0, forward.x);
            Matrix4f m = ctx.m();
            VertexConsumer solid = ctx.solid(GWRenderTypes.GLOW);
            Vec3 moon = pos.subtract(forward.scale(15)).add(0, 10, 0);
            float radius = 6.2f * appear;
            for (int i = 0; i < 64; i++) {
                double a = i * Math.PI * 2 / 64, b = (i + 1) * Math.PI * 2 / 64;
                Vec3 a0 = moon.add(side.scale(Math.cos(a) * radius)).add(0, Math.sin(a) * radius, 0);
                Vec3 b0 = moon.add(side.scale(Math.cos(b) * radius)).add(0, Math.sin(b) * radius, 0);
                face(solid, m, moon, a0, b0, moon, 0xFFC2F1F8);
            }
            for (int i = 0; i < 13; i++) {
                double a = i * 2.399963;
                Vec3 center = moon.add(side.scale(Math.cos(a) * radius * 0.57))
                        .add(0, Math.sin(a) * radius * 0.57, 0);
                double crater = radius * (0.07 + (i % 4) * 0.022);
                for (int sign : new int[] {-1, 1}) {
                    Vec3 surface = center.add(forward.scale(sign * 0.02));
                    for (int j = 0; j < 12; j++) {
                        double a0 = j * Math.PI * 2 / 12, a1 = (j + 1) * Math.PI * 2 / 12;
                        Vec3 p0 = surface.add(side.scale(Math.cos(a0) * crater)).add(0, Math.sin(a0) * crater * 0.7, 0);
                        Vec3 p1 = surface.add(side.scale(Math.cos(a1) * crater)).add(0, Math.sin(a1) * crater * 0.7, 0);
                        face(solid, m, surface, p0, p1, surface, i % 2 == 0 ? 0xFFA2DAEA : 0xFFD9F8FC);
                    }
                }
            }
            // A field of discrete flowers leaves the ground and the combatants readable.
            float bloom = easeOut((t - 45) / 38) * fade;
            for (int i = 0; i < 150; i++) {
                double angle = i * 2.399963;
                double dist = Math.sqrt((i + 0.5) / 150.0) * p.a();
                Vec3 flower = pos.add(Math.cos(angle) * dist, 0.10 + (i % 3) * 0.025, Math.sin(angle) * dist);
                double size = (0.13 + (i % 4) * 0.025) * bloom;
                if (size < 0.01) continue;
                for (int petal = 0; petal < 5; petal++) {
                    double a = petal * Math.PI * 2 / 5 + angle;
                    Vec3 ray = new Vec3(Math.cos(a), 0.16, Math.sin(a)).scale(size);
                    Vec3 across = new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(size * 0.28);
                    face(solid, m, flower, flower.add(ray.scale(0.5)).add(across), flower.add(ray),
                            flower.add(ray.scale(0.5)).subtract(across), i % 3 == 0 ? 0xFFE0FFFF : 0xFF70D9F2);
                }
            }
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            ring(light, m, moon, side, UP, radius * 0.98f, radius * 1.12f, 64,
                    argb(0xFF8BEAFF, fade * appear * 0.55f), 0x0043AFFF);
            for (int i = 0; i < 28; i++) {
                double angle = i * 2.399963 + t * 0.012;
                double dist = 2 + (i % 7) * 1.45;
                double y = 0.5 + ((i * 1.37 + t * 0.035) % 7);
                Vec3 petal = pos.add(Math.cos(angle) * dist, y, Math.sin(angle) * dist);
                double size = 0.09 + (i % 3) * 0.025;
                face(light, m, petal.add(0, size * 1.8, 0), petal.add(side.scale(size)),
                        petal.add(0, -size * 1.8, 0), petal.subtract(side.scale(size)),
                        argb(0xFFBAF8FF, appear * fade * 0.8f));
            }
        }
    }

    /** Artemis draws a golden bow against a luminous full moon. */
    static final class OrionMoon extends Effects.Effect {
        OrionMoon(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float fade = Mth.clamp((life - time) / 14, 0, 1);
            float moonIn = easeOut(time / 18) * fade;
            Vec3 forward = new Vec3(dir.x, 0, dir.z).normalize();
            if (forward.lengthSqr() < 0.01) forward = new Vec3(0, 0, 1);
            Vec3 side = new Vec3(-forward.z, 0, forward.x);
            Vec3 actor = origin(pt);
            Vec3 moon = actor.subtract(forward.scale(3.4)).add(0, 5.0, 0);
            Matrix4f m = ctx.m();
            VertexConsumer metal = ctx.solid(GWRenderTypes.GLOW);
            float radius = 3.05f * moonIn;
            for (int i = 0; i < 64; i++) {
                double a = i * Math.PI * 2 / 64, b = (i + 1) * Math.PI * 2 / 64;
                Vec3 p0 = moon.add(side.scale(Math.cos(a) * radius)).add(0, Math.sin(a) * radius, 0);
                Vec3 p1 = moon.add(side.scale(Math.cos(b) * radius)).add(0, Math.sin(b) * radius, 0);
                face(metal, m, moon, p0, p1, moon, 0xFFB8E4F2);
            }
            // Uneven lunar maria, placed on both sides of the disc for either viewing direction.
            for (int i = 0; i < 9; i++) {
                double a = i * 2.4;
                Vec3 patch = moon.add(side.scale(Math.cos(a) * radius * 0.56))
                        .add(0, Math.sin(a) * radius * 0.56, 0);
                double craterRadius = radius * (0.09 + (i % 3) * 0.025);
                for (int sign : new int[]{-1, 1}) {
                    Vec3 surface = patch.add(forward.scale(sign * 0.025));
                    for (int j = 0; j < 12; j++) {
                        double a0 = j * Math.PI * 2 / 12, a1 = (j + 1) * Math.PI * 2 / 12;
                        Vec3 p0 = surface.add(side.scale(Math.cos(a0) * craterRadius)).add(0, Math.sin(a0) * craterRadius * 0.72, 0);
                        Vec3 p1 = surface.add(side.scale(Math.cos(a1) * craterRadius)).add(0, Math.sin(a1) * craterRadius * 0.72, 0);
                        face(metal, m, surface, p0, p1, surface, i % 2 == 0 ? 0xFFA1D2E5 : 0xFFC7ECF5);
                    }
                }
            }
            Vec3 bow = actor.add(forward.scale(0.55)).add(side.scale(0.42)).add(0, 1.65, 0);
            float draw = easeOut((time - 8) / 20);
            if (time < 61) {
                Vec3 previous = null;
                for (int i = 0; i <= 20; i++) {
                    double a = -Math.PI / 2 + Math.PI * i / 20;
                    Vec3 point = bow.add(forward.scale(Math.cos(a) * 0.64)).add(0, Math.sin(a) * 1.38, 0);
                    if (previous != null) prism(metal, m, previous, point, 0.075, 0.06, 5, 0xFFFFD777, 0);
                    previous = point;
                }
                Vec3 upper = bow.add(0, 1.38, 0), lower = bow.add(0, -1.38, 0);
                Vec3 grip = bow.subtract(forward.scale(0.55 * draw));
                prism(metal, m, upper, grip, 0.018, 0.018, 3, 0xFFEAFBFF, 0);
                prism(metal, m, lower, grip, 0.018, 0.018, 3, 0xFFEAFBFF, 0);
                prism(metal, m, grip.subtract(forward.scale(0.25)), grip.add(forward.scale(1.5)), 0.04, 0.025, 4, 0xFFE6FDFF, 0);
                prism(metal, m, grip.add(forward.scale(1.5)), grip.add(forward.scale(1.82)), 0.14, 0.005, 4, 0xFF9DE9FF, Math.PI / 4);
            }
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            ring(light, m, moon.add(forward.scale(0.02)), side, UP, radius * 0.96f, radius * 1.06f, 64,
                    argb(0xFFD6F8FF, moonIn * 0.6f), argb(0xFF50BCFF, moonIn * 0.05f));
            for (int i = 0; i < 7; i++) {
                double a = i * 2.4;
                Vec3 crater = moon.add(side.scale(Math.cos(a) * radius * 0.52)).add(0, Math.sin(a) * radius * 0.52, 0).add(forward.scale(0.03));
                ring(light, m, crater, side, UP, 0, radius * (0.08f + i * 0.006f), 20,
                        argb(0xFF80C2E4, moonIn * 0.13f), argb(0xFF80C2E4, 0));
            }
            if (time > 25 && time < 61) {
                int blue = argb(0xFF5DDCFF, Mth.clamp((time - 25) / 12, 0, 1) * fade * 0.65f);
                ring(light, m, bow, side, UP, 0.4f, 1.25f, 32, 0x0034AFFF, blue);
            }
        }
    }

    /** Pale pink hearts appear around the struck target. */
    static final class OrionHearts extends Effects.Effect {
        OrionHearts(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), fade = Mth.clamp((life - time) / 12, 0, 1);
            Vec3 axis = normal();
            Vec3 right = new Vec3(-axis.z, 0, axis.x).normalize();
            if (right.lengthSqr() < 0.01) right = new Vec3(1, 0, 0);
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            Matrix4f m = ctx.m();
            for (int heart = 0; heart < 6; heart++) {
                double angle = heart * Math.PI * 2 / 6 + time * 0.05;
                Vec3 center = pos.add(right.scale(Math.cos(angle) * 1.1)).add(axis.scale(Math.sin(angle) * 0.3))
                        .add(0, 0.3 + heart * 0.18 + time * 0.035, 0);
                double size = (0.40 + (heart % 2) * 0.12) * easeOut(time / 5);
                int color = argb(0xFFFFBCE5, fade * 0.75f);
                Vec3 previous = null;
                for (int i = 0; i <= 32; i++) {
                    double a = i * Math.PI * 2 / 32;
                    double x = Math.pow(Math.sin(a), 3);
                    double y = (13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a)) / 16;
                    Vec3 point = center.add(right.scale(x * size)).add(0, y * size, 0);
                    if (previous != null) face(light, m, center, previous, point, center, color);
                    previous = point;
                }
            }
        }
    }

    /** Troias Tragōidia: three horses pull a silver, two-wheeled chariot. */
    static final class AchillesChariot extends Effects.Effect {
        private static final int SILVER = 0xFFBFC9D1, EDGE = 0xFF6B7885, DARK = 0xFF343038;
        private static final int[] COATS = {0xFFE5E3D7, 0xFF34343A, 0xFF987052};

        AchillesChariot(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            Vec3 f = new Vec3(dir.x, 0, dir.z).normalize();
            if (f.lengthSqr() < 0.01) f = new Vec3(0, 0, 1);
            Vec3 side = new Vec3(-f.z, 0, f.x);
            Vec3 center = origin(pt);
            Matrix4f m = ctx.m();
            VertexConsumer solid = ctx.solid(GWRenderTypes.GLOW);
            // Low, pointed silver hull, with the rider standing between the wheels.
            Vec3 floor = center.add(0, 0.30, 0);
            prism(solid, m, floor.subtract(f.scale(1.15)), floor.add(f.scale(1.5)), 0.86, 0.20, 4, SILVER, Math.PI / 4);
            for (int sign : new int[]{-1, 1}) {
                Vec3 rail = center.add(side.scale(sign * 0.82));
                prism(solid, m, rail.subtract(f.scale(1.05)).add(0, 0.35, 0),
                        rail.add(f.scale(1.15)).add(0, 0.65, 0), 0.12, 0.09, 4, EDGE, Math.PI / 4);
                Vec3 wheel = center.add(side.scale(sign * 1.03)).subtract(f.scale(0.52)).add(0, 0.62, 0);
                prism(solid, m, wheel.subtract(side.scale(0.12)), wheel.add(side.scale(0.12)), 0.67, 0.67, 12, EDGE, 0);
                prism(solid, m, wheel.add(side.scale(sign * 0.13)), wheel.add(side.scale(sign * 0.16)), 0.45, 0.45, 12, SILVER, 0);
                for (int spoke = 0; spoke < 5; spoke++) {
                    double a = spoke * Math.PI * 2 / 5 + time * 0.24;
                    Vec3 edge = wheel.add(side.scale(sign * 0.18)).add(f.scale(Math.cos(a) * 0.43)).add(0, Math.sin(a) * 0.43, 0);
                    prism(solid, m, wheel.add(side.scale(sign * 0.18)), edge, 0.055, 0.055, 4, EDGE, 0);
                }
            }
            for (int i = 0; i < 3; i++) {
                double lane = (i - 1) * 1.12;
                Vec3 horse = center.add(side.scale(lane)).add(f.scale(3.25)).add(0, 1.25, 0);
                int coat = COATS[i];
                prism(solid, m, horse.subtract(f.scale(0.62)), horse.add(f.scale(0.55)), 0.40, 0.34, 4, coat, Math.PI / 4);
                Vec3 neck = horse.add(f.scale(0.52));
                Vec3 head = neck.add(f.scale(0.43)).add(0, 0.56, 0);
                prism(solid, m, neck, head, 0.25, 0.19, 4, coat, Math.PI / 4);
                prism(solid, m, head, head.add(f.scale(0.43)).add(0, -0.15, 0), 0.21, 0.14, 4, coat, Math.PI / 4);
                prism(solid, m, head.add(0, 0.13, 0), head.add(0, 0.38, 0), 0.10, 0.02, 3, coat, 0);
                prism(solid, m, neck.add(0, 0.23, 0), head.add(0, 0.20, 0), 0.10, 0.08, 4, i == 0 ? 0xFFD0C49B : DARK, 0);
                for (int leg = 0; leg < 4; leg++) {
                    double phase = time * 0.38 + (leg == 0 || leg == 3 ? 0 : Math.PI);
                    Vec3 joint = horse.add(f.scale(leg < 2 ? 0.43 : -0.44))
                            .add(side.scale((leg % 2 == 0 ? -1 : 1) * 0.22)).add(0, -0.25, 0);
                    Vec3 foot = joint.add(f.scale(Math.sin(phase) * 0.28)).add(0, -0.72 + Math.max(0, Math.cos(phase)) * 0.15, 0);
                    prism(solid, m, joint, foot, 0.095, 0.065, 4, coat, Math.PI / 4);
                }
                prism(solid, m, horse.subtract(f.scale(0.65)).add(0, 0.10, 0),
                        horse.subtract(f.scale(1.05)).add(0, -0.18, 0), 0.12, 0.04, 4, DARK, 0);
                // Reins connect each harness to the driver's position.
                prism(solid, m, head, center.add(0, 1.35, 0).add(side.scale(lane * 0.16)), 0.025, 0.025, 3, DARK, 0);
            }
            VertexConsumer trail = ctx.add(GWRenderTypes.BEAM);
            float fade = Mth.clamp((life - time) / 12, 0, 1);
            if (time > 18) {
                for (int i = -1; i <= 1; i++) {
                    Vec3 start = center.add(side.scale(i * 0.75)).add(0, 0.42, 0).subtract(f.scale(1.2));
                    ribbon(trail, m, start.subtract(f.scale(7)), start, 0.10f, 0.30f, 0, 1,
                            argb(0xFF23A9FF, 0), argb(0xFF70E8FF, 0.7f * fade));
                }
            }
        }
    }

    private static void prism(VertexConsumer out, Matrix4f m, Vec3 a, Vec3 b,
                              double startRadius, double endRadius, int sides, int color, double rotation) {
        Vec3 axis = b.subtract(a);
        if (axis.lengthSqr() < 1e-7) return;
        Vec3[] plane = VfxMath.basis(axis);
        for (int i = 0; i < sides; i++) {
            double t0 = rotation + i * Math.PI * 2 / sides, t1 = t0 + Math.PI * 2 / sides;
            Vec3 r0 = plane[0].scale(Math.cos(t0)).add(plane[1].scale(Math.sin(t0)));
            Vec3 r1 = plane[0].scale(Math.cos(t1)).add(plane[1].scale(Math.sin(t1)));
            face(out, m, a.add(r0.scale(startRadius)), a.add(r1.scale(startRadius)), b.add(r1.scale(endRadius)),
                    b.add(r0.scale(endRadius)), color);
        }
    }

    private static void face(VertexConsumer out, Matrix4f m, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
        v(out, m, a, 0.5f, 0.5f, color);
        v(out, m, b, 0.5f, 0.5f, color);
        v(out, m, c, 0.5f, 0.5f, color);
        v(out, m, d, 0.5f, 0.5f, color);
    }
}
