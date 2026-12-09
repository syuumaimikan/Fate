package com.grailwar.client.vfx;

import com.grailwar.client.gui.ScreenFx;
import com.grailwar.client.render.Draw;
import com.grailwar.client.render.GWRenderTypes;
import com.grailwar.net.VfxPayload;
import com.grailwar.particle.FxOptions;
import com.grailwar.particle.FxParticleType;
import com.grailwar.registry.GWParticles;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Client registry of live world-space effects. Ticks with the client and renders after particles. */
public final class VfxManager {
    private static final List<Effects.Effect> EFFECTS = new ArrayList<>();
    private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediate(new ByteBufferBuilder(1 << 18));
    private static final int MAX_EFFECTS = 600;

    public static void add(VfxPayload p) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        VfxKind kind = VfxKind.byId(p.kind());
        switch (kind) {
            case FLASH, SHAKE, NP_TITLE, CINEMATIC, SCREEN_CRACK, CHANT -> ScreenFx.add(kind, p);
            default -> {
                Effects.Effect e = Effects.create(kind, p, level);
                if (e != null && EFFECTS.size() < MAX_EFFECTS) EFFECTS.add(e);
            }
        }
    }

    public static void tick() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            EFFECTS.clear();
            TrailManager.clear();
            ScreenFx.clear();
            return;
        }
        if (Minecraft.getInstance().isPaused()) return;
        Iterator<Effects.Effect> it = EFFECTS.iterator();
        while (it.hasNext()) {
            Effects.Effect e = it.next();
            e.tick(level);
            if (++e.age >= e.life) it.remove();
        }
        TrailManager.tick(level);
        ScreenFx.tick();
    }

    public static void render(RenderLevelStageEvent ev) {
        if (ev.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (EFFECTS.isEmpty() && TrailManager.isEmpty()) return;
        Draw.setCamera(ev.getCamera());
        float pt = ev.getPartialTick().getGameTimeDeltaPartialTick(false);
        Matrix4f m = ev.getPoseStack() != null ? ev.getPoseStack().last().pose() : new Matrix4f();
        Ctx ctx = new Ctx(BUFFERS, m);
        for (Effects.Effect e : EFFECTS) {
            try {
                e.render(ctx, pt);
            } catch (RuntimeException ex) {
                e.age = e.life;
            }
        }
        TrailManager.render(ctx, pt);
        BUFFERS.endBatch();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /** Render context: buffer access per texture. Never keep a consumer after asking for another one. */
    public record Ctx(MultiBufferSource.BufferSource buffers, Matrix4f m) {
        public VertexConsumer add(ResourceLocation tex) {
            return buffers.getBuffer(GWRenderTypes.additive(tex));
        }

        public VertexConsumer top(ResourceLocation tex) {
            return buffers.getBuffer(GWRenderTypes.additiveTop(tex));
        }

        public VertexConsumer alpha(ResourceLocation tex) {
            return buffers.getBuffer(GWRenderTypes.alpha(tex));
        }

        public VertexConsumer solid(ResourceLocation tex) {
            return buffers.getBuffer(GWRenderTypes.solid(tex));
        }
    }

    // ===================================================================== particle helpers
    public static FxParticleType particleType(int variant) {
        return switch (variant) {
            case Vfx.P_SPARK -> GWParticles.SPARK.get();
            case Vfx.P_EMBER -> GWParticles.EMBER.get();
            case Vfx.P_SMOKE -> GWParticles.SMOKE.get();
            case Vfx.P_RING -> GWParticles.RING.get();
            case Vfx.P_PETAL -> GWParticles.PETAL.get();
            case Vfx.P_FEATHER -> GWParticles.FEATHER.get();
            case Vfx.P_RUNE -> GWParticles.RUNE.get();
            case Vfx.P_SHARD -> GWParticles.SHARD.get();
            case Vfx.P_FLAME -> GWParticles.FLAME.get();
            case Vfx.P_WIND -> GWParticles.WIND.get();
            case Vfx.P_SLASH -> GWParticles.SLASH.get();
            default -> GWParticles.GLOW.get();
        };
    }

    /** Sensible physics/blend defaults per particle kind. */
    public static FxOptions options(int variant, int color, float size, int life) {
        FxParticleType t = particleType(variant);
        return switch (variant) {
            case Vfx.P_SMOKE -> t.opt(color, size, life, -0.02f, 0.9f, FxOptions.GROW | FxOptions.NO_COLLIDE | FxOptions.FADE_IN);
            case Vfx.P_PETAL, Vfx.P_FEATHER -> t.opt(color, size, life, 0.03f, 0.94f, FxOptions.SPIN | FxOptions.FADE_IN | FxOptions.NO_COLLIDE);
            case Vfx.P_SHARD -> t.opt(color, size, life, 0.9f, 0.97f, FxOptions.ADDITIVE | FxOptions.EMISSIVE | FxOptions.SPIN | FxOptions.SHRINK);
            case Vfx.P_FLAME -> t.opt(color, size, life, -0.04f, 0.9f, FxOptions.GLOWY | FxOptions.ANIMATED);
            case Vfx.P_EMBER -> t.opt(color, size, life, -0.03f, 0.93f, FxOptions.GLOWY | FxOptions.FLICKER);
            case Vfx.P_RUNE, Vfx.P_RING -> t.opt(color, size, life, -0.005f, 0.92f, FxOptions.GLOWY | FxOptions.FADE_IN);
            case Vfx.P_WIND -> t.opt(color, size, life, 0f, 0.95f, FxOptions.ADDITIVE | FxOptions.EMISSIVE | FxOptions.NO_COLLIDE | FxOptions.FADE_IN | FxOptions.SPIN);
            default -> t.opt(color, size, life, 0f, 0.9f, FxOptions.GLOWY);
        };
    }

    public static void spawn(ClientLevel level, FxOptions o, Vec3 p, Vec3 v) {
        level.addParticle(o, true, p.x, p.y, p.z, v.x, v.y, v.z);
    }

    public static Vec3 randomDir(RandomSource r) {
        double u = r.nextDouble() * 2 - 1, th = r.nextDouble() * Math.PI * 2, s = Math.sqrt(1 - u * u);
        return new Vec3(s * Math.cos(th), u, s * Math.sin(th));
    }

    public static int count() {
        return EFFECTS.size();
    }

    private VfxManager() {}
}
