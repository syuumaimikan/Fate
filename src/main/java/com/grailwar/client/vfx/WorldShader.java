package com.grailwar.client.vfx;

import com.grailwar.GWConfig;
import com.grailwar.GrailWar;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector4f;

/**
 * The mod's own world shader, run once the world has been drawn and before the hand and the HUD: bloom from bright
 * things, light shafts from the sun or moon through the open sky, distance haze, and a grade that follows the time of
 * day. Stands aside when a shader pack loader is installed, so the two never stack.
 */
public final class WorldShader {
    @Nullable private static PostChain chain;
    private static boolean failed;
    private static int width = -1, height = -1;
    @Nullable private static Boolean packLoader;
    /** The uniforms of the last frame, for the test log. */
    public static String lastUniforms = "";

    private WorldShader() {
    }

    /** Whether the shader would run now: switched on, and no shader pack loader present. */
    public static boolean active() {
        if (packLoader == null) packLoader = ModList.get().isLoaded("iris") || ModList.get().isLoaded("oculus");
        return !packLoader && !failed && GWConfig.CLIENT_SPEC.isLoaded() && GWConfig.WORLD_SHADER.get();
    }

    public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || !active()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        PostChain post = chain();
        if (post == null) return;
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        float strength = GWConfig.SHADER_STRENGTH.get().floatValue();

        boolean overworldSky = level.effects().skyType() == DimensionSpecialEffects.SkyType.NORMAL;
        boolean submerged = e.getCamera().getFluidInCamera() != FogType.NONE;
        float rain = level.getRainLevel(pt);

        // where the sun stands: the sky is turned about the x axis by the time of day
        float angle = level.getTimeOfDay(pt) * Mth.TWO_PI;
        float sx = -Mth.sin(angle), sy = Mth.cos(angle);
        float day, night, sunset;
        if (overworldSky) {
            day = smooth(-0.1f, 0.3f, sy);
            night = 1 - smooth(-0.3f, 0.05f, sy);
            sunset = Mth.clamp(1 - Math.abs(sy) / 0.35f, 0, 1) * (1 - rain * 0.7f);
        } else {
            day = 0.4f;
            night = 0;
            sunset = 0;
        }

        // light shafts come from the sun by day and, fainter and colder, from the moon by night
        float rays = 0, sunU = 0.5f, sunV = 0.5f, rr = 1, rg = 0.9f, rb = 0.75f;
        if (overworldSky && !submerged && GWConfig.SHADER_RAYS.get()) {
            boolean moon = sy < -0.08f;
            float dx = moon ? -sx : sx, dy = moon ? -sy : sy;
            Vector4f p = new Vector4f(dx * 100, dy * 100, 0, 1);
            e.getModelViewMatrix().transform(p);
            e.getProjectionMatrix().transform(p);
            if (p.w > 0) {
                sunU = p.x / p.w * 0.5f + 0.5f;
                sunV = p.y / p.w * 0.5f + 0.5f;
                float outside = Math.max(Math.max(-sunU, sunU - 1), Math.max(-sunV, sunV - 1));
                float onScreen = 1 - smooth(0, 0.45f, outside);
                float above = smooth(-0.05f, 0.12f, dy);
                rays = onScreen * above * (1 - rain * 0.85f) * (moon ? 0.45f * level.getMoonBrightness() * 2 : 1);
            }
            if (moon) {
                rr = 0.55f;
                rg = 0.68f;
                rb = 1.0f;
            } else {
                float dusk = Math.min(1, sunset * 1.8f);
                rr = 1.0f;
                rg = Mth.lerp(dusk, 0.92f, 0.62f);
                rb = Mth.lerp(dusk, 0.78f, 0.30f);
            }
        }

        float[] fog = RenderSystem.getShaderFogColor();
        float haze = submerged || !overworldSky ? 0 : (0.16f + rain * 0.22f) * strength;
        boolean bloom = GWConfig.SHADER_BLOOM.get();

        post.setUniform("Threshold", 0.8f - night * 0.3f);
        post.setUniform("Strength", strength);
        post.setUniform("BloomAmount", bloom ? (0.55f + night * 0.55f) * Math.max(0.4f, strength) : 0);
        post.setUniform("RaysAmount", rays * Math.max(0.3f, strength));
        post.setUniform("SunX", sunU);
        post.setUniform("SunY", sunV);
        post.setUniform("RayR", rr);
        post.setUniform("RayG", rg);
        post.setUniform("RayB", rb);
        post.setUniform("Day", day);
        post.setUniform("Sunset", sunset);
        post.setUniform("Night", night);
        post.setUniform("Haze", haze);
        post.setUniform("FogR", fog[0]);
        post.setUniform("FogG", fog[1]);
        post.setUniform("FogB", fog[2]);
        post.setUniform("Near", 0.05f);
        post.setUniform("Far", mc.gameRenderer.getDepthFar());
        lastUniforms = String.format("sun %.2f,%.2f rays %.2f day %.2f sunset %.2f night %.2f haze %.2f fog %.2f,%.2f,%.2f far %.0f",
                sunU, sunV, rays, day, sunset, night, haze, fog[0], fog[1], fog[2], mc.gameRenderer.getDepthFar());
        post.process(pt);
        mc.getMainRenderTarget().bindWrite(false);
    }

    private static float smooth(float a, float b, float x) {
        float t = Mth.clamp((x - a) / (b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }

    @Nullable
    private static PostChain chain() {
        Minecraft mc = Minecraft.getInstance();
        var target = mc.getMainRenderTarget();
        try {
            if (chain == null) {
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), target, GrailWar.id("shaders/post/world.json"));
                width = -1;
            }
            if (width != target.width || height != target.height) {
                chain.resize(target.width, target.height);
                width = target.width;
                height = target.height;
            }
            return chain;
        } catch (Exception ex) {
            LogUtils.getLogger().warn("Grail War: world shader unavailable", ex);
            failed = true;
            chain = null;
            return null;
        }
    }

    /** Drops the chain so it is built again from the current resources. */
    public static void reset() {
        if (chain != null) chain.close();
        chain = null;
        failed = false;
    }
}
