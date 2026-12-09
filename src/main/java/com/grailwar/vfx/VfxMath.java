package com.grailwar.vfx;

import net.minecraft.world.phys.Vec3;

/** Shared (client + server) math so arcs computed on the server render identically on clients. */
public final class VfxMath {
    /** Returns {e1, e2} orthonormal basis of the plane with normal n (right handed: e2 = n x e1). */
    public static Vec3[] basis(Vec3 n) {
        n = n.normalize();
        Vec3 ref = Math.abs(n.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 e1 = n.cross(ref).normalize();
        if (Math.abs(n.y) > 0.95) e1 = new Vec3(1, 0, 0).subtract(n.scale(n.x)).normalize();
        Vec3 e2 = n.cross(e1).normalize();
        return new Vec3[]{e1, e2};
    }

    /** Angle (degrees) of an in-plane direction in the basis of n. */
    public static float angleOf(Vec3 n, Vec3 dir) {
        Vec3[] b = basis(n);
        return (float) Math.toDegrees(Math.atan2(dir.dot(b[1]), dir.dot(b[0])));
    }

    public static Vec3 onArc(Vec3 n, float deg) {
        Vec3[] b = basis(n);
        double r = Math.toRadians(deg);
        return b[0].scale(Math.cos(r)).add(b[1].scale(Math.sin(r)));
    }

    /**
     * Builds a slash effect sweeping from {@code start} towards {@code mid} by {@code arcDeg} degrees.
     */
    public static Vfx slash(Vec3 center, Vec3 start, Vec3 mid, float arcDeg, float radius, int color, int core, int life) {
        Vec3 n = start.cross(mid);
        if (n.lengthSqr() < 1e-6) n = new Vec3(0, 1, 0);
        n = n.normalize();
        float a0 = angleOf(n, start.normalize());
        return Vfx.of(VfxKind.SLASH, center).dir(n).a(radius).b(arcDeg).c(a0).d(radius * 0.32f).colors(color, core).life(life);
    }

    public static Vec3 rotateY(Vec3 v, double deg) {
        double r = Math.toRadians(deg);
        double c = Math.cos(r), s = Math.sin(r);
        return new Vec3(v.x * c - v.z * s, v.y, v.x * s + v.z * c);
    }

    private VfxMath() {}
}
