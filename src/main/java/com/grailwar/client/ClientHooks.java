package com.grailwar.client;

import com.grailwar.client.screen.GrailScreen;
import com.grailwar.client.screen.GrimoireScreen;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/** Client entry points reachable from common code (items). */
public final class ClientHooks {
    public static void openGrailScreen() {
        Minecraft.getInstance().setScreen(new GrailScreen());
    }

    public static void openGrimoire() {
        Minecraft.getInstance().setScreen(new GrimoireScreen());
    }

    public static void grailSparkle(Entity e) {
        var r = e.level().random;
        var look = e.getViewVector(1);
        double x = e.getX() + look.x * 0.5 + (r.nextDouble() - 0.5) * 0.6;
        double y = e.getY() + e.getBbHeight() * 0.55 + (r.nextDouble() - 0.5) * 0.4;
        double z = e.getZ() + look.z * 0.5 + (r.nextDouble() - 0.5) * 0.6;
        e.level().addParticle(GWParticles.SPARK.get().opt(0xFFFFE27A, 0.06f, 24, -0.01f, 0.95f, FxOptions.GLOWY), x, y, z, 0, 0.01, 0);
    }

    private ClientHooks() {}
}
