package com.grailwar.util;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class FxUtil {
    /** Sends particles from the server or spawns them on the client. */
    public static void particle(Level level, ParticleOptions opt, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(opt, x, y, z, count, dx, dy, dz, speed);
        } else {
            for (int i = 0; i < count; i++) {
                level.addParticle(opt, x + (level.random.nextDouble() - 0.5) * dx * 2, y + (level.random.nextDouble() - 0.5) * dy * 2,
                        z + (level.random.nextDouble() - 0.5) * dz * 2, (level.random.nextDouble() - 0.5) * speed, (level.random.nextDouble() - 0.5) * speed,
                        (level.random.nextDouble() - 0.5) * speed);
            }
        }
    }

    /** Sends a single particle with an exact velocity (count 0 trick). */
    public static void particleVel(Level level, ParticleOptions opt, Vec3 pos, Vec3 vel) {
        if (level instanceof ServerLevel sl) {
            double len = vel.length();
            if (len < 1e-6) {
                sl.sendParticles(opt, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
            } else {
                Vec3 n = vel.scale(1 / len);
                sl.sendParticles(opt, pos.x, pos.y, pos.z, 0, n.x, n.y, n.z, len);
            }
        } else {
            level.addParticle(opt, pos.x, pos.y, pos.z, vel.x, vel.y, vel.z);
        }
    }

    public static float r(int argb) {
        return ((argb >> 16) & 0xFF) / 255f;
    }

    public static float g(int argb) {
        return ((argb >> 8) & 0xFF) / 255f;
    }

    public static float b(int argb) {
        return (argb & 0xFF) / 255f;
    }

    public static float a(int argb) {
        return ((argb >>> 24) & 0xFF) / 255f;
    }

    public static int lerpColor(int c1, int c2, float t) {
        int a = (int) (((c1 >>> 24) & 0xFF) * (1 - t) + ((c2 >>> 24) & 0xFF) * t);
        int r = (int) (((c1 >> 16) & 0xFF) * (1 - t) + ((c2 >> 16) & 0xFF) * t);
        int g = (int) (((c1 >> 8) & 0xFF) * (1 - t) + ((c2 >> 8) & 0xFF) * t);
        int b = (int) ((c1 & 0xFF) * (1 - t) + (c2 & 0xFF) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private FxUtil() {}
}
