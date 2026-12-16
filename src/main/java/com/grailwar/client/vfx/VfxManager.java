package com.grailwar.client.vfx;

import com.grailwar.client.gui.ScreenFx;
import com.grailwar.client.render.Draw;
import com.mojang.logging.LogUtils;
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
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Client registry of live world-space effects. Ticks with the client and renders after particles. */
public final class VfxManager {
    private static final boolean REPORT_RENDER_ERRORS = Boolean.getBoolean("grailwar.autotest");
    private static final List<Effects.Effect> EFFECTS = new ArrayList<>();
    private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediate(new ByteBufferBuilder(1 << 18));
    private static final int MAX_EFFECTS = 600;

    // Screen effect state
    private static float globalTimeScale = 1f;
    private static float globalChromaticAberration = 0f;
    private static float globalRadialDistortion = 0f;
    private static float globalDirectionalDistortion = 0f;
    private static float globalDistortion = 0f;
    private static float globalVignette = 0f;
    private static float hitPauseTimer = 0f;
    private static float screenFlashIntensity = 0f;
    private static int screenFlashColor = 0xFFFFFFFF;

    public static void add(VfxPayload p) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        VfxKind kind = VfxKind.byId(p.kind());
        if (PhantasmDirector.handles(kind)) {
            PhantasmDirector.add(kind, p);
            return;
        }
        switch (kind) {
            case FLASH, SHAKE, NP_TITLE, CINEMATIC, SCREEN_CRACK, CHANT,
                 TIME_DILATION, CHROMATIC_ABERR, SCREEN_DISTORT -> ScreenFx.add(kind, p);
            default -> {
                if (kind == VfxKind.PETAL && p.variant() == 1) {
                    EFFECTS.removeIf(e -> e instanceof Effects.PetalShield && e.p.entity() == p.entity());
                }
                float scale = scaleOf(kind, p);
                Effects.Effect e;
                spawnIn(scale, new Vec3(p.x(), p.y(), p.z()));
                try {
                    e = Effects.create(kind, p, level);
                } finally {
                    spawnIn(1f, null);
                }
                if (e != null) e.scale = scale;
                if (e != null && EFFECTS.size() < MAX_EFFECTS) EFFECTS.add(e);
            }
        }
    }

    // Screen effect getters/setters
    public static float getGlobalTimeScale() { return globalTimeScale; }
    public static void setGlobalTimeScale(float scale) { globalTimeScale = Mth.clamp(scale, 0.01f, 1f); }

    public static float getGlobalChromaticAberration() { return globalChromaticAberration; }
    public static void setGlobalChromaticAberration(float intensity) { globalChromaticAberration = Math.max(0, intensity); }

    public static float getGlobalRadialDistortion() { return globalRadialDistortion; }
    public static void setGlobalRadialDistortion(float intensity) { globalRadialDistortion = Math.max(0, intensity); }

    public static float getGlobalDirectionalDistortion() { return globalDirectionalDistortion; }
    public static void setGlobalDirectionalDistortion(float intensity) { globalDirectionalDistortion = Math.max(0, intensity); }

    public static float getGlobalVignette() { return globalVignette; }
    public static void setGlobalVignette(float intensity) { globalVignette = Mth.clamp(intensity, 0, 1); }

    public static float getGlobalDistortion() { return globalDistortion; }
    public static void setGlobalDistortion(float intensity) { globalDistortion = Math.max(0, intensity); }

    public static float getHitPauseTimer() { return hitPauseTimer; }
    public static void setHitPauseTimer(float ticks) { hitPauseTimer = Math.max(0, ticks); }

    public static float getScreenFlashIntensity() { return screenFlashIntensity; }
    public static void setScreenFlashIntensity(float intensity) { screenFlashIntensity = Math.max(0, intensity); }

    public static int getScreenFlashColor() { return screenFlashColor; }
    public static void setScreenFlashColor(int color) { screenFlashColor = color; }

    public static void tick() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            EFFECTS.clear();
            TrailManager.clear();
            com.grailwar.client.CastPoses.clear();
            ScreenFx.clear();
            PhantasmDirector.clear();
            resetScreenEffects();
            return;
        }
        if (Minecraft.getInstance().isPaused()) return;
        Iterator<Effects.Effect> it = EFFECTS.iterator();
        while (it.hasNext()) {
            Effects.Effect e = it.next();
            if (e.scale != 1f) {
                spawnIn(e.scale, e.origin(1f));
                try {
                    e.tick(level);
                } finally {
                    spawnIn(1f, null);
                }
            } else {
                e.tick(level);
            }
            if (++e.age >= e.life) it.remove();
        }
        TrailManager.tick(level);
        ScreenFx.tick();
        PhantasmDirector.tick();
        tickScreenEffects();
    }

    private static void tickScreenEffects() {
        // Decay time scale back to 1
        if (globalTimeScale < 1f) globalTimeScale = Math.min(1f, globalTimeScale + 0.02f);

        // Decay chromatic aberration
        if (globalChromaticAberration > 0) globalChromaticAberration = Math.max(0, globalChromaticAberration - 0.05f);

        // Decay distortions
        if (globalRadialDistortion > 0) globalRadialDistortion = Math.max(0, globalRadialDistortion - 0.08f);
        if (globalDirectionalDistortion > 0) globalDirectionalDistortion = Math.max(0, globalDirectionalDistortion - 0.08f);
        if (globalDistortion > 0) globalDistortion = Math.max(0, globalDistortion - 0.1f);

        // Decay vignette
        if (globalVignette > 0) globalVignette = Math.max(0, globalVignette - 0.03f);

        // Decay hit pause
        if (hitPauseTimer > 0) hitPauseTimer--;

        // Decay screen flash
        if (screenFlashIntensity > 0) screenFlashIntensity = Math.max(0, screenFlashIntensity - 0.15f);
    }

    private static void resetScreenEffects() {
        globalTimeScale = 1f;
        globalChromaticAberration = 0f;
        globalRadialDistortion = 0f;
        globalDirectionalDistortion = 0f;
        globalDistortion = 0f;
        globalVignette = 0f;
        hitPauseTimer = 0f;
        screenFlashIntensity = 0f;
        screenFlashColor = 0xFFFFFFFF;
    }

    public static void render(RenderLevelStageEvent ev) {
        if (ev.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            PhantasmDirector.renderSky(ev);
            return;
        }
        if (ev.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (EFFECTS.isEmpty() && TrailManager.isEmpty()) return;
        Draw.setCamera(ev.getCamera());
        float pt = ev.getPartialTick().getGameTimeDeltaPartialTick(false);
        Matrix4f m = ev.getPoseStack() != null ? ev.getPoseStack().last().pose() : new Matrix4f();
        Ctx ctx = new Ctx(BUFFERS, m);
        for (Effects.Effect e : EFFECTS) {
            try {
                e.render(e.scale == 1f ? ctx : scaled(ctx, e.origin(pt), e.scale), pt);
            } catch (RuntimeException ex) {
                if (REPORT_RENDER_ERRORS) LogUtils.getLogger().error("Failed to render Grail War effect {}", e.p.kind(), ex);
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
    // New particle variant constants
    public static final int P_MAGIC_RUNE_3D = 12;
    public static final int P_REALITY_TEAR = 13;
    public static final int P_DIVINE_LIGHT = 14;
    public static final int P_CURSED_MUD = 15;
    public static final int P_HOLY_FEATHER = 16;
    public static final int P_CHAIN_LINK = 17;
    public static final int P_SWORD_RIBBON = 18;
    public static final int P_BLOOD_ROSE = 19;
    public static final int P_STAR_FRAGMENT = 20;
    public static final int P_VOID_PARTICLE = 21;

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
            case P_MAGIC_RUNE_3D -> GWParticles.MAGIC_RUNE_3D.get();
            case P_REALITY_TEAR -> GWParticles.REALITY_TEAR.get();
            case P_DIVINE_LIGHT -> GWParticles.DIVINE_LIGHT.get();
            case P_CURSED_MUD -> GWParticles.CURSED_MUD.get();
            case P_HOLY_FEATHER -> GWParticles.HOLY_FEATHER.get();
            case P_CHAIN_LINK -> GWParticles.CHAIN_LINK.get();
            case P_SWORD_RIBBON -> GWParticles.SWORD_RIBBON.get();
            case P_BLOOD_ROSE -> GWParticles.BLOOD_ROSE.get();
            case P_STAR_FRAGMENT -> GWParticles.STAR_FRAGMENT.get();
            case P_VOID_PARTICLE -> GWParticles.VOID_PARTICLE.get();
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
            // New particle types
            case P_MAGIC_RUNE_3D -> t.opt(color, size, life, 0f, 0.95f, FxOptions.ADDITIVE | FxOptions.EMISSIVE | FxOptions.SPIN | FxOptions.NO_COLLIDE | FxOptions.FADE_IN);
            case P_REALITY_TEAR -> t.opt(color, size, life, 0f, 0.98f, FxOptions.ADDITIVE | FxOptions.EMISSIVE | FxOptions.NO_COLLIDE | FxOptions.SHRINK);
            case P_DIVINE_LIGHT -> t.opt(color, size, life, -0.01f, 0.97f, FxOptions.GLOWY | FxOptions.ANIMATED | FxOptions.FADE_IN);
            case P_CURSED_MUD -> t.opt(color, size, life, -0.05f, 0.85f, FxOptions.GROW | FxOptions.NO_COLLIDE);
            case P_HOLY_FEATHER -> t.opt(color, size, life, 0.02f, 0.96f, FxOptions.SPIN | FxOptions.FADE_IN | FxOptions.NO_COLLIDE | FxOptions.GLOWY);
            case P_CHAIN_LINK -> t.opt(color, size, life, 0f, 0.98f, FxOptions.ADDITIVE | FxOptions.EMISSIVE | FxOptions.SHRINK);
            case P_SWORD_RIBBON -> t.opt(color, size, life, 0.9f, 0.97f, FxOptions.ADDITIVE | FxOptions.EMISSIVE | FxOptions.SPIN | FxOptions.SHRINK);
            case P_BLOOD_ROSE -> t.opt(color, size, life, 0.01f, 0.94f, FxOptions.SPIN | FxOptions.FADE_IN | FxOptions.GLOWY);
            case P_STAR_FRAGMENT -> t.opt(color, size, life, 0f, 0.99f, FxOptions.ADDITIVE | FxOptions.EMISSIVE | FxOptions.SPIN | FxOptions.FADE_IN);
            case P_VOID_PARTICLE -> t.opt(color, size, life, 0f, 0.95f, FxOptions.ADDITIVE | FxOptions.EMISSIVE | FxOptions.NO_COLLIDE | FxOptions.SHRINK);
            default -> t.opt(color, size, life, 0f, 0.9f, FxOptions.GLOWY);
        };
    }

    public static void spawn(ClientLevel level, FxOptions o, Vec3 p, Vec3 v) {
        if (spawnScale != 1f && spawnOrigin != null) {
            // particles of an enlarged effect: spread, speed and size all grow about the effect's origin
            p = spawnOrigin.add(p.subtract(spawnOrigin).scale(spawnScale));
            v = v.scale(spawnScale);
            o = new FxOptions(o.type(), o.color(), o.size() * spawnScale, o.life(), o.gravity(), o.drag(), o.flags());
        }
        level.addParticle(o, true, p.x, p.y, p.z, v.x, v.y, v.z);
    }

    private static float spawnScale = 1f;
    @Nullable
    private static Vec3 spawnOrigin;

    private static void spawnIn(float scale, @Nullable Vec3 origin) {
        spawnScale = scale;
        spawnOrigin = origin;
    }

    /** Kinds drawn between two fixed points or from real blocks keep their authored size. */
    private static float scaleOf(VfxKind kind, VfxPayload p) {
        float s = p.scale();
        if (!(s > 0.2f) || Math.abs(s - 1f) < 0.01f) return 1f;
        return switch (kind) {
            case CHAIN, BLOCK_DEBRIS, PARTICLE_TRAIL -> 1f;
            default -> Math.min(s, 4f);
        };
    }

    /** The render context with every vertex pushed out {@code s} times from {@code o}. */
    private static Ctx scaled(Ctx ctx, Vec3 o, float s) {
        float ox = (float) (o.x - Draw.cam.x), oy = (float) (o.y - Draw.cam.y), oz = (float) (o.z - Draw.cam.z);
        Matrix4f m = new Matrix4f(ctx.m()).translate(ox, oy, oz).scale(s).translate(-ox, -oy, -oz);
        return new Ctx(ctx.buffers(), m);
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
