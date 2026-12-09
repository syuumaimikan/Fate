package com.grailwar.client.particle;

import com.grailwar.particle.FxOptions;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;

/** The one particle class behind every Grail War particle type, configured entirely by {@link FxOptions}. */
public class FxParticle extends TextureSheetParticle {
    /** Smooth-sampling particle shader (registered in GWClient); null until loaded, then vanilla's is used as fallback. */
    @Nullable
    public static net.minecraft.client.renderer.ShaderInstance shader;

    private static void useShader() {
        if (shader != null) RenderSystem.setShader(() -> shader);
    }

    public static final ParticleRenderType ADDITIVE = new ParticleRenderType() {
        @Override
        public BufferBuilder begin(Tesselator t, TextureManager tm) {
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            useShader();
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            return t.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public String toString() {
            return "grailwar:additive";
        }
    };
    public static final ParticleRenderType SOFT = new ParticleRenderType() {
        @Override
        public BufferBuilder begin(Tesselator t, TextureManager tm) {
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            useShader();
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            return t.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public String toString() {
            return "grailwar:soft";
        }
    };

    private final FxOptions opt;
    private final SpriteSet sprites;
    private final float baseSize, baseAlpha;
    private final float spinSpeed;

    protected FxParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, FxOptions o, SpriteSet sprites) {
        super(level, x, y, z);
        this.opt = o;
        this.sprites = sprites;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.gravity = o.gravity();
        this.friction = o.drag();
        this.hasPhysics = (o.flags() & FxOptions.NO_COLLIDE) == 0;
        this.lifetime = Math.max(1, (int) (o.life() * (0.8f + random.nextFloat() * 0.4f)));
        int c = o.color();
        this.rCol = ((c >> 16) & 0xFF) / 255f;
        this.gCol = ((c >> 8) & 0xFF) / 255f;
        this.bCol = (c & 0xFF) / 255f;
        int a = (c >>> 24) & 0xFF;
        this.baseAlpha = a == 0 ? 1f : a / 255f;
        this.alpha = baseAlpha;
        this.baseSize = o.size() * (0.85f + random.nextFloat() * 0.3f);
        this.quadSize = baseSize;
        this.spinSpeed = (o.flags() & FxOptions.SPIN) != 0 ? (random.nextFloat() - 0.5f) * 0.4f : 0;
        this.roll = (o.flags() & FxOptions.SPIN) != 0 ? random.nextFloat() * Mth.TWO_PI : 0;
        this.oRoll = roll;
        if ((o.flags() & FxOptions.ANIMATED) != 0) setSpriteFromAge(sprites);
        else pickSprite(sprites);
    }

    private boolean has(int f) {
        return (opt.flags() & f) != 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (removed) return;
        if (has(FxOptions.ANIMATED)) setSpriteFromAge(sprites);
        oRoll = roll;
        roll += spinSpeed;
        float t = age / (float) lifetime;
        float a = baseAlpha;
        if (has(FxOptions.FADE_IN)) a *= Mth.clamp(t / 0.2f, 0, 1);
        a *= Mth.clamp((1 - t) / 0.4f, 0, 1);
        if (has(FxOptions.FLICKER)) a *= 0.5f + random.nextFloat() * 0.5f;
        alpha = a;
    }

    @Override
    public float getQuadSize(float pt) {
        float t = Mth.clamp((age + pt) / lifetime, 0, 1);
        float s = baseSize;
        if (has(FxOptions.SHRINK)) s *= 1 - t * t;
        if (has(FxOptions.GROW)) s *= 1 + t * 1.5f;
        return s;
    }

    @Override
    protected int getLightColor(float pt) {
        return has(FxOptions.EMISSIVE) || has(FxOptions.ADDITIVE) ? 0xF000F0 : super.getLightColor(pt);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return has(FxOptions.ADDITIVE) ? ADDITIVE : SOFT;
    }

    public static class Provider implements ParticleProvider<FxOptions> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Nullable
        @Override
        public Particle createParticle(FxOptions o, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new FxParticle(level, x, y, z, vx, vy, vz, o, sprites);
        }
    }
}
