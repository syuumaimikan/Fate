package com.grailwar.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Geometry helpers. Positions are world-space; they are made camera-relative here to keep float precision. */
public final class Draw {
    public static Vec3 cam = Vec3.ZERO;
    public static Vec3 camRight = new Vec3(1, 0, 0);
    public static Vec3 camUp = new Vec3(0, 1, 0);
    public static Vec3 camLook = new Vec3(0, 0, 1);

    public static void setCamera(Camera c) {
        cam = c.getPosition();
        Vector3f l = c.getLeftVector(), u = c.getUpVector(), f = c.getLookVector();
        camRight = new Vec3(-l.x, -l.y, -l.z);
        camUp = new Vec3(u.x, u.y, u.z);
        camLook = new Vec3(f.x, f.y, f.z);
    }

    public static int argb(int rgb, float alpha) {
        int a = Mth.clamp((int) (((rgb >>> 24) & 0xFF) * alpha), 0, 255);
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    public static int withAlpha(int rgb, float alpha) {
        return (Mth.clamp((int) (alpha * 255), 0, 255) << 24) | (rgb & 0xFFFFFF);
    }

    public static void v(VertexConsumer vc, Matrix4f m, Vec3 p, float u, float vv, int color) {
        vc.addVertex(m, (float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z)).setUv(u, vv).setColor(color);
    }

    /** Quad centred on c spanning ±e1 and ±e2. */
    public static void quad(VertexConsumer vc, Matrix4f m, Vec3 c, Vec3 e1, Vec3 e2, int color) {
        quad(vc, m, c, e1, e2, color, 0, 0, 1, 1);
    }

    public static void quad(VertexConsumer vc, Matrix4f m, Vec3 c, Vec3 e1, Vec3 e2, int color, float u0, float v0, float u1, float v1) {
        v(vc, m, c.subtract(e1).subtract(e2), u0, v0, color);
        v(vc, m, c.subtract(e1).add(e2), u0, v1, color);
        v(vc, m, c.add(e1).add(e2), u1, v1, color);
        v(vc, m, c.add(e1).subtract(e2), u1, v0, color);
    }

    /** Camera-facing sprite. */
    public static void billboard(VertexConsumer vc, Matrix4f m, Vec3 c, float size, float rot, int color) {
        double cs = Math.cos(rot), sn = Math.sin(rot);
        Vec3 r = camRight.scale(cs).add(camUp.scale(sn)).scale(size);
        Vec3 u = camUp.scale(cs).subtract(camRight.scale(sn)).scale(size);
        quad(vc, m, c, r, u, color);
    }

    /** Side vector of a camera-facing ribbon running along {@code axis} at point p. */
    public static Vec3 side(Vec3 p, Vec3 axis) {
        Vec3 toCam = cam.subtract(p);
        Vec3 s = axis.cross(toCam);
        if (s.lengthSqr() < 1e-8) s = axis.cross(camUp);
        if (s.lengthSqr() < 1e-8) return new Vec3(1, 0, 0);
        return s.normalize();
    }

    /** One camera-facing ribbon segment from a to b; u runs across, v along. */
    public static void ribbon(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, float wa, float wb, float va, float vb, int ca, int cb) {
        Vec3 axis = b.subtract(a);
        if (axis.lengthSqr() < 1e-10) return;
        Vec3 sa = side(a, axis).scale(wa * 0.5);
        Vec3 sb = side(b, axis).scale(wb * 0.5);
        v(vc, m, a.subtract(sa), 0, va, ca);
        v(vc, m, a.add(sa), 1, va, ca);
        v(vc, m, b.add(sb), 1, vb, cb);
        v(vc, m, b.subtract(sb), 0, vb, cb);
    }

    /** Open cylinder along axis base→top. u wraps around, v runs up. */
    public static void cylinder(VertexConsumer vc, Matrix4f m, Vec3 base, Vec3 axis, float r0, float r1, int segs, float v0, float v1,
                                int c0, int c1, float uRepeat) {
        Vec3[] bs = com.grailwar.vfx.VfxMath.basis(axis);
        Vec3 top = base.add(axis);
        for (int i = 0; i < segs; i++) {
            double a0 = i / (double) segs * Math.PI * 2, a1 = (i + 1) / (double) segs * Math.PI * 2;
            Vec3 d0 = bs[0].scale(Math.cos(a0)).add(bs[1].scale(Math.sin(a0)));
            Vec3 d1 = bs[0].scale(Math.cos(a1)).add(bs[1].scale(Math.sin(a1)));
            float u0 = i / (float) segs * uRepeat, u1 = (i + 1) / (float) segs * uRepeat;
            v(vc, m, base.add(d0.scale(r0)), u0, v0, c0);
            v(vc, m, base.add(d1.scale(r0)), u1, v0, c0);
            v(vc, m, top.add(d1.scale(r1)), u1, v1, c1);
            v(vc, m, top.add(d0.scale(r1)), u0, v1, c1);
        }
    }

    /** Flat annulus in the plane (e1, e2). u around, v from inner (0) to outer (1). */
    public static void ring(VertexConsumer vc, Matrix4f m, Vec3 c, Vec3 e1, Vec3 e2, float rIn, float rOut, int segs, int cIn, int cOut) {
        for (int i = 0; i < segs; i++) {
            double a0 = i / (double) segs * Math.PI * 2, a1 = (i + 1) / (double) segs * Math.PI * 2;
            Vec3 d0 = e1.scale(Math.cos(a0)).add(e2.scale(Math.sin(a0)));
            Vec3 d1 = e1.scale(Math.cos(a1)).add(e2.scale(Math.sin(a1)));
            float u0 = i / (float) segs, u1 = (i + 1) / (float) segs;
            v(vc, m, c.add(d0.scale(rIn)), u0, 0, cIn);
            v(vc, m, c.add(d1.scale(rIn)), u1, 0, cIn);
            v(vc, m, c.add(d1.scale(rOut)), u1, 1, cOut);
            v(vc, m, c.add(d0.scale(rOut)), u0, 1, cOut);
        }
    }

    public static float easeOut(float t) {
        t = Mth.clamp(t, 0, 1);
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    public static float easeInOut(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** 1 during the body, ramping in over {@code in} and out over the last {@code out} fraction. */
    public static float envelope(float t, float in, float out) {
        float a = in > 0 ? Mth.clamp(t / in, 0, 1) : 1;
        float b = out > 0 ? Mth.clamp((1 - t) / out, 0, 1) : 1;
        return a * b;
    }

    private Draw() {}
}
